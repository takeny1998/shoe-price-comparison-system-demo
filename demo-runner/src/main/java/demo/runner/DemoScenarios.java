package demo.runner;

import demo.integration.application.PublicationService;
import demo.integration.domain.PublicationRound.Stage;
import demo.member.application.MemberInput;
import demo.member.application.MemberInput.Key;
import demo.member.domain.MemberNotification.Decision;
import demo.member.domain.MemberNotification.Delivery;
import demo.member.domain.MemberNotification.Rule;
import demo.opportunity.application.OpportunityInput.ReleaseResult;
import demo.opportunity.domain.MarketBook.Candidate;
import demo.opportunity.domain.MarketBook.Status;
import demo.product.domain.Observation;
import demo.product.domain.Observation.Raw;
import demo.product.domain.Observation.Rejection;
import demo.product.domain.Observation.Side;

import java.io.PrintStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static demo.product.domain.Observation.Side.BUY;
import static demo.product.domain.Observation.Side.SELL;

final class DemoScenarios {
    private static final String VARIANT = "별빛/270";
    private static final String OTHER_VARIANT = "등대/270";
    private static final Instant NOW = Instant.parse("2030-01-01T10:00:00Z");
    private static final Instant UNTIL = NOW.plusSeconds(60);
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private DemoScenarios() {}

    static void publication(PrintStream out) {
        out.println("공개 조정");
        normalPublication(out);
        reinterpretation(out);
        staleApprovals(out);
        conflictingBinding(out);
        releaseRecovery(out);
        expirationAndRebinding(out);
    }

    private static void normalPublication(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        publish(demo, "판매-초기", "판매1", SELL, 135000);
        require(demo.market.release("판매-초기").orElseThrow().candidates().isEmpty()
                && demo.market.notices("판매-초기").isEmpty(), "판매 시장만 있을 때 발행 의무가 생성됐습니다.");

        var buy = collect(demo, "매수-1", "구매1", BUY, 129000, -20, UNTIL);
        demo.start("정상", buy);
        require(demo.stage("정상").orElseThrow() == Stage.STARTED && demo.market.load().current("구매1").isEmpty(),
                "요청을 기록하자마자 상대 업무가 실행됐습니다.");
        var contribution = demo.runNext();
        require(demo.stage("정상").orElseThrow() == Stage.STARTED
                        && demo.market.load().current("구매1").orElseThrow().price() == 129000
                        && demo.query.find(VARIANT).isEmpty(),
                "기여 후 응답을 전달하기 전에 회차가 전이되었거나 공개 결과가 생겼습니다.");
        demo.runNext();
        require(demo.stage("정상").orElseThrow() == Stage.CONTRIBUTED && !demo.approvals.containsKey("정상"),
                "기여 응답과 승인 요청이 한 단계에서 처리됐습니다.");
        demo.runNext();
        require(demo.stage("정상").orElseThrow() == Stage.CONTRIBUTED
                        && demo.approvals.get("정상").isEmpty(),
                "Product 승인과 Integration 응답 처리가 분리되지 않았습니다.");
        var approval = demo.runNext();
        require(demo.stage("정상").orElseThrow() == Stage.APPROVED && demo.query.find(VARIANT).isEmpty(),
                "승인만으로 공개됐습니다.");
        var release = demo.runNext();
        var candidates = demo.query.find(VARIANT);
        require(candidates.size() == 1 && candidates.getFirst().spread() == 6000
                        && demo.market.notices("정상").size() == 1
                        && demo.stage("정상").orElseThrow() == Stage.APPROVED,
                "공개 상태·합성 후보·발행 의무 또는 단계 분리가 일치하지 않습니다.");
        demo.drain();
        require(demo.stage("정상").orElseThrow() == Stage.RELEASED, "공개 응답이 반영되지 않았습니다.");
        out.printf("S01 정상 공개  %s BUY 129000 / SELL 135000, %s → 조회 0, %s → 조회 0, %s → 차이 %d·발행 의무 1%n",
                buy.raw().eventId(), contribution, approval, release, candidates.getFirst().spread());

        publish(demo, "추가-구매", "구매2", BUY, 125000);
        publish(demo, "추가-판매", "판매2", SELL, 138000);
        var expired = collect(demo, "만료-관측", "판매-만료", SELL, 999000, -20, NOW);
        demo.start("만료-시장", expired);
        demo.drain();
        var trigger = collect(demo, "매수-2", "구매1", BUY, 128000, -10, UNTIL);
        demo.start("전체-평가", trigger);
        demo.drain();
        var pairs = demo.query.find(VARIANT);
        require(pairs.stream().map(Candidate::spread).toList().equals(List.of(7000, 10000, 10000, 13000))
                        && pairs.stream().noneMatch(pair -> pair.sell().listing().equals("판매-만료")),
                "공개를 촉발한 목록 이외의 시장 조합을 누락했거나 만료 시장을 사용했습니다.");
        out.printf("    전체 시장  BUY 128000·125000 / SELL 135000·138000 → 유효 조합 %s, 마감 시각에 도달한 판매 시장 제외%n",
                pairs.stream().map(Candidate::spread).toList());
    }

    private static void reinterpretation(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        var original = new Raw("해석-원본", "구매", BUY, 129000, true, NOW.minusSeconds(20), UNTIL);
        var unresolved = demo.product.record(original);
        require(!demo.start("미식별", unresolved) && !demo.hasPendingSteps(), "미식별 관측이 시장에 반영됐습니다.");
        demo.catalog.bind("구매", VARIANT);
        var interpreted = demo.reinterpret("구매");
        require(interpreted.raw().equals(original) && interpreted.revision() == 2
                        && demo.reinterpret("구매").equals(interpreted),
                "원본을 바꾸었거나 동일 해석이 버전을 증가시켰습니다.");
        demo.start("재해석", interpreted);
        demo.drain();
        require(demo.market.load().current("구매").orElseThrow().revision() == 2,
                "새 회차가 새 해석 버전을 사용하지 않았습니다.");
        out.printf("S02 재해석  %s 가격 %d 보존, 미식별 → %s, Revision %d → %d, 같은 해석은 %d 유지%n",
                original.eventId(), original.price(), interpreted.identity().variant(),
                unresolved.revision(), interpreted.revision(), interpreted.revision());
    }

    private static void staleApprovals(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        var old = collect(demo, "관측-A", "구매", BUY, 129000, -30, UNTIL);
        demo.start("구-ID", old);
        demo.runNext();
        demo.runNext();
        var current = collect(demo, "관측-B", "구매", BUY, 128000, -20, UNTIL);
        demo.start("신-ID", current);
        demo.drain();
        require(demo.approvals.get("구-ID").equals(Set.of(Rejection.STALE_ID))
                        && demo.stage("구-ID").orElseThrow() == Stage.CANCELLED
                        && demo.market.load().current("구매").orElseThrow().observationId().equals("관측-B"),
                "관측 ID를 별도로 거절하거나 새 관측의 상태를 보호하지 못했습니다.");

        var oldInterpretation = collect(demo, "관측-C", "구매", BUY, 127000, -10, UNTIL);
        demo.start("구-Revision", oldInterpretation);
        demo.runNext();
        demo.runNext();
        demo.catalog.rebind("구매", OTHER_VARIANT);
        var latestInterpretation = demo.reinterpret("구매");
        demo.start("신-Revision", latestInterpretation);
        demo.drain();
        require(demo.approvals.get("구-Revision").equals(Set.of(Rejection.STALE_REVISION))
                        && demo.stage("구-Revision").orElseThrow() == Stage.CANCELLED
                        && demo.market.load().current("구매").orElseThrow().revision() == 3,
                "같은 관측의 오래된 Revision을 별도로 거절하거나 최신 해석을 보호하지 못했습니다.");
        out.printf("S03 구 회차 거절  %s → 취소, 현재 관측 %s 유지 / %s Revision %d → %d, %s → 취소%n",
                demo.approvals.get("구-ID"), current.raw().eventId(), oldInterpretation.raw().eventId(),
                oldInterpretation.revision(), latestInterpretation.revision(), demo.approvals.get("구-Revision"));

        var sequential = new DemoRuntime(CLOCK, List.of());
        publish(sequential, "확정-P", "구매", BUY, 129000);
        sequential.start("임시-A", collect(sequential, "A", "구매", BUY, 128000, -15, UNTIL));
        sequential.runNext();
        sequential.start("임시-B", collect(sequential, "B", "구매", BUY, 127000, -10, UNTIL));
        sequential.runNext();
        sequential.runNext();
        collect(sequential, "C", "구매", BUY, 126000, -5, UNTIL);
        while (sequential.market.load().status("임시-A").orElseThrow() != Status.CANCELLED) {
            sequential.runNext();
        }
        require(sequential.market.load().current("구매").orElseThrow().observationId().equals("B"),
                "A의 보상이 후속 B를 덮었습니다.");
        sequential.drain();
        require(sequential.stage("임시-B").orElseThrow() == Stage.CANCELLED
                        && sequential.market.load().current("구매").orElseThrow().observationId().equals("확정-P"),
                "이미 취소한 A가 B 보상 이후 복원됐습니다.");
        out.println("    연속 보상  확정-P → 임시-A → 임시-B → A 취소 후 B 유지 → B 취소 후 확정-P 복원");
    }

    private static void conflictingBinding(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        var first = demo.catalog.bind("목록-충돌", VARIANT);
        try {
            demo.catalog.bind("목록-충돌", OTHER_VARIANT);
            throw new AssertionError("이중 귀속을 허용했습니다.");
        } catch (IllegalStateException expected) {
            require(demo.catalog.resolve("목록-충돌").orElseThrow().equals(first), "충돌이 기존 연결을 변경했습니다.");
            out.printf("S04 연결 충돌  목록-충돌 %s → %s 요청 거절, 기존 세대 %d 유지%n",
                    VARIANT, OTHER_VARIANT, first.generation());
        }
    }

    private static void releaseRecovery(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        publish(demo, "판매-대기", "판매", SELL, 135000);
        demo.start("복구", collect(demo, "BUY-복구", "구매", BUY, 129000, -15, UNTIL));
        for (int step = 0; step < 4; step++) {
            demo.runNext();
        }
        demo.market.failNextCommit = true;
        demo.runNext();
        require(demo.releaseResults.get("복구") == ReleaseResult.RETRY
                        && demo.market.load().status("복구").orElseThrow() == Status.APPLIED
                        && demo.market.release("복구").isEmpty()
                        && demo.query.find(VARIANT).isEmpty()
                        && demo.market.notices("복구").isEmpty(), "확정 실패 때 일부 상태가 남았습니다.");
        out.println("S05 실패·중복  복구 회차 첫 확정 실패 → 공개 이력 0·조회 0·발행 의무 0");

        demo.failNextNotice = true;
        demo.runNext();
        require(demo.releaseResults.get("복구") == ReleaseResult.COMMITTED, "확정 재시도가 반영되지 않았습니다.");
        demo.drain();
        var notice = demo.market.notices("복구").getFirst();
        require(!notice.delivered() && demo.query.find(VARIANT).size() == 1
                        && demo.stage("복구").orElseThrow() == Stage.RELEASED,
                "후속 전달 실패가 공개를 취소했거나 발행 의무를 보존하지 못했습니다.");
        demo.queueApprovalReply("복구", false);
        demo.queuePublication(new PublicationService.Release("복구"));
        demo.retryNotice(notice.candidate().id());
        demo.drain();
        require(demo.releaseResults.get("복구") == ReleaseResult.ALREADY_RELEASED
                        && demo.market.notices("복구").size() == 1 && demo.market.notices("복구").getFirst().delivered()
                        && demo.market.release("복구").orElseThrow().candidates().size() == 1
                        && demo.stage("복구").orElseThrow() == Stage.RELEASED,
                "재전달 중 공개가 중복되거나 이미 확정된 회차가 취소됐습니다.");
        out.println("    복구  재시도 공개 1 → 후보 전달 실패에도 공개 1 → 중복 승인·공개 요청 이후 발행 의무 1, 전달 완료");
    }

    private static void expirationAndRebinding(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of());
        var id = seedPair(demo);
        var notice = demo.market.notices("공통-후보").getFirst();
        var history = demo.market.release("공통-후보").orElseThrow();
        var raw = demo.observation("공통-후보").orElseThrow().raw();
        require(demo.queryAt(UNTIL.minusNanos(1)).find(VARIANT).size() == 1
                        && demo.queryAt(UNTIL).find(VARIANT).isEmpty()
                        && demo.queryAt(UNTIL.plusSeconds(1)).find(VARIANT).isEmpty()
                        && demo.market.release("공통-후보").orElseThrow().equals(history)
                        && demo.observation("공통-후보").orElseThrow().raw().equals(raw)
                        && demo.market.notices("공통-후보").equals(List.of(notice)),
                "만료 조회가 경계에 어긋났거나 원본·공개 이력·발행 의무를 변경했습니다.");
        out.printf("S06 만료 조회  후보 %s, validUntil %s 직전 1·경계 0·이후 0, 원본·공개 이력 보존%n",
                id, UNTIL);

        demo.catalog.rebind("구매", OTHER_VARIANT);
        demo.reinterpret("구매");
        require(demo.query.find(VARIANT).isEmpty() && demo.query.find(OTHER_VARIANT).isEmpty(),
                "재식별 후 이전 상품이 오염됐거나 새 상품이 자동 공개됐습니다.");
        demo.catalog.rebind("구매", VARIANT);
        require(demo.query.find(VARIANT).isEmpty() && demo.observation("공통-후보").orElseThrow().raw().equals(raw),
                "이전 연결 세대의 가격이 되살아났거나 관측이 바뀌었습니다.");
        var sell = collect(demo, "판매-재평가", "판매", SELL, 136000, -10, UNTIL);
        demo.start("재평가", sell);
        demo.drain();
        require(demo.market.release("재평가").orElseThrow().candidates().isEmpty()
                        && demo.market.notices("재평가").isEmpty(),
                "새 공개 평가가 이전 연결 세대의 구매 가격을 사용했습니다.");
        out.printf("    재식별  구매 %s → %s → %s, 이전 공개 가격 비노출, 새 회차 필요, 원본 %s 유지%n",
                VARIANT, OTHER_VARIANT, VARIANT, raw.eventId());
    }

    static void personalization(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of(new Rule("A", true, 4000, "가상-높음"),
                new Rule("B", true, 4000, "가상-낮음"), new Rule("C", true, 4000, "가상-미제공")));
        var id = seedPair(demo);
        var common = demo.query.find(VARIANT).getFirst();
        var a = demo.notification(new Key(id, "A"));
        var b = demo.notification(new Key(id, "B"));
        var c = demo.notification(new Key(id, "C"));
        require(a.decision() == Decision.ELIGIBLE && b.decision() == Decision.BELOW_THRESHOLD
                        && c.decision() == Decision.CALCULATION_FAILED
                        && b.delivery() == Delivery.NONE && c.delivery() == Delivery.NONE
                        && demo.sends.size() == 1 && demo.sends.getFirst().key().memberId().equals("A")
                        && demo.query.find(VARIANT).equals(List.of(common)),
                "회원 조건·계산 실패·발송 자격을 구분하지 못했거나 공통 후보가 변경됐습니다.");
        out.printf("개인화  공통 후보 %s 차이 %d 유지, 기준 4000에서 A 견적 7000 → 적격, B 견적 2000 → 정상 미발송, C 견적 없음 → 계산 실패%n",
                id, common.spread());
    }

    static void notification(PrintStream out) {
        var demo = new DemoRuntime(CLOCK, List.of(new Rule("A", true, 4000, "가상-높음"),
                new Rule("B", true, 4000, "가상-높음")));
        demo.failFirstDeliveryToA = true;
        var id = seedPair(demo);
        var a = new Key(id, "A");
        var b = new Key(id, "B");
        require(demo.notification(a).delivery() == Delivery.FAILED && demo.notification(b).delivery() == Delivery.SENT
                        && demo.query.find(VARIANT).size() == 1, "A 전달 실패가 B 성공 또는 공개에 영향을 주었습니다.");
        out.printf("알림  후보 %s / 첫 전달 A 실패, B 성공, 공개 결과 1 유지%n", id);

        demo.member.onCandidate(new MemberInput.Candidate(id));
        demo.member.retry(a);
        demo.member.retry(a);
        demo.member.retry(b);
        demo.member.onDelivery(a, 1, false);
        demo.drain();
        require(demo.notification(a).delivery() == Delivery.SENT && demo.notification(b).delivery() == Delivery.SENT
                        && demo.sends.stream().map(intent -> intent.key().memberId() + intent.attempt()).toList()
                        .equals(List.of("A1", "B1", "A2")), "재시도가 다른 수신자에게 전파되거나 동일 의무를 중복 송신했습니다.");
        out.println("    재시도  A 2차 성공, B 1차 성공 유지, 송신 시도 A1·B1·A2");
    }

    private static String seedPair(DemoRuntime demo) {
        publish(demo, "공통-판매", "판매", SELL, 135000);
        publish(demo, "공통-후보", "구매", BUY, 129000);
        return demo.query.find(VARIANT).getFirst().id();
    }

    private static void publish(DemoRuntime demo, String round, String listing, Side side, int price) {
        demo.start(round, collect(demo, round, listing, side, price, -20, UNTIL));
        demo.drain();
    }

    private static Observation collect(DemoRuntime demo, String event, String listing, Side side,
                                       int price, long secondsFromNow, Instant validUntil) {
        if (demo.catalog.resolve(listing).isEmpty()) {
            demo.catalog.bind(listing, VARIANT);
        }
        demo.product.record(new Raw(event, listing, side, price, true, NOW.plusSeconds(secondsFromNow), validUntil));
        return demo.reinterpret(listing);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
