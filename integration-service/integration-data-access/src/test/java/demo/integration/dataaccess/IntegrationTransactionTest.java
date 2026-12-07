package demo.integration.dataaccess;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Contribution;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.dataaccess.mapper.IntegrationContributionOutboxDataAccessMapper;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.dataaccess.mapper.ObservationOutboxDataAccessMapper;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import demo.transaction.memory.MemoryTransactionManager;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class IntegrationTransactionTest {
    @Test
    void restoresTheRoundBothSagaStatesAndOutboxWhenACommitFails() {
        final IntegrationMemoryTransaction transaction = new IntegrationMemoryTransaction();
        final IntegrationRepositoryImpl integrations = new IntegrationRepositoryImpl(transaction, new IntegrationDataAccessMapper());
        final IntegrationContributionOutboxRepositoryImpl integrationContributions = new IntegrationContributionOutboxRepositoryImpl(transaction, new IntegrationContributionOutboxDataAccessMapper());
        final ObservationOutboxRepositoryImpl integrationObservations = new ObservationOutboxRepositoryImpl(transaction, new ObservationOutboxDataAccessMapper());
        final UUID flowId = UUID.randomUUID();
        final UUID sagaId = UUID.randomUUID();
        final ProductId productId = new ProductId(UUID.randomUUID());
        final IntegrationLine line = IntegrationLine.builder().productId(productId)
                .entryId(new CatalogEntryId(UUID.randomUUID())).sellingPrice(Optional.empty())
                .buyingPrice(Optional.of(new Money(BigDecimal.TEN))).build();
        final Integration integration = Integration.builder().productId(productId)
                .observationId(new ObservationId(UUID.randomUUID())).revision(1L)
                .market(new ProductMarketId("BUY-A", "001")).tradeType(TradeType.BUYING).line(line)
                .observedAt(Instant.EPOCH).validUntil(Instant.EPOCH.plusSeconds(60)).failures(List.of()).build();
        integration.initialize(Instant.EPOCH);
        assertEquals(IntegrationStatus.PENDING, integration.status());
        assertNotNull(line.id());
        final UUID contributionId = UUID.randomUUID();
        final ContributionSaga contributed = new ContributionSaga(sagaId, flowId, integration.id(),
                Optional.of(contributionId), SagaStatus.SUCCEEDED, IntegrationStatus.CONTRIBUTED);
        final ApprovalSaga processing = new ApprovalSaga(sagaId, flowId, integration.id(), contributionId,
                SagaStatus.PROCESSING, IntegrationStatus.CONTRIBUTED);
        final ObservationOutboxMessage<?> approval = new ObservationOutboxMessage<>(UUID.randomUUID(), flowId, Type.INTEGRATION_SAGA_NAME, Optional.of(processing),
                new Approval(integration.id(), integration.observationId(), integration.revision()));
        final ObservationOutboxMessage<?> response = new ObservationOutboxMessage<>(UUID.randomUUID(), flowId,
                Type.OBSERVATION_FLOW_NAME, Optional.empty(), new IntegrationCreatedPayload(integration.id(),
                integration.observationId(), integration.revision(), IntegrationStatus.PENDING, integration.createdAt()));
        final IntegrationContributionOutboxMessage contribution = new IntegrationContributionOutboxMessage(
                UUID.randomUUID(), contributed, IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME,
                new Contribution(integration.id(), productId, integration.observationId(), 1L,
                        integration.market(), line.entryId(), Optional.empty(), line.buyingPrice(),
                        Instant.EPOCH, Instant.EPOCH, Instant.EPOCH.plusSeconds(60)));
        integration.contribute();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        boundary.executeWithoutResult(status -> {
            integrations.saveCreated(integration, flowId);
            integrationContributions.saveContributionRequest(contribution);
            integrationObservations.saveObservationMessage(approval);
            integrationObservations.saveObservationMessage(response);
        });

        assertThrows(IllegalStateException.class, () -> boundary.executeWithoutResult(status -> {
            final Integration loaded = integrations.findById(integration.id()).orElseThrow();
            loaded.approve();
            integrations.save(loaded);
            integrationContributions.saveContributionSaga(new ContributionSaga(sagaId, flowId, integration.id(),
                    Optional.of(contributionId), SagaStatus.COMPENSATING, IntegrationStatus.CANCELLING));
            integrationObservations.saveApprovalSaga(new ApprovalSaga(sagaId, flowId, integration.id(), contributionId,
                    SagaStatus.SUCCEEDED, IntegrationStatus.APPROVED));
            integrationObservations.updateObservationMessageStatus(approval.messageId(), OutboxStatus.COMPLETED);
            integrationObservations.saveObservationMessage(new ObservationOutboxMessage<>(UUID.randomUUID(), flowId, Type.PROFIT_RELEASE_FLOW_NAME, Optional.of(processing), new Release(integration.id())));
            integrationObservations.updateObservationMessageStatus(response.messageId(), OutboxStatus.COMPLETED);
            throw new IllegalStateException("확정 전 실패");
        }));

        final Integration restored = integrations.findById(integration.integrationId()).orElseThrow();
        assertEquals(integration.integrationId(), restored.id());
        assertEquals(line.lineId(), restored.line().id());
        assertEquals(IntegrationStatus.CONTRIBUTED, restored.status());
        assertEquals(Optional.of(contributed), integrationContributions.findContributionSaga(sagaId));
        assertEquals(Optional.of(processing), integrationObservations.findApprovalSaga(sagaId));
        assertEquals(List.of(approval), integrationObservations.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED));
        assertEquals(List.of(contribution), integrationContributions.findContributionRequestsByStatus(OutboxStatus.STARTED));
        assertEquals(List.of(), integrationObservations.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED));
        assertEquals(List.of(response), integrationObservations.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED));
    }
}
