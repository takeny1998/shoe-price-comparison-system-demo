package demo;

import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingTransferResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.TransferBindingsCommand;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.ports.input.service.MemberApplicationService.RegisterMemberCommand;
import demo.member.domain.valueobject.NotificationStatus;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.outbox.OutboxStatus;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import demo.product.application.ports.input.service.ProductApplicationService.ObservationFindResult;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class DemoFlowAcceptanceTest {
    private static final Instant OBSERVED = Instant.parse("2026-12-05T00:00:00Z");
    private static final Instant NOW = OBSERVED.plusSeconds(60);
    private static final BindingText BUY = new BindingText("BUY-A:001");
    private static final BindingText SELL = new BindingText("SELL-B:001");

    @Test
    void isolatesRuntimeStateAndClosesOnlyTheOwnedContext() {
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        try (final DemoRuntime first = DemoConfiguration.start(clock, delivery -> true, receipt -> {})) {
            final CatalogEntryId entry = registerCatalog(first);
            final ConfigurableApplicationContext secondContext;
            try (final DemoRuntime second = DemoConfiguration.start(clock, delivery -> true, receipt -> {})) {
                secondContext = second.context();
                assertNotSame(first.bus(), second.bus());
                assertTrue(first.catalog().findEntry(entry).isPresent());
                assertTrue(second.catalog().findEntry(entry).isEmpty());
                assertEquals("close", secondContext.getBeanFactory().getBeanDefinition("validatorFactory").getDestroyMethodName());
            }
            assertFalse(secondContext.isActive());
            assertTrue(first.context().isActive());
        }
    }

    @Test
    void connectsFiveContextsThroughSeparateMarketRoundsAndTwoMemberCalculations() {
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            final CatalogEntryId entry = registerCatalog(demo);
            final MemberId a = registerMember(demo, 2, 50_000);
            final MemberId b = registerMember(demo, 0, 60_000);
            final CollectionCommand buying = collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            final IntegrationId buyId = demo.integrations().findByFlowId(buying.flowId()).orElseThrow();
            assertEquals(IntegrationStatus.APPROVED, demo.integrations().findById(buyId).orElseThrow().status());
            assertTrue(demo.profits().find(new ProfitQuery(entry)).isEmpty());

            final CollectionCommand selling = collectAndInterpret(demo, SELL, TradeType.SELLING, 150_000);
            MessageEnvelope<?> heldRelease;
            while (true) {
                demo.publishOutboxes();
                final MessageEnvelope<?> message = demo.bus().poll().orElseThrow();
                if (message.payload() instanceof OpportunityMessages.ReleaseRequest) {
                    heldRelease = message;
                    break;
                }
                demo.bus().dispatch(message);
            }
            assertEquals(selling.flowId(), heldRelease.flowId());
            assertTrue(demo.profits().find(new ProfitQuery(entry)).isEmpty());
            demo.bus().dispatch(heldRelease);
            demo.bus().enqueue(heldRelease);
            demo.drainMessages();

            final IntegrationId sellId = demo.integrations().findByFlowId(selling.flowId()).orElseThrow();
            assertNotEquals(buyId, sellId);
            assertEquals(sellId.value(), ((OpportunityMessages.ReleaseRequest) heldRelease.payload()).integrationId());
            assertEquals(IntegrationStatus.APPROVED, demo.integrations().findById(sellId).orElseThrow().status());
            assertEquals(ContributionStatus.COMPLETED, demo.contributions().findStatus(sellId).orElseThrow());

            final List<ProfitFindResult> publicResults = demo.profits().find(new ProfitQuery(entry));
            assertEquals(1, publicResults.size());
            final ProfitFindResult profit = publicResults.getFirst();
            assertEquals(money(50_000), profit.amount());
            assertEquals(money(55_000), demo.notifications().findNotification(a, profit.id().value()).orElseThrow().profit().orElseThrow());
            assertEquals(NotificationStatus.SATISFIED, demo.notifications().findNotification(a, profit.id().value()).orElseThrow().status());
            assertEquals(money(50_000), demo.notifications().findNotification(b, profit.id().value()).orElseThrow().profit().orElseThrow());
            assertEquals(NotificationStatus.CALCULATED, demo.notifications().findNotification(b, profit.id().value()).orElseThrow().status());
            final DeliveryOutboxMessage delivery = demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).getFirst();
            assertEquals(a, delivery.payload().memberId());
            assertEquals(1, demo.deliverPending());
            assertTrue(demo.deliveryOutbox().deliveryCompleted(delivery.messageId()));
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    @Test
    void staleApprovalThroughTheBusCancelsBeforeProfitCanBePublished() {
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            final CatalogEntryId entry = registerCatalog(demo);
            final CollectionCommand buying = collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            final CollectionCommand selling = collectAndInterpret(demo, SELL, TradeType.SELLING, 150_000);
            MessageEnvelope<?> heldApproval;
            while (true) {
                demo.publishOutboxes();
                final MessageEnvelope<?> message = demo.bus().poll().orElseThrow();
                if (message.payload() instanceof ProductMessages.ApprovalRequest) {
                    heldApproval = message;
                    break;
                }
                demo.bus().dispatch(message);
            }
            final CollectionReceipt latest = demo.collect(new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                    selling.market(), TradeType.SELLING, money(152_000), OBSERVED.plusSeconds(2), NOW.plusSeconds(300)));
            final ObservationFindResult previous = demo.product().findObservation(selling.observationId()).orElseThrow();
            assertEquals(latest.productId(), previous.productId());
            assertEquals(selling.observationId(), previous.observationId());
            assertEquals(selling.observedAt(), previous.observedAt());
            assertEquals(selling.price(), previous.price());
            final ProductMessages.ApprovalRequest pending = (ProductMessages.ApprovalRequest) heldApproval.payload();
            final MessageEnvelope<ProductMessages.ApprovalRequest> mismatchedApproval = new MessageEnvelope<>(
                    heldApproval.messageId(), heldApproval.flowId(), heldApproval.sagaId(),
                    new ProductMessages.ApprovalRequest(pending.integrationId(), pending.observationId(),
                            pending.revision() + 1, pending.cancellation()));
            demo.bus().dispatch(mismatchedApproval);
            demo.bus().enqueue(mismatchedApproval);
            demo.drainMessages();

            final IntegrationId sellId = demo.integrations().findByFlowId(selling.flowId()).orElseThrow();
            assertEquals(IntegrationStatus.CANCELLED, demo.integrations().findById(sellId).orElseThrow().status());
            assertEquals(List.of("요청한 관측이 현재 관측이 아닙니다.", "관측 해석 Revision이 일치하지 않습니다."),
                    demo.integrations().findById(sellId).orElseThrow().failures());
            assertEquals(ContributionStatus.CANCELLED, demo.contributions().findStatus(sellId).orElseThrow());
            assertEquals(IntegrationStatus.APPROVED, demo.integrations().findById(
                    demo.integrations().findByFlowId(buying.flowId()).orElseThrow()).orElseThrow().status());
            assertTrue(demo.profits().find(new ProfitQuery(entry)).isEmpty());
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    @Test
    void productCancellationReceiverRejectsAnApprovalThatIsNoLongerApproved() {
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            registerCatalog(demo);
            final CollectionCommand buying = collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            final IntegrationId integrationId = demo.integrations().findByFlowId(buying.flowId()).orElseThrow();
            final ProductMessages.ApprovalRequest cancellation = new ProductMessages.ApprovalRequest(
                    integrationId.value(), buying.observationId().value(), 1, true);

            for (final IntegrationApprovalStatus expected : List.of(IntegrationApprovalStatus.CANCELLED, IntegrationApprovalStatus.FAILED)) {
                final UUID sagaId = UUID.randomUUID();
                demo.bus().dispatch(new MessageEnvelope<>(UUID.randomUUID(), buying.flowId(), sagaId, cancellation));
                demo.publishOutboxes();
                final MessageEnvelope<?> response = demo.bus().poll().orElseThrow();
                assertEquals(sagaId, response.sagaId());
                final ProductMessages.ApprovalResponse approval =
                        assertInstanceOf(ProductMessages.ApprovalResponse.class, response.payload());
                assertEquals(expected.name(), approval.status());
                assertEquals(expected == IntegrationApprovalStatus.FAILED, !approval.failures().isEmpty());
            }
        }
    }

    @Test
    void oneDeliveryFailureKeepsItsOriginalObligationAndDoesNotDelayAnotherMember() {
        final HashSet<MemberId> blocked = new HashSet<MemberId>();
        final HashSet<UUID> attempted = new HashSet<UUID>();
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> {
            attempted.add(delivery.messageId());
            return blocked.stream().noneMatch(member -> member.value().equals(delivery.memberId()));
        }, receipt -> {})) {
            final CatalogEntryId entry = registerCatalog(demo);
            final MemberId a = registerMember(demo, 2, 40_000);
            final MemberId b = registerMember(demo, 0, 40_000);
            blocked.add(a);
            collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            collectAndInterpret(demo, SELL, TradeType.SELLING, 150_000);
            demo.drainMessages();

            final UUID profit = demo.profits().find(new ProfitQuery(entry)).getFirst().id().value();
            assertEquals(2, demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).size());
            final UUID aMessage = demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).stream()
                    .filter(message -> message.payload().memberId().equals(a)).findFirst().orElseThrow().messageId();
            assertEquals(1, demo.deliverPending());
            assertEquals(aMessage, demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).getFirst().messageId());
            assertEquals(NotificationStatus.SATISFIED, demo.notifications().findNotification(a, profit).orElseThrow().status());
            assertEquals(NotificationStatus.SATISFIED, demo.notifications().findNotification(b, profit).orElseThrow().status());
            blocked.clear();
            assertEquals(1, demo.deliverPending());
            assertEquals(2, attempted.size());
            assertTrue(demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        }
    }

    @Test
    void oneFailedCalculationResponsePreservesTheOtherMembersSuccess() {
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            final CatalogEntryId entry = registerCatalog(demo);
            final MemberId a = registerMember(demo, 2, 40_000);
            final MemberId b = registerMember(demo, 0, 40_000);
            collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            collectAndInterpret(demo, SELL, TradeType.SELLING, 150_000);
            MessageEnvelope<?> held;
            ProductMessages.ProfitCalculationRequest calculation;
            while (true) {
                demo.publishOutboxes();
                final MessageEnvelope<?> message = demo.bus().poll().orElseThrow();
                if (message.payload() instanceof ProductMessages.ProfitCalculationRequest request
                        && request.memberId().equals(a.value())) {
                    held = message;
                    calculation = request;
                    break;
                }
                demo.bus().dispatch(message);
            }
            final ProductMessages.ProfitCalculationRequest missingObservation = new ProductMessages.ProfitCalculationRequest(
                    calculation.profitId(), calculation.memberId(), calculation.buyingProductId(), UUID.randomUUID(),
                    calculation.sellingProductId(), calculation.sellingObservationId(), calculation.buyingPrice(),
                    calculation.sellingPrice(), calculation.gradeLevel());
            demo.bus().dispatch(new MessageEnvelope<>(held.messageId(), held.flowId(), held.sagaId(), missingObservation));
            demo.drainMessages();

            final UUID profit = demo.profits().find(new ProfitQuery(entry)).getFirst().id().value();
            assertEquals(profit, calculation.profitId());
            assertEquals(NotificationStatus.FAILED, demo.notifications().findNotification(a, profit).orElseThrow().status());
            assertEquals(List.of("견적 근거가 되는 관측을 찾을 수 없습니다."), demo.notifications().findNotification(a, profit).orElseThrow().failures());
            assertEquals(NotificationStatus.SATISFIED, demo.notifications().findNotification(b, profit).orElseThrow().status());
            assertEquals(b, demo.deliveryOutbox().findDeliveriesByOutboxStatus(OutboxStatus.STARTED).getFirst().payload().memberId());
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    @Test
    void resendsTheSameIntegrationCreationResponseWithoutStartingAnotherContribution() {
        final List<demo.integration.messaging.message.CreationResponseMessage> responses =
                new java.util.ArrayList<>();
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC),
                delivery -> true, receipt -> {}, responses::add)) {
            final CatalogEntryId entry = registerCatalog(demo);
            final CollectionCommand command = collectAndInterpret(demo, BUY, TradeType.BUYING, 100_000);
            demo.drainMessages();
            assertEquals(1, responses.size());
            final demo.integration.messaging.message.CreationResponseMessage first = responses.getFirst();
            final demo.common.messaging.ProductMessages.IntegrationCreation retransmission =
                    new demo.common.messaging.ProductMessages.IntegrationCreation(
                            demo.product().findObservation(command.observationId()).orElseThrow().productId().value(),
                            command.observationId().value(), first.revision(), entry.value(),
                            command.market().marketCode(), command.market().marketProductCode(), command.tradeType().name(),
                            command.price().amount(), command.observedAt(), NOW, command.validUntil());
            demo.bus().dispatch(new demo.common.messaging.MessageEnvelope<>(UUID.randomUUID(), command.flowId(), null, retransmission));
            demo.publishOutboxes();
            assertEquals(List.of(first, first), responses);
            assertTrue(demo.bus().poll().isEmpty());
            assertEquals(first.integrationId(), demo.integrations().findByFlowId(command.flowId()).orElseThrow().value());
        }
    }

    @Test
    void transferringBindingReinterpretsTheSameObservationInANewFlow() {
        try (final DemoRuntime demo = DemoConfiguration.start(Clock.fixed(NOW, ZoneOffset.UTC), delivery -> true, receipt -> {})) {
            final CatalogEntryResult source = demo.catalog().registerEntry(new RegisterCommand(List.of(BUY, SELL))).entry();
            final CatalogEntryId previous = source.id();
            final CatalogEntryId target = demo.catalog().registerEntry(new RegisterCommand(
                    List.of(new BindingText("BUY-A:002")))).entry().id();
            final CollectionCommand captured = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                    new ProductMarketId("BUY-A", "001"), TradeType.BUYING, money(100_000), OBSERVED, NOW.plusSeconds(300));
            final CollectionReceipt receipt = demo.collect(captured);
            demo.interpret(receipt, BUY, captured.flowId(), NOW);
            demo.drainMessages();

            final CatalogBindingTransferResult transfer = demo.catalog().transferBindings(new TransferBindingsCommand(previous, target));
            assertEquals(source.bindings().stream().map(binding -> binding.id()).toList(), transfer.moved());
            assertTrue(demo.catalog().findEntry(previous).orElseThrow().bindings().isEmpty());
            assertEquals(target, demo.catalog().findBindingOwner(BUY).orElseThrow().id());
            assertTrue(demo.catalog().findEntry(target).orElseThrow().bindings().containsAll(source.bindings()));
            demo.publishOutboxes();
            final demo.common.messaging.MessageEnvelope<?> reinterpretation = demo.bus().poll().orElseThrow();
            assertInstanceOf(demo.common.messaging.ProductMessages.CatalogInterpretation.class, reinterpretation.payload());
            final UUID newFlow = reinterpretation.flowId();
            demo.bus().dispatch(reinterpretation);
            demo.drainMessages();
            final ObservationFindResult current = demo.product().findObservation(captured.observationId()).orElseThrow();
            assertEquals(target, current.catalogEntryId().orElseThrow());
            assertEquals(2L, current.revision());
            assertEquals(receipt.productId(), current.productId());
            assertEquals(money(100_000), current.price());
            assertNotEquals(demo.integrations().findByFlowId(captured.flowId()).orElseThrow(),
                    demo.integrations().findByFlowId(newFlow).orElseThrow());

            final UUID retryFlow = UUID.randomUUID();
            demo.interpret(receipt, BUY, retryFlow, NOW.plusSeconds(2));
            demo.drainMessages();
            assertTrue(demo.integrations().findByFlowId(retryFlow).isEmpty());
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    private static CatalogEntryId registerCatalog(final DemoRuntime demo) {
        return demo.catalog().registerEntry(new RegisterCommand(List.of(BUY, SELL))).entry().id();
    }

    private static MemberId registerMember(final DemoRuntime demo, final int grade, final int minimum) {
        final MemberId member = demo.members().register(new RegisterMemberCommand(true, grade, money(minimum))).memberId();
        demo.routeMember(member, true);
        return member;
    }

    private static CollectionCommand collectAndInterpret(final DemoRuntime demo, final BindingText binding,
                                                         final TradeType type, final int price) {
        final ProductMarketId market = new ProductMarketId(type == TradeType.BUYING ? "BUY-A" : "SELL-B", "001");
        final CollectionCommand command = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), market,
                type, money(price), OBSERVED, NOW.plusSeconds(300));
        demo.interpret(demo.collect(command), binding, command.flowId(), NOW);
        return command;
    }

    private static Money money(final int amount) {
        return new Money(BigDecimal.valueOf(amount));
    }
}
