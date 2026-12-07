package demo.product.container;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.Type;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxScheduler;
import demo.product.application.outbox.scheduler.member.MemberOutboxScheduler;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.MemberOutboxRepositoryImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

final class ProductMessagingWiringTest {
    private final MemoryMessageBus bus = spy(new MemoryMessageBus());
    private final ValidatorFactory validation = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

    @BeforeEach
    void start() {
        context.registerBean(Clock.class, () -> Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        context.registerBean(Validator.class, validation::getValidator);
        context.registerBean(MessageBus.class, () -> bus);
        context.register(ProductConfiguration.class);
        context.refresh();
    }

    @AfterEach
    void close() {
        context.close();
        validation.close();
    }

    @Test
    void publishesCancellationAndRejectsACancellationAfterApprovalHasBeenCancelled() {
        final ProductApplicationService product = context.getBean(ProductApplicationService.class);
        final CollectionReceipt captured = product.collect(new CollectionCommand(UUID.randomUUID(),
                new ObservationId(UUID.randomUUID()), new ProductMarketId("BUY-A", "001"), TradeType.BUYING,
                new Money(BigDecimal.TEN), Instant.EPOCH, Instant.EPOCH.plusSeconds(60)));
        final IntegrationOutboxScheduler scheduler = context.getBean(IntegrationOutboxScheduler.class);
        final UUID flow = UUID.randomUUID();
        final UUID integration = UUID.randomUUID();
        final UUID observation = captured.observationId().value();
        bus.dispatch(new MessageEnvelope<>(UUID.randomUUID(), flow, UUID.randomUUID(),
                new ProductMessages.ApprovalRequest(integration, observation, 0, false)));
        scheduler.processOutboxMessage();
        assertEquals(IntegrationApprovalStatus.APPROVED.name(),
                assertInstanceOf(ProductMessages.ApprovalResponse.class, bus.poll().orElseThrow().payload()).status());

        final ProductMessages.ApprovalRequest cancellation = new ProductMessages.ApprovalRequest(integration, observation, 0, true);
        for (final IntegrationApprovalStatus expected : List.of(IntegrationApprovalStatus.CANCELLED, IntegrationApprovalStatus.FAILED)) {
            final UUID saga = UUID.randomUUID();
            bus.dispatch(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, cancellation));
            scheduler.processOutboxMessage();
            final MessageEnvelope<?> envelope = bus.poll().orElseThrow();
            final ProductMessages.ApprovalResponse response =
                    assertInstanceOf(ProductMessages.ApprovalResponse.class, envelope.payload());
            assertEquals(saga, envelope.sagaId());
            assertEquals(flow, envelope.flowId());
            assertEquals(integration, response.integrationId());
            assertEquals(expected.name(), response.status());
            assertTrue(response.cancellation());
            assertEquals(expected == IntegrationApprovalStatus.FAILED, !response.failures().isEmpty());
        }
        assertTrue(bus.failed().isEmpty());
    }

    @Test
    void completesOnlyAfterTransportAndReplaysTheOriginalApprovalAndQuoteEnvelopes() {
        final IntegrationOutboxRepositoryImpl approvals = context.getBean(IntegrationOutboxRepositoryImpl.class);
        final MemberOutboxRepositoryImpl quotes = context.getBean(MemberOutboxRepositoryImpl.class);
        final IntegrationOutboxScheduler approvalPublisher = context.getBean(IntegrationOutboxScheduler.class);
        final MemberOutboxScheduler quotePublisher = context.getBean(MemberOutboxScheduler.class);
        final MessageEnvelope<ProductMessages.ApprovalRequest> approval = new MessageEnvelope<>(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new ProductMessages.ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(), 1, false));
        final MessageEnvelope<ProductMessages.ProfitCalculationRequest> quote = new MessageEnvelope<>(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new ProductMessages.ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BigDecimal.TEN, BigDecimal.TEN, 0));
        bus.dispatch(approval);
        bus.dispatch(quote);
        final List<IntegrationOutboxMessage<?>> approvalRows = approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED);
        final List<MemberOutboxMessage> quoteRows = quotes.findByStatus(OutboxStatus.STARTED);
        assertEquals(1, approvalRows.size());
        assertEquals(1, quoteRows.size());
        doAnswer(invocation -> {
            final MessageEnvelope<?> envelope = invocation.getArgument(0);
            if (envelope.payload() instanceof ProductMessages.ApprovalResponse) {
                assertEquals(approvalRows, approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED));
                assertTrue(approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.COMPLETED).isEmpty());
            } else {
                assertInstanceOf(ProductMessages.ProfitCalculationResponse.class, envelope.payload());
                assertEquals(quoteRows, quotes.findByStatus(OutboxStatus.STARTED));
                assertTrue(quotes.findByStatus(OutboxStatus.COMPLETED).isEmpty());
            }
            return invocation.callRealMethod();
        }).when(bus).enqueue(any());

        approvalPublisher.processOutboxMessage();
        quotePublisher.processOutboxMessage();
        final MessageEnvelope<?> firstApproval = bus.poll().orElseThrow();
        final MessageEnvelope<?> firstQuote = bus.poll().orElseThrow();
        assertEquals(approvalRows.getFirst().messageId(), firstApproval.messageId());
        assertEquals(quoteRows.getFirst().messageId(), firstQuote.messageId());
        assertEquals(approvalRows, approvals.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.COMPLETED));
        assertEquals(quoteRows, quotes.findByStatus(OutboxStatus.COMPLETED));

        bus.dispatch(approval);
        bus.dispatch(quote);
        approvalPublisher.processOutboxMessage();
        quotePublisher.processOutboxMessage();
        assertEquals(firstApproval, bus.poll().orElseThrow());
        assertEquals(firstQuote, bus.poll().orElseThrow());
        assertTrue(bus.poll().isEmpty());
        assertTrue(bus.failed().isEmpty());
    }
}
