package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.personal.application.ports.input.MemberSettings;
import demo.personal.application.ports.input.MemberSettings.Change;
import demo.personal.application.ports.input.PendingDeliveries;
import demo.personal.application.ports.input.PendingQuotes;
import demo.personal.application.ports.input.PendingQuotes.Evaluation;
import demo.personal.application.ports.input.QuoteRequestHandler;
import demo.personal.application.ports.input.QuoteRequestHandler.Submission;
import demo.personal.container.NotificationConfiguration;
import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.QuoteRequest.Key;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;

import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class Notebook implements AutoCloseable {
    record PriceChange(
            UUID collectionId,
            UUID replacementId,
            String status,
            List<String> reasons,
            @Nullable Long activePrice,
            List<Spread> history) {}

    record Spread(
            UUID id,
            UUID buyingUpdateId,
            UUID sellingUpdateId,
            long buyingWon,
            long sellingWon,
            long amountWon) {}

    record Delivery(List<Key> sent, List<String> attempts) {}

    private record Held(
            UUID flow, ProductId product, CollectionId collection, MessageEnvelope<?> approval) {}

    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private final ItemId item = new ItemId(UUID.randomUUID());
    private final DemoRuntime market;
    private final ByteArrayOutputStream log = new ByteArrayOutputStream();
    private final AnnotationConfigApplicationContext members;
    private final ProfitRelay relay;
    private Optional<PurchaseOffer> currentOffer = Optional.empty();
    private Optional<Held> held = Optional.empty();
    private Instant observedAt = NOW.minusSeconds(30);

    Notebook(boolean failFirstDelivery) {
        market = new DemoConfiguration().start(Clock.fixed(NOW, ZoneOffset.UTC));
        try {
            members =
                    NotificationConfiguration.start(
                            new PrintStream(log, true, StandardCharsets.UTF_8), failFirstDelivery);
        } catch (RuntimeException | Error failure) {
            market.close();
            throw failure;
        }
        relay = new ProfitRelay(market.publication(), members.getBean(QuoteRequestHandler.class));
        settings(5000, 50000, true);
        members.getBean(MemberSettings.class)
                .update(
                        Change.builder()
                                .memberId("B")
                                .subscribed(true)
                                .discountWon(0)
                                .minimumProfitWon(60000)
                                .deliveryAvailable(true)
                                .build());
    }

    PriceChange observe(TradeType side, long won, boolean delay) {
        if (side == TradeType.BUYING) {
            return buy(new PurchaseOffer(won, List.of()), delay);
        }
        UUID flow = UUID.randomUUID();
        CollectionReceipt receipt = collect(flow, side, won);
        return identify(flow, receipt.productId(), receipt.collectionId(), item, delay);
    }

    PriceChange buy(PurchaseOffer offer, boolean delay) {
        if (delay && held.isPresent()) {
            throw new IllegalStateException("보류한 승인을 먼저 재개하세요.");
        }
        UUID flow = UUID.randomUUID();
        CollectionReceipt receipt = collect(flow, TradeType.BUYING, offer.screeningPriceWon());
        currentOffer = Optional.of(offer);
        return identify(flow, receipt.productId(), receipt.collectionId(), item, delay);
    }

    UUID collectOnly(long won) {
        CollectionReceipt receipt = collect(UUID.randomUUID(), TradeType.BUYING, won);
        currentOffer = Optional.of(new PurchaseOffer(won, List.of()));
        return receipt.collectionId().value();
    }

    private CollectionReceipt collect(UUID flow, TradeType side, long won) {
        CollectionId id = new CollectionId(UUID.randomUUID());
        CollectionCommand command =
                CollectionCommand.builder()
                        .flowId(flow)
                        .collectionId(id)
                        .marketCode(side == TradeType.BUYING ? "구매" : "판매")
                        .marketProductCode("001")
                        .tradeType(side)
                        .price(BigDecimal.valueOf(won))
                        .collectedAt(observedAt)
                        .validUntil(NOW.plusSeconds(60))
                        .build();
        CollectionReceipt receipt = market.collection().collect(command);
        observedAt = observedAt.plusNanos(1000000);
        return receipt;
    }

    PriceChange holdCorrection(UUID collectionId) {
        if (held.isPresent()) {
            throw new IllegalStateException("보류한 승인을 먼저 재개하세요.");
        }
        CollectionId id = new CollectionId(collectionId);
        var source = market.collection().findCollection(id)
                .orElseThrow(() -> new IllegalArgumentException("수집 번호를 확인하세요."));
        if (!item.equals(source.itemId())) {
            throw new IllegalArgumentException("260으로 식별된 수집만 정정할 수 있습니다.");
        }
        return identify(UUID.randomUUID(), source.productId(), id, new ItemId(UUID.randomUUID()), true);
    }

    private PriceChange identify(
            UUID flow, ProductId product, CollectionId id, ItemId target, boolean delay) {
        market.collection()
                .updateItem(
                        UpdateItemCommand.builder()
                                .flowId(flow)
                                .collectionId(id)
                                .itemId(target)
                                .build());
        if (delay) {
            held = Optional.of(new Held(flow, product, id, market.holdNext(ApprovalRequest.class)));
        } else {
            market.drainMessages();
        }
        return result(flow, product, id);
    }

    PriceChange resume() {
        Held previous = held.orElseThrow(() -> new IllegalStateException("보류 중인 승인이 없습니다."));
        market.bus().dispatch(previous.approval());
        market.drainMessages();
        held = Optional.empty();
        return result(previous.flow(), previous.product(), previous.collection());
    }

    private PriceChange result(UUID flow, ProductId product, CollectionId id) {
        ReplacementId replacement = market.replacements().findByFlowId(flow).orElseThrow();
        ReplacementResult result = market.replacements().findById(replacement).orElseThrow();
        Long price =
                market.items()
                        .findActivePrice(product, item)
                        .map(value -> value.amount().longValueExact())
                        .orElse(null);
        List<Spread> history =
                market.profits().find(new ProfitQuery(item)).stream()
                        .map(
                                row ->
                                        new Spread(
                                                row.id().value(),
                                                row.buyingUpdateId().value(),
                                                row.sellingUpdateId().value(),
                                                row.buyingPrice().amount().longValueExact(),
                                                row.sellingPrice().amount().longValueExact(),
                                                row.amount().amount().longValueExact()))
                        .toList();
        return new PriceChange(
                id.value(),
                replacement.value(),
                result.status().name(),
                result.failures(),
                price,
                history);
    }

    List<Submission> request() {
        return relay.publishPending();
    }

    Change settings(long discount, long minimum, boolean subscribed) {
        Change change =
                Change.builder()
                        .memberId("A")
                        .subscribed(subscribed)
                        .discountWon(discount)
                        .minimumProfitWon(minimum)
                        .deliveryAvailable(true)
                        .build();
        members.getBean(MemberSettings.class).update(change);
        return change;
    }

    List<Evaluation> evaluate() {
        return currentOffer.map(offer -> members.getBean(PendingQuotes.class).processPending(offer))
                .orElseGet(List::of);
    }

    record MemberProgress(
            String opportunityId, String memberId, boolean completed,
            @Nullable String decision, boolean awaitingDelivery) {}

    List<MemberProgress> progress() {
        return members.getBean(JdbcTemplate.class).query(
                """
                select q.opportunity_id, q.member_id, q.completed, n.decision,
                       coalesce(not d.delivered, false) as awaiting_delivery
                from quote_request q
                left join notification n using (opportunity_id, member_id)
                left join delivery_outbox d on d.opportunity_id = q.opportunity_id
                                            and d.member_id = q.member_id
                order by q.request_order
                """,
                DataClassRowMapper.newInstance(MemberProgress.class));
    }

    List<MemberProgress> failReservationForB() {
        JdbcTemplate sql = members.getBean(JdbcTemplate.class);
        // 시연용 H2에서 이번 평가의 B 전달 예약만 거절한다.
        sql.execute("alter table delivery_outbox add constraint demo_stop_b check (member_id <> 'B') nocheck");
        try {
            evaluate();
        } catch (DataIntegrityViolationException failure) {
            if (!failure.getMostSpecificCause().toString().contains("DEMO_STOP_B")) throw failure;
            return progress();
        } finally {
            sql.execute("alter table delivery_outbox drop constraint demo_stop_b");
        }
        throw new IllegalStateException("B의 전달 예약이 발생하지 않았습니다. 두 회원이 대상인 시연을 초기화하세요.");
    }

    Delivery deliver() {
        log.reset();
        List<Key> sent = members.getBean(PendingDeliveries.class).deliverPending();
        return new Delivery(sent, log.toString(StandardCharsets.UTF_8).lines().toList());
    }

    @Override
    public void close() {
        try (market) {
            members.close();
        }
    }
}
