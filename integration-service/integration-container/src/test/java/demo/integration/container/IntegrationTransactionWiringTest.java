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
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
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
import java.util.function.Consumer;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

final class IntegrationTransactionWiringTest {
    private enum ResponsePath { APPROVAL, COMPENSATION }

    @ParameterizedTest
    @EnumSource(ResponsePath.class)
    void rollsBackRoundAndBothOutboxesWhenWritingTheNextRequestFails(final ResponsePath path) {
        try (ValidatorFactory validation = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            final Instant now = Instant.EPOCH;
            context.registerBean(Clock.class, () -> Clock.fixed(now, ZoneOffset.UTC));
            context.registerBean(Validator.class, validation::getValidator);
            context.registerBean(MessageBus.class, MemoryMessageBus::new);
            final Consumer<CreationResponseMessage> responses = ignored -> {};
            context.getBeanFactory().registerSingleton("integrationResponseSink", responses);
            context.getBeanFactory().addBeanPostProcessor(new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(final Object bean, final String beanName) {
                    return bean instanceof ObservationOutboxRepositoryImpl
                            || bean instanceof IntegrationContributionOutboxRepositoryImpl ? spy(bean) : bean;
                }
            });
            context.register(IntegrationConfiguration.class);
            context.refresh();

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
            final Runnable respond = switch (path) {
                case APPROVAL -> () -> listener.onIntegrationApproved(new ApprovalResponse(sagaId, integrationId,
                        IntegrationApprovalStatus.APPROVED, List.of()));
                case COMPENSATION -> () -> listener.onIntegrationFailed(new ApprovalResponse(sagaId, integrationId,
                        IntegrationApprovalStatus.FAILED, List.of("해석 변경")));
            };
            final ApprovalSaga originalApprovalSaga = observations.findApprovalSaga(sagaId).orElseThrow();
            final ContributionSaga originalContributionSaga = contributions.findContributionSaga(sagaId).orElseThrow();
            final List<ObservationOutboxMessage<?>> pendingObservations =
                    observations.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED);
            final List<IntegrationContributionOutboxMessage> pendingContributions =
                    contributions.findContributionRequestsByStatus(OutboxStatus.STARTED);
            assertEquals(1, pendingObservations.size());
            assertEquals(1, pendingContributions.size());

            final IllegalStateException failure = new IllegalStateException("다음 요청을 기록한 뒤 실패");
            switch (path) {
                case APPROVAL -> doAnswer(invocation -> {
                    invocation.callRealMethod();
                    throw failure;
                }).doCallRealMethod().when(observations)
                        .saveObservationMessage(argThat(message -> message.type() == Type.PROFIT_RELEASE_FLOW_NAME));
                case COMPENSATION -> doAnswer(invocation -> {
                    invocation.callRealMethod();
                    throw failure;
                }).doCallRealMethod().when(contributions)
                        .saveContributionRequest(argThat(message -> message.payload() instanceof Cancellation));
            }

            assertSame(failure, assertThrows(IllegalStateException.class, respond::run));
            assertEquals(IntegrationStatus.CONTRIBUTED, rounds.findById(integrationId).orElseThrow().status());
            assertEquals(originalApprovalSaga, observations.findApprovalSaga(sagaId).orElseThrow());
            assertEquals(originalContributionSaga, contributions.findContributionSaga(sagaId).orElseThrow());
            assertEquals(pendingObservations, observations.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED));
            assertEquals(pendingContributions, contributions.findContributionRequestsByStatus(OutboxStatus.STARTED));
            assertTrue(observations.findByTypeAndFlowId(Type.PROFIT_RELEASE_FLOW_NAME, flowId).isEmpty());

            respond.run();
            respond.run();
            final List<IntegrationContributionOutboxMessage> cancellations = contributions
                    .findContributionRequestsByStatus(OutboxStatus.STARTED).stream()
                    .filter(message -> message.payload() instanceof Cancellation).toList();
            final List<ObservationOutboxMessage<?>> releases =
                    observations.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED);
            if (path == ResponsePath.APPROVAL) {
                assertEquals(IntegrationStatus.APPROVED, rounds.findById(integrationId).orElseThrow().status());
                assertEquals(1, releases.size());
                assertEquals(sagaId, releases.getFirst().saga().orElseThrow().sagaId());
                assertTrue(cancellations.isEmpty());
            } else {
                assertEquals(IntegrationStatus.CANCELLING, rounds.findById(integrationId).orElseThrow().status());
                assertEquals(SagaStatus.COMPENSATING, observations.findApprovalSaga(sagaId).orElseThrow().status());
                assertEquals(SagaStatus.COMPENSATING, contributions.findContributionSaga(sagaId).orElseThrow().status());
                assertEquals(1, cancellations.size());
                assertEquals(sagaId, cancellations.getFirst().saga().sagaId());
                assertTrue(releases.isEmpty());
            }
        }
    }
}
