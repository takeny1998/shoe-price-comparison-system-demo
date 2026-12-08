package demo;

import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterResult;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.member.application.ports.input.service.MemberApplicationService.RegisterMemberCommand;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler.NotificationResult;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoApplication {

    public static void main(final String[] args) {
        if (List.of(args).contains("--failure-demo")) {
            DemoFailureScenario.run();
            return;
        }
        final Instant observedAt = Instant.parse("2026-12-05T00:00:00Z");
        final Instant validUntil = observedAt.plus(Duration.ofDays(1));
        final Instant processedAt = observedAt.plusSeconds(60);
        try (final DemoRuntime demo = new DemoConfiguration().start(Clock.fixed(processedAt, ZoneOffset.UTC), delivery -> true,
                receipt -> {})) {
            final BindingText buyKey = new BindingText("BUY-A:001");
            final BindingText sellKey = new BindingText("SELL-B:001");
            final RegisterResult registered = demo.catalog().registerEntry(new RegisterCommand(List.of(buyKey, sellKey)));
            final MemberId memberA = demo.members().register(new RegisterMemberCommand(true, 2, new Money(new BigDecimal("50000")))).memberId();
            final MemberId memberB = demo.members().register(new RegisterMemberCommand(true, 0, new Money(new BigDecimal("60000")))).memberId();
            demo.routeMember(memberA, true);
            demo.routeMember(memberB, true);

            final CollectionCommand buying = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                    new ProductMarketId("BUY-A", "001"), TradeType.BUYING, new Money(new BigDecimal("100000")),
                    observedAt, validUntil);
            final CollectionCommand selling = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                    new ProductMarketId("SELL-B", "001"), TradeType.SELLING, new Money(new BigDecimal("150000")),
                    observedAt, validUntil);
            demo.interpret(demo.collect(buying), buyKey, buying.flowId(), processedAt);
            demo.drainMessages();
            final ProfitQuery query = new ProfitQuery(registered.entry().id());
            System.out.printf("구매 시장만 확정했을 때 공개 결과 %d건%n", demo.profits().find(query).size());
            demo.interpret(demo.collect(selling), sellKey, selling.flowId(), processedAt);
            demo.drainMessages();
            if (!demo.bus().failed().isEmpty()) {
                throw new IllegalStateException("합성 메시지 처리 실패", demo.bus().failed().getFirst().cause());
            }
            final ProfitFindResult profit = demo.profits().find(query).getFirst();
            final NotificationResult a = demo.notifications().findNotification(memberA, profit.id().value()).orElseThrow();
            final NotificationResult b = demo.notifications().findNotification(memberB, profit.id().value()).orElseThrow();
            System.out.printf("공개 차액 %s원%n", profit.amount().amount());
            System.out.printf("회원 A %s원, %s%n", a.profit().map(Money::amount).map(BigDecimal::toPlainString).orElse("미산정"), describe(a.status()));
            System.out.printf("회원 B %s원, %s%n", b.profit().map(Money::amount).map(BigDecimal::toPlainString).orElse("미산정"), describe(b.status()));
            System.out.printf("모의 전달 완료 %d건%n", demo.deliverPending());
        }
    }

    private static String describe(final demo.member.domain.valueobject.NotificationStatus status) {
        return switch (status) {
            case SATISFIED -> "전달 적격";
            case CALCULATED -> "최소 기준 미달";
            case PENDING -> "계산 대기";
            case FAILED -> "실패";
        };
    }
}
