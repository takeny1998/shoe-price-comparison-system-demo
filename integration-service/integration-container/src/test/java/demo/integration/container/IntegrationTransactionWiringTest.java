package demo.integration.container;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class IntegrationTransactionWiringTest {
    @Test
    void approvalAndCompensationCommitFailuresRestoreTheRoundAndBothOutboxes() {
        final AtomicBoolean fail = new AtomicBoolean();
        final IntegrationMemoryTransaction storage = new IntegrationMemoryTransaction(() -> {
            if (fail.get()) {
                throw new IllegalStateException("확정 전 실패");
            }
        });
        try (ValidatorFactory validation = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            final Instant now = Instant.EPOCH;
            context.registerBean(Clock.class, () -> Clock.fixed(now, ZoneOffset.UTC));
            context.registerBean(Validator.class, validation::getValidator);
            context.registerBean(MessageBus.class, MemoryMessageBus::new);
            final Consumer<CreationResponseMessage> responses = ignored -> {};
            context.getBeanFactory().registerSingleton("integrationResponseSink", responses);
            context.addBeanFactoryPostProcessor(factory -> factory.registerSingleton("integrationTransaction", storage));
            context.register(IntegrationConfiguration.class);
            context.refresh();

            assertSame(storage, context.getBean(IntegrationMemoryTransaction.class));
            final IntegrationMessageListener listener = context.getBean(IntegrationMessageListener.class);
            final IntegrationRepositoryImpl rounds = context.getBean(IntegrationRepositoryImpl.class);
            final IntegrationContributionOutboxRepositoryImpl contributions =
                    context.getBean(IntegrationContributionOutboxRepositoryImpl.class);
            final ObservationOutboxRepositoryImpl observations = context.getBean(ObservationOutboxRepositoryImpl.class);
            final UUID flowId = UUID.randomUUID();
            listener.createIntegration(new CreationRequest(flowId, new ProductId(UUID.randomUUID()),
                    new ObservationId(UUID.randomUUID()), 1, new ProductMarketId("BUY-A", "001"),
                    TradeType.BUYING, new CatalogEntryId(UUID.randomUUID()), new Money(BigDecimal.TEN),
                    now, now.plusSeconds(60)));
            final IntegrationId integrationId = rounds.findByFlowId(flowId).orElseThrow();
            final UUID sagaId = contributions.findContributionRequestsByStatus(OutboxStatus.STARTED).getFirst().saga().sagaId();
            listener.onContributionCompleted(new ContributionResponse(sagaId, integrationId, UUID.randomUUID(),
                    ContributionStatus.COMPLETED, List.of()));
            final ApprovalResponse approval = new ApprovalResponse(sagaId, integrationId,
                    IntegrationApprovalStatus.APPROVED, List.of());
            final ApprovalResponse rejection = new ApprovalResponse(sagaId, integrationId,
                    IntegrationApprovalStatus.FAILED, List.of("해석 변경"));

            fail.set(true);
            assertThrows(IllegalStateException.class, () -> listener.onIntegrationApproved(approval));
            assertThrows(IllegalStateException.class, () -> listener.onIntegrationFailed(rejection));
            assertEquals(IntegrationStatus.CONTRIBUTED, rounds.findById(integrationId).orElseThrow().status());
            assertEquals(SagaStatus.PROCESSING, observations.findApprovalSaga(sagaId).orElseThrow().status());
            assertEquals(IntegrationStatus.CONTRIBUTED, contributions.findContributionSaga(sagaId).orElseThrow().integrationStatus());
            assertEquals(1, contributions.findContributionRequestsByStatus(OutboxStatus.STARTED).size());
            assertTrue(observations.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED).isEmpty());

            fail.set(false);
            listener.onIntegrationApproved(approval);
            assertEquals(IntegrationStatus.APPROVED, rounds.findById(integrationId).orElseThrow().status());
            assertEquals(1, observations.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED).size());
        }
    }
}
