package demo.integration.dataaccess;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.application.saga.SagaStatus;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationOutboxDispatchRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.outbox.OutboxStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class IntegrationTransactionTest {
    @Test
    void restoresTheRoundBothSagaStatesAndOutboxWhenACommitFails() {
        final IntegrationMemoryTransaction transaction = new IntegrationMemoryTransaction();
        final IntegrationRepositoryImpl integrations = new IntegrationRepositoryImpl(transaction);
        final IntegrationContributionOutboxRepositoryImpl integrationContributions = new IntegrationContributionOutboxRepositoryImpl(transaction);
        final ObservationOutboxRepositoryImpl integrationObservations = new ObservationOutboxRepositoryImpl(transaction);
        final IntegrationOutboxDispatchRepositoryImpl integrationDispatch = new IntegrationOutboxDispatchRepositoryImpl(transaction);
        final UUID flowId = UUID.randomUUID();
        final UUID sagaId = UUID.randomUUID();
        final ProductId productId = new ProductId(UUID.randomUUID());
        final IntegrationLine.Draft line = new IntegrationLine.Draft(productId, new CatalogEntryId(UUID.randomUUID()),
                Optional.empty(), Optional.of(new Money(BigDecimal.TEN)));
        final Integration integration = new Integration.Draft(productId, new ObservationId(UUID.randomUUID()), 1L,
                new ProductMarketId("BUY-A", "001"), TradeType.BUYING, line, Instant.EPOCH, Instant.EPOCH.plusSeconds(60))
                .initialize(Instant.EPOCH);
        final UUID contributionId = UUID.randomUUID();
        final ContributionSaga contributed = new ContributionSaga(sagaId, flowId, integration.id(),
                Optional.of(contributionId), SagaStatus.COMPLETED);
        final ApprovalSaga processing = new ApprovalSaga(sagaId, flowId, integration.id(), contributionId,
                SagaStatus.PROCESSING);
        final IntegrationRequestOutboxMessage<?> approval = new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), sagaId, flowId,
                new Approval(integration.id(), integration.observationId(), integration.revision()));
        final CreationResponse response = new CreationResponse(UUID.randomUUID(), flowId, new IntegrationCreatedPayload(integration.id(),
                integration.observationId(), integration.revision(), IntegrationStatus.PENDING, integration.createdAt()));
        integration.contribute();
        transaction.execute(() -> {
            integrations.saveCreated(integration, flowId);
            integrationContributions.saveContributionSaga(contributed);
            integrationObservations.saveApprovalSaga(processing);
            integrationObservations.saveObservationRequest(approval);
            integrationObservations.saveCreationResponse(response);
        });

        assertThrows(IllegalStateException.class, () -> transaction.execute(() -> {
            final Integration loaded = integrations.findById(integration.id()).orElseThrow();
            loaded.approve();
            integrations.save(loaded);
            integrationContributions.saveContributionSaga(new ContributionSaga(sagaId, flowId, integration.id(),
                    Optional.of(contributionId), SagaStatus.COMPENSATING));
            integrationObservations.saveApprovalSaga(new ApprovalSaga(sagaId, flowId, integration.id(), contributionId,
                    SagaStatus.COMPLETED));
            integrationObservations.updateRequestStatus(approval.messageId(), OutboxStatus.COMPLETED);
            integrationObservations.saveObservationRequest(new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), sagaId, flowId, new Release(integration.id())));
            integrationObservations.updateCreationResponseStatus(response.messageId(), OutboxStatus.COMPLETED);
            throw new IllegalStateException("확정 전 실패");
        }));

        assertEquals(IntegrationStatus.CONTRIBUTED, integrations.findById(integration.id()).orElseThrow().status());
        assertEquals(Optional.of(contributed), integrationContributions.findContributionSaga(sagaId));
        assertEquals(Optional.of(processing), integrationObservations.findApprovalSaga(sagaId));
        assertEquals(List.of(approval), integrationDispatch.findByOutboxStatus(OutboxStatus.STARTED));
        assertEquals(List.of(response), integrationObservations.findCreationResponsesByOutboxStatus(OutboxStatus.STARTED));
    }
}
