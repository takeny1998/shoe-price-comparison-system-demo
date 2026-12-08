package demo;

import java.util.Optional;
import demo.common.messaging.OpportunityMessages.ContributionAction;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.common.domain.valueobject.BindingText;
import demo.integration.application.ports.input.service.IntegrationApplicationService.IntegrationResult;
import demo.member.application.ports.input.handler.query.NotificationQueryHandler.NotificationResult;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MemoryMessageBus.FailureKind;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages.ContributionRequest;
import demo.common.messaging.OpportunityMessages.ContributionCommand;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.common.messaging.ProductMessages.IntegrationCreation;
import demo.member.application.ports.input.service.MemberApplicationService.RegisterMemberCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class DemoFailureScenario {
    static void run() {
        final Instant now = Instant.parse("2026-12-05T00:00:00Z");
        final Instant expires = now.plusSeconds(300);
        try (final DemoRuntime demo = new DemoConfiguration().start(Clock.fixed(now, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            final BindingText binding = new BindingText("BUY-A:001");
            final UUID entry = demo.catalog().registerEntry(new RegisterCommand(List.of(binding))).entry().id().value();
            final ProductMarketId market = new ProductMarketId("BUY-A", "001");
            final BigDecimal price = BigDecimal.valueOf(100_000);
            final CollectionCommand current = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                    market, TradeType.BUYING, new Money(price), now, expires);
            final CollectionReceipt collected = demo.collect(current);
            demo.interpret(collected, binding, current.flowId(), now);
            demo.drainMessages();

            final UUID staleFlow = UUID.randomUUID();
            demo.bus().enqueue(new MessageEnvelope<>(UUID.randomUUID(), staleFlow, null,
                    new IntegrationCreation(collected.productId().value(), collected.observationId().value(), 1, entry,
                            market.marketCode(), market.marketProductCode(), TradeType.BUYING.name(), price,
                            now.minusSeconds(1), now, expires)));
            demo.drainMessages();
            final IntegrationId stale = demo.integrations().findByFlowId(staleFlow).orElseThrow();
            final IntegrationResult integration = demo.integrations().findById(stale).orElseThrow();
            print("기여 실패", integration.status().name(), integration.failures());

            final MemberId member = demo.members().register(new RegisterMemberCommand(true, 0, new Money(BigDecimal.ONE))).memberId();
            final ProfitNotice unavailableQuote = new ProfitNotice(UUID.randomUUID(), entry, collected.productId().value(),
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), price, price.add(BigDecimal.TEN));
            demo.bus().enqueue(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), null,
                    new NotificationCandidate(member.value(), unavailableQuote)));
            demo.drainMessages();
            final NotificationResult notification = demo.notifications().findNotification(member, unavailableQuote.profitId()).orElseThrow();
            print("회원 견적 실패", notification.status().name(), notification.failures());

            final UUID staleIntegrationId = UUID.randomUUID();
            final ContributionRequest staleRequest = new ContributionRequest(staleIntegrationId, collected.productId().value(), collected.observationId().value(),
                            1, market.marketCode(), market.marketProductCode(), entry, null, null, now, now, expires);
            demo.bus().dispatch(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                    ContributionCommand.builder()
                            .integrationId(staleIntegrationId)
                            .action(ContributionAction.PENDING)
                            .contribution(Optional.of(staleRequest))
                            .build()));
            final FailureKind rejected = demo.bus().failed().getLast().kind();
            if (rejected != FailureKind.INPUT_REJECTED) {
                throw new IllegalStateException("기여 입력 거절을 확인할 수 없습니다.");
            }
            System.out.println("입력 거절: 매도 가격이나 매수 가격이 필요합니다.");
        }
    }

    private static void print(final String heading, final String status, final List<String> failures) {
        System.out.printf("업무 실패 - %s (%s): %s%n", heading, status, String.join(", ", failures));
    }
}
