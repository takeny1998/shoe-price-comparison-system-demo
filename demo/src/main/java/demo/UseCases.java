package demo;

import demo.Notebook.MemberProgress;
import demo.Notebook.PriceChange;
import demo.Notebook.SizePrices;
import demo.Notebook.Spread;
import demo.common.domain.valueobject.TradeType;
import demo.personal.application.ports.input.PendingQuotes.Evaluation;
import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;

import org.jspecify.annotations.Nullable;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** 따라 하기의 여섯 상황. 번호와 순서는 README, docs/demo.md, demo.ipynb와 같다. */
final class UseCases {
    static final int COUNT = 6;

    private final PrintStream out;

    private UseCases(PrintStream out) {
        this.out = out;
    }

    static void runAll(PrintStream out) {
        for (int number = 1; number <= COUNT; number++) {
            if (number > 1) {
                out.println();
            }
            run(number, out);
        }
    }

    static void run(int number, PrintStream out) {
        UseCases cases = new UseCases(out);
        switch (number) {
            case 1 -> cases.onePriceChanges();
            case 2 -> cases.sizeIsCorrected();
            case 3 -> cases.newerPriceIsKept();
            case 4 -> cases.membersSeeTheSameProduct();
            case 5 -> cases.oneMemberFailsToSave();
            case 6 -> cases.oneDeliveryFails();
            default -> throw new IllegalArgumentException("1부터 " + COUNT + "까지의 번호를 고르세요.");
        }
    }

    private void onePriceChanges() {
        begin("1. 한쪽 가격만 바뀌었을 때", "구매가만 바뀌었는데 판매가도 다시 조회해야 하는가?");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            step("판매가 15만 원을 한 번 수집합니다.");
            step("구매가가 12만 원에서 10만 원으로 바뀝니다.");
            book.observe(TradeType.BUYING, 120_000, false);
            List<Spread> history = book.observe(TradeType.BUYING, 100_000, false).history();
            long sales = history.stream().map(Spread::sellingUpdateId).distinct().count();
            result("차액 %s. 사용한 판매가 %d건", spreads(history), sales);
        }
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.SELLING, 150_000, false);
            PriceChange expired = book.buyExpired(100_000);
            step("같은 판매가에, 비교하는 시각에 유효기간이 끝나는 구매가 10만 원을 반영합니다.");
            result("저장된 구매가 %s, 차액 %s", won(expired.activePrice()), spreads(expired.history()));
        }
        reason("외부 응답을 기다리는 사이에도 가격은 바뀝니다. 그래서 저장한 가격끼리 비교하고,",
                "오래된 가격은 유효기간으로 걸러 냅니다.");
        without("매번 판매가까지 다시 조회해야 하고, 응답을 기다리는 사이 구매가가 또 바뀔 수 있습니다.",
                "유효기간을 보지 않으면 이미 만료된 10만 원으로 50,000원이 남는다고 알립니다.");
        code("시장: ComparisonDomainServiceImpl.compare");
        end("NotebookTest.INV_8_구매가만_바뀌면_같은_판매가로_다시_비교하고_만료된_구매가는_뺀다");
    }

    private void sizeIsCorrected() {
        begin("2. 사이즈를 잘못 식별했을 때", "맞는 사이즈에 새로 쓰면, 잘못 쓴 가격은 저절로 사라지는가?");
        try (Notebook book = new Notebook(false)) {
            UUID collectionId = book.observe(TradeType.BUYING, 100_000, false).collectionId();
            book.messages();
            step("신발을 260으로 보고 구매가 10만 원을 반영했습니다.");
            prices(book);
            book.correctSize(collectionId);
            step("상품 정보가 바뀌어, 260이 아니라 265였다고 밝혀집니다.");
            messages(book);
            prices(book);
        }
        try (Notebook book = new Notebook(false)) {
            UUID collectionId = book.observe(TradeType.BUYING, 100_000, false).collectionId();
            book.holdCorrection(collectionId);
            book.messages();
            step("이번에는 맞게 본 260이 265로 잘못 바뀌었고, 이를 확인하기 전에 새 가격이 수집됩니다.");
            prices(book);
            book.collectOnly(130_000);
            book.resume();
            messages(book);
            prices(book);
        }
        reason("새로 쓰기만 하면 260에 잘못 쓴 가격이 남습니다. 그래서 틀린 사이즈를 지우고 맞는 사이즈에 쓰는 일을 함께 하고,",
                "그 반영을 취소할 때도 두 사이즈를 모두 되돌립니다.");
        without("260에 남은 가격으로, 살 수 없는 사이즈를 계속 알립니다.",
                "되돌리지 않으면 265에 틀린 가격이 남고, 260의 맞는 가격은 사라집니다.");
        code("수집: CollectionDomainServiceImpl.approveReplacement",
                "교체: ReplacementApprovalSaga.rollback",
                "시장: UpdateDomainServiceImpl.cancelUpdate");
        end("NotebookTest.INV_8_사이즈를_고치면_이전_사이즈에서_빠지고_고친_사이즈로_비교한다,",
                "NotebookTest.INV_7_지난_사이즈_수정을_취소하면_두_사이즈를_모두_되돌린다");
    }

    private void newerPriceIsKept() {
        begin("3. 취소하려는데 새 가격이 이미 있을 때", "지난 가격을 취소하면 먼저 반영된 새 가격도 사라지는가?");
        try (Notebook book = new Notebook(false)) {
            book.observe(TradeType.BUYING, 100_000, true);
            book.observe(TradeType.BUYING, 120_000, false);
            book.messages();
            step("구매가 10만 원을 반영하고 확인하기 전에, 새로 수집한 12만 원이 먼저 반영됩니다.");
            PriceChange late = book.resume();
            step("뒤늦게 10만 원을 확인합니다.");
            messages(book);
            result("지금 구매가 %s. 이미 더 새로운 가격이 있어 되돌리지 않습니다", won(late.activePrice()));
        }
        reason("되돌리는 사이에도 가격은 앞으로 나아갑니다. 그래서 가격마다 어느 반영이 썼는지 남기고,",
                "취소할 반영이 쓴 가격일 때만 되돌립니다.");
        without("무조건 되돌리면, 방금 반영된 12만 원까지 지워집니다.");
        code("시장: UpdateDomainServiceImpl.cancelUpdate");
        end("NotebookTest.INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다");
    }

    private void membersSeeTheSameProduct() {
        begin("4. 같은 상품을 여러 회원이 볼 때", "같은 상품인데 왜 회원마다 결과가 다른가?");
        try (Notebook book = new Notebook(false)) {
            book.settings("A", 5_000, 5_000, true);
            book.settings("B", 0, 5_000, true);
            book.observe(TradeType.SELLING, 120_000, false);
            step("A는 5천 원까지 할인받고 B는 할인이 없습니다. 최소 수익은 둘 다 5천 원입니다.");
            List<Spread> plain = book.observe(TradeType.BUYING, 120_000, false).history();
            step("구매가와 판매가가 모두 12만 원이고 할인이 없습니다.");
            result("남는 상품 %d건, 회원별 계산 %d건", plain.size(), requestCount(book));
            PurchaseOffer offer = new PurchaseOffer(120_000, List.of(5_000L, 16_000L));
            List<Spread> discounted = book.buy(offer, false).history();
            step("5천 원과 1만 6천 원 할인이 생깁니다.");
            result("가장 좋은 할인으로 차액 %s, 회원별 계산 %d건", spreads(discounted), requestCount(book));
            evaluateAndDeliver(book);
        }
        reason("모든 상품을 회원마다 계산하면 회원이 늘수록 계산도 늘어납니다. 그래서 가장 좋은 할인으로 상품을 먼저 고르고,",
                "회원별 수익은 각자 쓸 수 있는 할인으로 다시 계산합니다.");
        without("가장 좋은 할인으로 구한 16,000원을 그대로 알리면, A에게는 11,000원을 부풀리고 B에게는 남지 않는 상품을 알립니다.");
        code("회원별 알림: PurchaseOffer.screeningPriceWon",
             "회원별 알림: NotificationApplicationService.evaluateCurrent");
        end("NotebookTest.INV_11_최대_할인이_같아도_A가_쓸_수_있는_할인이_없으면_알리지_않는다");
    }

    private void oneMemberFailsToSave() {
        begin("5. 한 회원의 저장이 실패했을 때", "한 명이 실패하면 모두 다시 처리해야 하는가?");
        try (Notebook book = new Notebook(false)) {
            bothMembersQualify(book);
            List<MemberProgress> failed = book.failReservationForB();
            step("B의 알림을 저장할 때만 실패하게 합니다.");
            result("저장된 알림 %s", names(failed.stream()
                    .filter(MemberProgress::awaitingDelivery)
                    .map(MemberProgress::memberId)
                    .toList()));
            List<String> retried = book.evaluate().stream().map(row -> row.request().memberId()).toList();
            step("다시 실행합니다.");
            result("다시 계산한 회원 %s, 알림 %s", names(retried), deliver(book));
        }
        reason("회원 전체를 한 트랜잭션으로 묶으면 한 명의 실패로 모두 되돌아갑니다.", "그래서 회원 한 명씩 계산하고 저장합니다.");
        without("B의 실패로 A의 알림까지 사라지고, 두 명을 모두 다시 계산합니다.");
        code("회원별 알림: NotificationApplicationService.evaluateCurrent");
        end("NotebookTest.INV_12_B의_전달_예약_저장에_실패하면_A의_판정과_예약을_유지하고_B만_재평가한다");
    }

    private void oneDeliveryFails() {
        begin("6. 알림 전송이 실패했을 때", "전송에 실패하면 이미 받은 회원에게도 다시 보내는가?");
        try (Notebook book = new Notebook(true)) {
            bothMembersQualify(book);
            book.evaluate();
            step("A의 첫 전송만 실패하게 합니다.");
            result("첫 번째 전송: 알림 %s", deliver(book));
            result("두 번째 전송: 알림 %s", deliver(book));
            result("세 번째 전송: 알림 %s", deliver(book));
        }
        reason("보낼 알림을 저장해 두고 전송에 성공한 것만 완료로 바꿉니다. 그래서 실패한 알림만 다시 보냅니다.");
        without("실패를 남기지 않으면 A는 알림을 받지 못하고, 모두 다시 보내면 B는 같은 알림을 두 번 받습니다.");
        code("회원별 알림: DeliveryOutboxScheduler.deliverPending");
        end("NotebookTest.INV_12_실패한_A만_다시_전달한다");
    }

    private void bothMembersQualify(Notebook book) {
        book.observe(TradeType.SELLING, 165_000, false);
        book.observe(TradeType.BUYING, 100_000, false);
        book.request();
        step("구매가 10만 원, 판매가 16만 5천 원입니다. A와 B 모두 최소 수익 5만 원을 넘습니다.");
    }

    private void evaluateAndDeliver(Notebook book) {
        for (Evaluation row : book.evaluate()) {
            if (row.notification().quote() instanceof Quote.Calculated quote) {
                result("회원 %s: 실구매가 %s, 수익 %s, 최소 수익 %s", row.request().memberId(),
                        won(quote.netCostWon()), won(quote.profitWon()), won(row.notification().minimumProfitWon()));
            }
        }
        result("알림 %s", deliver(book));
    }

    private static int requestCount(Notebook book) {
        return book.request().stream().mapToInt(batch -> batch.requests().size()).sum();
    }

    private static String deliver(Notebook book) {
        return names(book.deliver().sent().stream().map(QuoteRequest.Key::memberId).toList());
    }

    private static String names(List<String> members) {
        return members.isEmpty() ? "없음" : String.join(", ", members);
    }

    private static String spreads(List<Spread> history) {
        return history.isEmpty() ? "없음"
                : String.join(", ", history.stream().map(Spread::amountWon).sorted().map(UseCases::won).toList());
    }

    private static String won(@Nullable Long amount) {
        return amount == null ? "없음" : String.format(Locale.KOREA, "%,d원", amount);
    }

    private void begin(String title, String question) {
        out.println(title);
        out.println("질문    " + question);
    }

    private void step(String text) {
        out.println("상황    " + text);
    }

    private void prices(Notebook book) {
        SizePrices prices = book.purchasePrices();
        result("260 구매가 %s, 265 구매가 %s", won(prices.size260()), won(prices.size265()));
    }

    private void messages(Notebook book) {
        book.messages().forEach(line -> out.println("메시지  " + line));
    }

    private void result(String format, Object... values) {
        out.println("결과    → " + String.format(Locale.KOREA, format, values));
    }

    private void reason(String... lines) {
        out.println("이유    " + String.join("\n        ", lines));
    }

    private void without(String... lines) {
        out.println("없다면  " + String.join("\n        ", lines));
    }

    private void code(String... places) {
        out.println("코드    " + String.join("\n        ", places));
    }

    private void end(String... tests) {
        out.println("테스트  " + String.join("\n        ", tests));
    }
}
