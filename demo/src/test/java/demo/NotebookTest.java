package demo;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.valueobject.TradeType;
import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler.Evaluation;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener.Submission;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

class NotebookTest {
    @Test
    void INV_8_구매가만_바뀌면_같은_판매가로_다시_비교하고_만료된_구매가는_뺀다() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            book.observe(TradeType.BUYING, 120_000, false);
            List<Notebook.Spread> history = book.observe(TradeType.BUYING, 100_000, false).history();
            assertEquals(Set.of(30_000L, 50_000L),
                    history.stream().map(Notebook.Spread::amountWon).collect(Collectors.toSet()));
            assertEquals(1, history.stream().map(Notebook.Spread::sellingUpdateId).distinct().count());

            Notebook.PriceChange expired = book.buyExpired(90_000);
            assertEquals("APPROVED", expired.status());
            assertEquals(90_000L, expired.activePrice());
            assertEquals(history, expired.history());
        }
    }

    @Test
    void INV_8_사이즈를_고치면_이전_사이즈에서_빠지고_고친_사이즈로_비교한다() {
        try (Notebook book = new Notebook(false)) {
            Notebook.PriceChange purchase = book.observe(TradeType.BUYING, 100_000, false);
            List<Notebook.Spread> before = book.observe(TradeType.SELLING, 150_000, false).history();
            assertEquals(List.of(50_000L), before.stream().map(Notebook.Spread::amountWon).toList());

            Notebook.PriceChange corrected = book.correctSize(purchase.collectionId());
            assertEquals("APPROVED", corrected.status());
            assertNull(corrected.activePrice());
            assertEquals(before, corrected.history());

            List<Notebook.Spread> other = book.sellCorrectedSize(160_000).history();
            assertEquals(List.of(60_000L), other.stream().map(Notebook.Spread::amountWon).toList());
            assertEquals(before, book.observe(TradeType.SELLING, 170_000, false).history());
        }
    }

    @Test
    void INV_7_이전_구매가만_취소하고_승인된_구매가와_차액을_유지한다() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            Notebook.PriceChange pending = book.observe(TradeType.BUYING, 100_000, true);
            assertEquals("UPDATED", pending.status());
            assertEquals(100_000L, pending.activePrice());
            assertTrue(pending.history().isEmpty());

            Notebook.PriceChange approved = book.observe(TradeType.BUYING, 120_000, false);
            assertEquals("APPROVED", approved.status());
            assertEquals(1, approved.history().size());
            Notebook.Spread first = approved.history().getFirst();
            assertEquals(30_000, first.amountWon());

            Notebook.PriceChange cancelled = book.resume();
            assertEquals(pending.replacementId(), cancelled.replacementId());
            assertEquals("CANCELLED", cancelled.status());
            assertEquals(List.of("요청한 수집보다 새로운 결과가 있습니다."), cancelled.reasons());
            assertEquals(120_000L, cancelled.activePrice());
            assertEquals(approved.history(), cancelled.history());
            List<Submission> published = book.request();
            assertEquals(1, published.size());
            assertEquals(first.id().toString(), published.getFirst().opportunity().id());

            Notebook.PriceChange updated = book.observe(TradeType.BUYING, 100_000, false);
            assertEquals(2, updated.history().size());
            Notebook.Spread second = updated.history().stream()
                    .filter(s -> !s.id().equals(first.id())).findFirst().orElseThrow();
            assertEquals(50_000, second.amountWon());
            assertEquals(first.sellingUpdateId(), second.sellingUpdateId());
            assertNotEquals(first.buyingUpdateId(), second.buyingUpdateId());
        }
    }

    @Test
    void INV_12_B의_전달_예약_저장에_실패하면_A의_판정과_예약을_유지하고_B만_재평가한다() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 165_000, false);
            book.observe(TradeType.BUYING, 100_000, false);
            String id = book.request().getFirst().opportunity().id();
            Notebook.MemberProgress pendingA = new Notebook.MemberProgress(id, "A", false, null, false);
            Notebook.MemberProgress pendingB = new Notebook.MemberProgress(id, "B", false, null, false);
            assertEquals(List.of(pendingA, pendingB), book.progress());

            Notebook.MemberProgress reservedA = new Notebook.MemberProgress(id, "A", true, "ELIGIBLE", true);
            assertEquals(List.of(reservedA, pendingB), book.failReservation("B"));
            assertEquals(List.of(reservedA, pendingB), book.progress());
            assertEquals(List.of(new QuoteRequest.Key(id, "A")), book.deliver().sent());

            List<Evaluation> retry = book.evaluate();
            assertEquals(1, retry.size());
            assertEquals("B", retry.getFirst().request().memberId());
            Notebook.MemberProgress reservedB = new Notebook.MemberProgress(id, "B", true, "ELIGIBLE", true);
            Notebook.MemberProgress deliveredA = new Notebook.MemberProgress(id, "A", true, "ELIGIBLE", false);
            assertEquals(List.of(deliveredA, reservedB), book.progress());
            assertTrue(book.evaluate().isEmpty());

            Notebook.Delivery delivery = book.deliver();
            assertEquals(List.of(new QuoteRequest.Key(id, "B")), delivery.sent());
            assertEquals(List.of("회원 B 모의 전달 완료"), delivery.attempts());
            assertTrue(book.progress().stream().noneMatch(Notebook.MemberProgress::awaitingDelivery));
            assertTrue(book.deliver().sent().isEmpty());
        }
    }

    @Test
    void INV_13_같은_금액의_새_차액은_각각_전달하고_이미_접수한_차액은_다시_보내지_않는다() {
        try (Notebook book = new Notebook(false)) {
            book.settings("B", 0, 60_000, true);
            assertTrue(book.observe(TradeType.SELLING, 150000, false).history().isEmpty());
            assertTrue(book.observe(TradeType.BUYING, 150000, false).history().isEmpty());
            assertTrue(book.request().isEmpty());
            book.observe(TradeType.BUYING, 100000, false);
            List<Notebook.Spread> history = book.observe(TradeType.BUYING, 100000, false).history();
            Set<String> ids = history.stream().map(row -> row.id().toString()).collect(Collectors.toSet());
            assertEquals(2, ids.size());
            assertEquals(history.getFirst().sellingUpdateId(), history.getLast().sellingUpdateId());
            assertNotEquals(history.getFirst().buyingUpdateId(), history.getLast().buyingUpdateId());

            List<Submission> accepted = book.request();
            assertEquals(2, accepted.size());
            assertEquals(ids, accepted.stream().map(s -> s.opportunity().id()).collect(Collectors.toSet()));
            assertTrue(book.request().isEmpty());
            assertEquals(4, book.evaluate().size());
            assertTrue(book.evaluate().isEmpty());
            Set<QuoteRequest.Key> expected = ids.stream()
                    .map(id -> new QuoteRequest.Key(id, "A")).collect(Collectors.toSet());
            List<QuoteRequest.Key> sent = book.deliver().sent();
            assertEquals(expected.size(), sent.size());
            assertEquals(expected, Set.copyOf(sent));
            assertTrue(book.deliver().attempts().isEmpty());
        }
    }

    @Test
    void INV_10_저장된_가격과_최초_할인을_유지하고_현재_설정으로_판정한다() {
        try (Notebook book = new Notebook(false)) {
            book.settings("B", 0, 60_000, true);
            book.observe(TradeType.SELLING, 150000, false);
            Notebook.Spread spread =
                    book.buy(new PurchaseOffer(100000, List.of(5000L)), false).history().getFirst();
            book.request();
            book.settings("A", 0, 60000, true);
            Evaluation a =
                    book.evaluate().stream()
                            .filter(e -> e.request().memberId().equals("A"))
                            .findFirst()
                            .orElseThrow();
            assertEquals(spread.id().toString(), a.request().key().opportunityId());
            assertEquals(
                    55000,
                    assertInstanceOf(Quote.Calculated.class, a.notification().quote()).profitWon());
            assertEquals(NotificationDecision.BELOW_MINIMUM, a.notification().decision());
            assertTrue(book.deliver().attempts().isEmpty());
        }
    }

    @Test
    void 회원_전체를_먼저_읽으면_바뀐_설정을_놓치고_한_명씩_읽으면_반영한다() {
        try (Notebook book = new Notebook(false)) {
            book.settings("A", 0, 5_000, true);
            book.settings("B", 0, 5_000, true);
            book.observe(TradeType.SELLING, 165_000, false);
            book.observe(TradeType.BUYING, 100_000, false);
            book.request();

            assertEquals(2, book.readTogether());
            book.settings("B", 0, 100_000, true);

            assertEquals(NotificationDecision.ELIGIBLE, decisionOfB(book.evaluateTogether()));
            assertEquals(NotificationDecision.BELOW_MINIMUM, decisionOfB(book.evaluate()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "B"})
    void 회원_전체를_한_트랜잭션에_저장하면_한_명의_실패로_아무_알림도_남지_않는다(String failed) {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 165_000, false);
            book.observe(TradeType.BUYING, 100_000, false);
            book.request();

            assertTrue(book.failTogether(failed).stream().noneMatch(Notebook.MemberProgress::completed));
            assertEquals(2, book.evaluate().size());
        }
    }

    @Test
    void INV_12_앞선_A의_저장이_실패해도_B를_계산하고_A만_다시_계산한다() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 165_000, false);
            book.observe(TradeType.BUYING, 100_000, false);
            book.request();

            assertEquals(List.of("B"), book.failReservation("A").stream()
                    .filter(Notebook.MemberProgress::completed).map(Notebook.MemberProgress::memberId).toList());
            assertEquals(List.of("A"), book.evaluate().stream().map(row -> row.request().memberId()).toList());
        }
    }

    @Test
    void 보낼_알림을_저장하지_않으면_실패한_A에게_다시_보내지_못한다() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 165_000, false);
            book.observe(TradeType.BUYING, 100_000, false);
            book.request();
            book.evaluate();

            List<List<QuoteRequest.Key>> sent = book.deliverUnsaved(2);
            assertEquals(List.of("B"), sent.getFirst().stream().map(QuoteRequest.Key::memberId).toList());
            assertEquals(List.of(), sent.getLast());
        }
    }

    private static NotificationDecision decisionOfB(List<Evaluation> evaluations) {
        return evaluations.stream()
                .filter(row -> row.request().memberId().equals("B"))
                .map(row -> row.notification().decision())
                .findFirst()
                .orElseThrow();
    }

    @Test
    void INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다() {
        try (Notebook book = new Notebook(false)) {
            Notebook.PriceChange first = book.observe(TradeType.BUYING, 100000, true);
            book.observe(TradeType.BUYING, 120000, false);
            Notebook.PriceChange cancelled = book.resume();
            assertEquals(first.replacementId(), cancelled.replacementId());
            assertEquals("CANCELLED", cancelled.status());
            assertEquals(120000, cancelled.activePrice());
            book.observe(TradeType.SELLING, 150000, false);
            book.messages();
            List<Submission> submissions = book.request();
            assertEquals(List.of("시장 → 회원별 알림  120,000원에 사서 150,000원에 팔 수 있습니다"), book.messages());
            assertEquals(1, submissions.size());
            assertEquals(120000, submissions.getFirst().opportunity().buyingWon());
            assertEquals(30000, submissions.getFirst().opportunity().spreadWon());
        }
    }

    @Test
    void INV_12_실패한_A만_다시_전달한다() {
        try (Notebook book = new Notebook(true)) {
            book.observe(TradeType.SELLING, 165000, false);
            book.observe(TradeType.BUYING, 100000, false);
            book.request();
            book.evaluate();
            assertEquals(List.of("회원 A 모의 전달 실패", "회원 B 모의 전달 완료"), book.deliver().attempts());
            assertEquals(List.of("회원 A 모의 전달 완료"), book.deliver().attempts());
            assertTrue(book.deliver().attempts().isEmpty());
        }
    }

    @Test
    void restoredPriceFromAnOlderCollectionCannotReachMemberQuotes() {
        try (Notebook notebook = new Notebook(false)) {
            notebook.observe(TradeType.BUYING, 100000, false);
            Notebook.PriceChange increase = notebook.observe(TradeType.BUYING, 160000, true);
            notebook.collectOnly(160000);
            Notebook.PriceChange cancelled = notebook.resume();
            assertEquals(increase.replacementId(), cancelled.replacementId());
            assertEquals("CANCELLED", cancelled.status());
            assertEquals(100000L, cancelled.activePrice());
            assertTrue(notebook.observe(TradeType.SELLING, 150000, false).history().isEmpty());
            assertTrue(notebook.request().isEmpty());
            assertTrue(notebook.evaluate().isEmpty());
            notebook.observe(TradeType.BUYING, 100000, false);
            assertEquals(2, notebook.request().getFirst().requests().size());
        }
    }

    @Test
    void cancellingOnlyAnIdentificationCorrectionKeepsTheOriginalCollectionEligible() {
        try (Notebook notebook = new Notebook(false)) {
            Notebook.PriceChange original = notebook.observe(TradeType.BUYING, 100000, false);
            Notebook.PriceChange correction = notebook.holdCorrection(original.collectionId());
            assertNull(correction.activePrice());
            assertNotEquals(original.replacementId(), correction.replacementId());
            notebook.collectOnly(160000);
            Notebook.PriceChange cancelled = notebook.resume();
            assertEquals(original.collectionId(), cancelled.collectionId());
            assertEquals("CANCELLED", cancelled.status());
            assertEquals(100000L, cancelled.activePrice());
            Notebook.Spread spread = notebook.observe(TradeType.SELLING, 150000, false).history().getFirst();
            assertEquals(50000, spread.amountWon());
            assertEquals(spread.id().toString(), notebook.request().getFirst().opportunity().id());
        }
    }

    @Test
    void INV_3_옮기는_도중_다시_260으로_식별하면_265를_지우고_260으로_되돌린다() {
        try (Notebook notebook = new Notebook(false)) {
            notebook.observe(TradeType.SELLING, 150000, false);
            notebook.observe(TradeType.BUYING, 100000, false);
            Notebook.SizePrices original = new Notebook.SizePrices(260, 100000L, 150000L, 50000L);
            Notebook.SizePrices none = new Notebook.SizePrices(265, null, null, null);
            assertEquals(List.of(original, none), notebook.board());

            notebook.identifyPurchase(265, true);
            assertEquals(
                    List.of(
                            new Notebook.SizePrices(260, null, 150000L, null),
                            new Notebook.SizePrices(265, 100000L, null, null)),
                    notebook.board());

            notebook.identifyPurchase(260, false);
            notebook.messages();
            Notebook.PriceChange cancelled = notebook.resume();

            assertEquals("CANCELLED", cancelled.status());
            assertEquals(List.of("수집 식별 순서가 일치하지 않습니다."), cancelled.reasons());
            assertEquals(List.of(original, none), notebook.board());
            assertTrue(notebook.messages().contains("수집 → 교체  100,000원의 사이즈를 다시 식별했습니다"));
        }
    }

    @ParameterizedTest
    @CsvSource({
            "120000, 30000, BELOW_MINIMUM, 0",
            "100000, 50000, ELIGIBLE,      1"
    })
    void oppositeApprovalCanCreateASpreadBeforeThePendingPurchaseIsCancelled(
            long latestPrice, long profit, NotificationDecision decisionForA, int deliveries) {
        try (Notebook book = new Notebook(false)) {
            book.settings("B", 0, 60_000, true);
            Notebook.PriceChange held = book.observe(TradeType.BUYING, 100000, true);
            Notebook.PriceChange sale = book.observe(TradeType.SELLING, 150000, false);
            assertEquals(50000, sale.history().getFirst().amountWon());
            UUID latest = book.collectOnly(latestPrice);
            assertNotEquals(held.collectionId(), latest);
            Notebook.PriceChange cancelled = book.resume();
            assertEquals(held.replacementId(), cancelled.replacementId());
            assertEquals("CANCELLED", cancelled.status());
            assertNull(cancelled.activePrice());
            assertEquals(List.of("요청한 수집보다 새로운 결과가 있습니다."), cancelled.reasons());
            assertEquals(sale.history(), cancelled.history());

            Submission batch = book.request().getFirst();
            assertEquals(sale.history().getFirst().id().toString(), batch.opportunity().id());
            List<Evaluation> evaluated = book.evaluate();
            assertEquals(2, evaluated.size());
            for (Evaluation row : evaluated) {
                Quote.Calculated quote = assertInstanceOf(Quote.Calculated.class, row.notification().quote());
                assertEquals(latestPrice, quote.netCostWon());
                assertEquals(profit, quote.profitWon());
            }
            assertEquals(decisionForA, evaluated.getFirst().notification().decision());
            assertEquals(NotificationDecision.BELOW_MINIMUM, evaluated.getLast().notification().decision());
            List<QuoteRequest.Key> sent = book.deliver().sent();
            assertEquals(deliveries, sent.size());
            if (deliveries == 1) {
                assertEquals(new QuoteRequest.Key(batch.opportunity().id(), "A"), sent.getFirst());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "true,  115000, 5000, ELIGIBLE",
            "false, 120000,    0, NO_PROFIT"
    })
    void INV_11_최대_할인이_같아도_A가_쓸_수_있는_할인이_없으면_알리지_않는다(
            boolean offersSmallDiscount, long costForA, long profitForA, NotificationDecision decisionForA) {
        try (Notebook book = new Notebook(false)) {
            book.settings("A", 5_000, 5_000, true);
            book.observe(TradeType.SELLING, 120_000, false);
            Notebook.PriceChange plain = book.observe(TradeType.BUYING, 120_000, false);
            assertTrue(plain.history().isEmpty());
            assertTrue(book.request().isEmpty());

            List<Long> discounts = offersSmallDiscount ? List.of(5_000L, 16_000L) : List.of(16_000L);
            List<Notebook.Spread> candidates = book.buy(new PurchaseOffer(120_000, discounts), false).history();
            assertEquals(1, candidates.size());
            Notebook.Spread candidate = candidates.getFirst();
            assertEquals(104_000, candidate.buyingWon());
            assertEquals(16_000, candidate.amountWon());
            List<Submission> batches = book.request();
            assertEquals(1, batches.size());
            Submission batch = batches.getFirst();
            assertEquals(candidate.id().toString(), batch.opportunity().id());
            QuoteRequest requestA = new QuoteRequest(batch.opportunity(), "A", 5_000);
            QuoteRequest requestB = new QuoteRequest(batch.opportunity(), "B", 0);
            assertEquals(List.of(requestA, requestB), batch.requests());
            // 요청에는 실제 적용액이 아니라 각 회원의 할인 한도가 기록된다.
            List<Evaluation> result = book.evaluate();
            assertEquals(batch.requests(), result.stream().map(row -> row.request()).toList());
            Notification a = result.getFirst().notification();
            assertEquals(decisionForA, a.decision());
            Quote.Calculated quote = assertInstanceOf(Quote.Calculated.class, a.quote());
            assertEquals(costForA, quote.netCostWon());
            assertEquals(profitForA, quote.profitWon());
            assertEquals(offersSmallDiscount ? List.of(requestA.key()) : List.of(), book.deliver().sent());
            Notification b = result.getLast().notification();
            assertEquals(NotificationDecision.NO_PROFIT, b.decision());
            assertEquals(0, assertInstanceOf(Quote.Calculated.class, b.quote()).profitWon());
            assertTrue(book.request().isEmpty());
            assertTrue(book.evaluate().isEmpty());
        }
    }

    @Test
    void pendingRequestUsesCurrentOffersWithinTheOriginalLimit() {
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 120000, false);
            book.buy(new PurchaseOffer(120000, List.of(16000L, 5000L)), false);
            Submission batch = book.request().getFirst();
            assertEquals(104000, batch.opportunity().buyingWon());
            book.settings("A", 0, 3000, true);
            book.buy(new PurchaseOffer(119000, List.of(2000L, 9000L)), false);
            Evaluation result = book.evaluate().getFirst();
            assertEquals(batch.opportunity().id(), result.request().opportunity().id());
            Quote.Calculated quote = assertInstanceOf(Quote.Calculated.class, result.notification().quote());
            assertEquals(117000, quote.netCostWon());
            assertEquals(3000, quote.profitWon());
            assertEquals(NotificationDecision.ELIGIBLE, result.notification().decision());
            assertTrue(book.evaluate().isEmpty());
        }
    }

    @Test
    void malformedBenefitsDoNotChangeMarketPrices() throws Exception {
        try (NotebookCommands commands = new NotebookCommands()) {
            commands.reply("{\"action\":\"reset\"}");
            for (String invalid : List.of("[true]", "[0]", "[120000]", "[-1]", "[1.5]", "null", "{}")) {
                String response = commands.reply("""
                        {"action":"buy","price":120000,"discounts":%s}
                        """.formatted(invalid));
                assertTrue(response.contains("\"error\""), response);
            }
            assertTrue(commands.reply("{\"action\":\"sell\",\"price\":150000}").contains("\"history\":[]"));
        }
    }
}
