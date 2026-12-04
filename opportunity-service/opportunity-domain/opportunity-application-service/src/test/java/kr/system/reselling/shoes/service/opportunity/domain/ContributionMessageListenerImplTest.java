package kr.system.reselling.shoes.service.opportunity.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.entity.OpportunityHistory;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionCancelledEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionCompletedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionFailedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.mapper.ContributionDataMapper;
import kr.system.reselling.shoes.service.opportunity.domain.mapper.ProfitDataMapper;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.notification.NotificationOutboxHelper;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.CancellationRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ReleaseRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher.ContributionResponseMessagePublisher;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ContributionRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.OpportunityRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitEvaluationLockRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitRepository;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ProfitId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

class ContributionMessageListenerImplTest {

    private static final Instant CREATED_AT = Instant.parse("2026-09-01T10:01:10Z");

    @Test
    void rejectsContributionLineWithoutBuyingOrSellingPrice() {
        final var line = new ContributionRequest.Line(UUID.randomUUID(), UUID.randomUUID(), null, null);
        try (var validator = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            assertThat(validator.getValidator().validate(line))
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .contains("anyPrice");
        }
    }

    @Test
    void duplicateContributionRequestReplaysCompletedResponseWithoutCreatingAnotherContribution() {
        final Fixture fixture = new Fixture();
        final IntegrationOutboxMessage completed = mock(IntegrationOutboxMessage.class);
        when(fixture.responseOutboxHelper.getCompletedBySagaIdAndContributionStatuses(
                fixture.sagaId, ContributionStatus.COMPLETED, ContributionStatus.FAILED))
                .thenReturn(Optional.of(completed));

        fixture.service.createContribution(fixture.request);

        verify(fixture.responseMessagePublisher).publish(eq(completed), any());
        verifyNoInteractions(
                fixture.contributionRepository,
                fixture.opportunityRepository,
                fixture.profitEvaluationLockRepository,
                fixture.domainService,
                fixture.contributionDataMapper);
    }

    @Test
    void createsContributionAndRequestsProjectionAndResponsePersistence() {
        final Fixture fixture = new Fixture();
        final ContributionCompletedEvent event = ContributionCompletedEvent.builder()
                .contribution(fixture.contribution)
                .createdAt(CREATED_AT)
                .build();
        fixture.stubCreate(List.of(), event, ContributionStatus.COMPLETED);

        fixture.service.createContribution(fixture.request);

        verify(fixture.responseOutboxHelper)
                .getCompletedBySagaIdAndContributionStatuses(fixture.sagaId,
                        ContributionStatus.COMPLETED, ContributionStatus.FAILED);
        verify(fixture.contributionDataMapper).toContribution(fixture.request);
        final InOrder order = inOrder(fixture.opportunityRepository, fixture.profitEvaluationLockRepository);
        order.verify(fixture.opportunityRepository)
                .findAllActiveVariantsByMarket(fixture.marketId);
        order.verify(fixture.profitEvaluationLockRepository)
                .acquire(fixture.articleVariant);
        order.verify(fixture.opportunityRepository).findAllByMarket(fixture.marketId);
        verify(fixture.domainService).resolveAffectedVariants(
                fixture.contribution, fixture.marketOpportunities);
        verify(fixture.domainService).createContribution(
                eq(fixture.contribution), eq(fixture.marketOpportunities), anyList());
        verify(fixture.contributionRepository).save(fixture.contribution);
        verify(fixture.opportunityRepository).saveAll(fixture.marketOpportunities);
        verify(fixture.contributionDataMapper).toIntegrationEventPayload(event);
        verify(fixture.responseOutboxHelper).saveResponseOutboxMessage(
                fixture.payload, ContributionStatus.COMPLETED, OutboxStatus.STARTED, fixture.sagaId);
        verifyNoInteractions(fixture.notificationOutboxHelper);
    }

    @Test
    void preparesOneShellForDuplicateVariantLinesAndPersistsOnlyOwnMarket() {
        final Fixture fixture = new Fixture();
        final ArticleVariant newVariant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        when(fixture.contribution.getLines()).thenReturn(List.of(
                ContributionLine.builder().articleVariant(newVariant).build(),
                ContributionLine.builder().articleVariant(newVariant).build(),
                ContributionLine.builder().articleVariant(fixture.articleVariant).build()));
        final ContributionCompletedEvent event = ContributionCompletedEvent.builder()
                .contribution(fixture.contribution)
                .createdAt(CREATED_AT)
                .build();
        fixture.stubCreate(List.of(), event, ContributionStatus.COMPLETED);

        fixture.service.createContribution(fixture.request);

        final ArgumentCaptor<List<Opportunity>> opportunitiesCaptor = ArgumentCaptor.captor();
        verify(fixture.domainService).createContribution(
                eq(fixture.contribution), opportunitiesCaptor.capture(), anyList());
        final List<Opportunity> opportunities = opportunitiesCaptor.getValue();
        assertThat(opportunities)
                .hasSize(2)
                .contains(fixture.marketOpportunity)
                .allSatisfy(opportunity ->
                        assertThat(opportunity.getMarketId()).isEqualTo(fixture.marketId));
        assertThat(opportunities).filteredOn(opportunity -> newVariant.equals(opportunity.getArticleVariant()))
                .singleElement().satisfies(shell -> {
                    assertThat(shell.getId()).isNotNull();
                    assertThat(shell.getObservationId()).isNull();
                    assertThat(shell.isActive()).isFalse();
                });
        assertThat(opportunities).filteredOn(opportunity -> fixture.articleVariant.equals(opportunity.getArticleVariant()))
                .containsExactly(fixture.marketOpportunity);
        verify(fixture.opportunityRepository).saveAll(opportunities);
    }

    @Test
    void failedCreatePersistsFailureWithoutWritingOpportunities() {
        final Fixture fixture = new Fixture();
        final ContributionFailedEvent event = ContributionFailedEvent.builder()
                .contribution(fixture.contribution)
                .failedAt(CREATED_AT)
                .createdAt(CREATED_AT)
                .failureMessages(List.of("stale"))
                .build();
        fixture.stubCreate(List.of(), event, ContributionStatus.FAILED);

        fixture.service.createContribution(fixture.request);

        verify(fixture.contributionRepository).save(fixture.contribution);
        verify(fixture.opportunityRepository, never()).saveAll(anyList());
        verify(fixture.responseOutboxHelper).saveResponseOutboxMessage(
                fixture.payload, ContributionStatus.FAILED, OutboxStatus.STARTED, fixture.sagaId);
    }

    @Test
    void creationDoesNotLoadAnExistingContribution() {
        final Fixture fixture = new Fixture();
        final OpportunityHistory nextHistory = history(UUID.randomUUID());
        final ContributionCompletedEvent event = ContributionCompletedEvent.builder()
                .contribution(fixture.contribution)
                .createdAt(CREATED_AT)
                .build();
        fixture.stubCreate(List.of(nextHistory), event, ContributionStatus.COMPLETED);

        fixture.service.createContribution(fixture.request);

        verify(fixture.domainService).createContribution(
                eq(fixture.contribution), anyList(), anyList());
        verify(fixture.contributionRepository, never()).findByIntegrationId(any());
        verify(fixture.contributionRepository).save(fixture.contribution);
        verify(fixture.opportunityRepository).saveAll(fixture.marketOpportunities);
    }

    @Test
    void cancellationLocksHistoryVariantsBeforeReloadingContributionAndOpportunityRows() {
        final Fixture fixture = new Fixture();
        final OpportunityId changedId = new OpportunityId(UUID.randomUUID());
        final OpportunityHistory changedHistory = history(changedId);
        when(fixture.contribution.getHistories()).thenReturn(List.of(changedHistory));
        when(fixture.opportunityRepository.findAllByIds(List.of(changedId)))
                .thenReturn(fixture.opportunities);
        final CancellationRequest request = CancellationRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .observationId(fixture.currentObservationId.getValue())
                .createdAt(CREATED_AT)
                .build();
        final ContributionCancelledEvent event = ContributionCancelledEvent.builder()
                .contribution(fixture.contribution)
                .createdAt(CREATED_AT)
                .build();
        when(fixture.contributionRepository.findCompensationVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(fixture.affectedVariants);
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId)))
                .thenReturn(Optional.of(fixture.contribution));
        when(fixture.domainService.cancelContribution(
                fixture.contribution, fixture.opportunities)).thenReturn(event);
        when(fixture.contributionDataMapper.toIntegrationEventPayload(event)).thenReturn(fixture.payload);

        fixture.service.cancelContribution(request);

        verify(fixture.responseOutboxHelper)
                .getCompletedBySagaIdAndContributionStatuses(fixture.sagaId, ContributionStatus.CANCELLED);
        final InOrder order = inOrder(
                fixture.contributionRepository,
                fixture.profitEvaluationLockRepository,
                fixture.opportunityRepository,
                fixture.domainService);
        order.verify(fixture.contributionRepository)
                .findCompensationVariants(new IntegrationId(fixture.integrationId));
        order.verify(fixture.profitEvaluationLockRepository).acquire(fixture.articleVariant);
        order.verify(fixture.contributionRepository)
                .findByIntegrationIdForUpdate(new IntegrationId(fixture.integrationId));
        order.verify(fixture.opportunityRepository).findAllByIds(List.of(changedId));
        order.verify(fixture.domainService).cancelContribution(
                fixture.contribution, fixture.opportunities);
        verify(fixture.opportunityRepository).saveAll(fixture.opportunities);
        verify(fixture.contributionRepository).save(fixture.contribution);
        verify(fixture.responseOutboxHelper).saveResponseOutboxMessage(
                fixture.payload, ContributionStatus.CANCELLED, OutboxStatus.STARTED, fixture.sagaId);
        verifyNoInteractions(fixture.notificationOutboxHelper);
    }

    @Test
    void cancellationWithoutHistoriesDoesNotSaveOpportunities() {
        final Fixture fixture = new Fixture();
        when(fixture.contribution.getHistories()).thenReturn(List.of());
        when(fixture.contributionRepository.findCompensationVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(List.of());
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId)))
                .thenReturn(Optional.of(fixture.contribution));
        final ContributionCancelledEvent event = ContributionCancelledEvent.builder()
                .contribution(fixture.contribution)
                .createdAt(CREATED_AT)
                .build();
        when(fixture.domainService.cancelContribution(fixture.contribution, List.of())).thenReturn(event);
        when(fixture.contributionDataMapper.toIntegrationEventPayload(event)).thenReturn(fixture.payload);

        fixture.service.cancelContribution(CancellationRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .observationId(fixture.currentObservationId.getValue())
                .createdAt(CREATED_AT)
                .build());

        verify(fixture.opportunityRepository, never()).saveAll(anyList());
        verify(fixture.contributionRepository).save(fixture.contribution);
    }

    @Test
    void evaluatesRequestedCurrentMarketStateAndPersistsProfitsBeforeOutboxAndReleaseTime() {
        final Fixture fixture = new Fixture();
        final UUID profitId = UUID.randomUUID();
        final Profit profit = mock(Profit.class);
        final NotificationEventPayload payload = mock(NotificationEventPayload.class);
        when(fixture.contributionRepository.findReleaseVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(fixture.affectedVariants);
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId)))
                .thenReturn(Optional.of(fixture.contribution));
        when(fixture.domainService.canReleaseProfits(fixture.contribution)).thenReturn(true);
        when(fixture.opportunityRepository.findAllByArticleVariants(fixture.affectedVariants))
                .thenReturn(fixture.opportunities);
        final ContributionReleasedEvent event = ContributionReleasedEvent.builder()
                .contribution(fixture.contribution)
                .profits(List.of(profit))
                .createdAt(CREATED_AT)
                .build();
        when(fixture.domainService.releaseProfits(
                fixture.contribution, fixture.affectedVariants, fixture.opportunities)).thenReturn(event);
        when(profit.getId()).thenReturn(new ProfitId(profitId));
        when(fixture.profitDataMapper.toNotificationPayload(profit)).thenReturn(payload);

        fixture.service.releaseProfits(ReleaseRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .build());

        final InOrder order = inOrder(
                fixture.contributionRepository,
                fixture.profitEvaluationLockRepository,
                fixture.opportunityRepository,
                fixture.domainService,
                fixture.profitRepository,
                fixture.profitDataMapper,
                fixture.notificationOutboxHelper,
                fixture.contributionRepository);
        order.verify(fixture.contributionRepository)
                .findReleaseVariants(new IntegrationId(fixture.integrationId));
        order.verify(fixture.profitEvaluationLockRepository).acquire(fixture.articleVariant);
        order.verify(fixture.contributionRepository)
                .findByIntegrationIdForUpdate(new IntegrationId(fixture.integrationId));
        order.verify(fixture.domainService).canReleaseProfits(fixture.contribution);
        order.verify(fixture.opportunityRepository).findAllByArticleVariants(fixture.affectedVariants);
        order.verify(fixture.domainService).releaseProfits(
                fixture.contribution, fixture.affectedVariants, fixture.opportunities);
        order.verify(fixture.profitRepository).saveAll(List.of(profit));
        order.verify(fixture.profitDataMapper).toNotificationPayload(profit);
        order.verify(fixture.notificationOutboxHelper).saveOutboxMessage(profitId, payload);
        order.verify(fixture.contributionRepository).save(fixture.contribution);
    }

    @Test
    void rejectedProfitReleaseDoesNotCreateNotification() {
        final Fixture fixture = new Fixture();
        when(fixture.contributionRepository.findReleaseVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(fixture.affectedVariants);
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId)))
                .thenReturn(Optional.of(fixture.contribution));
        when(fixture.domainService.canReleaseProfits(fixture.contribution)).thenReturn(false);

        fixture.service.releaseProfits(ReleaseRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .build());

        verify(fixture.notificationOutboxHelper, never()).saveOutboxMessage(any(), any());
        verify(fixture.opportunityRepository, never()).findAllByArticleVariants(anyList());
        verifyNoInteractions(fixture.profitRepository);
        verify(fixture.domainService, never()).releaseProfits(any(), anyList(), anyList());
        verify(fixture.contributionRepository, never()).save(fixture.contribution);
    }

    @Test
    void releaseWithoutProfitsStillMarksContributionReleased() {
        final Fixture fixture = new Fixture();
        when(fixture.contributionRepository.findReleaseVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(fixture.affectedVariants);
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId)))
                .thenReturn(Optional.of(fixture.contribution));
        when(fixture.domainService.canReleaseProfits(fixture.contribution)).thenReturn(true);
        when(fixture.opportunityRepository.findAllByArticleVariants(fixture.affectedVariants))
                .thenReturn(fixture.opportunities);
        final ContributionReleasedEvent event = ContributionReleasedEvent.builder()
                .contribution(fixture.contribution)
                .profits(List.of())
                .createdAt(CREATED_AT)
                .build();
        when(fixture.domainService.releaseProfits(
                fixture.contribution, fixture.affectedVariants, fixture.opportunities)).thenReturn(event);

        fixture.service.releaseProfits(ReleaseRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .build());

        verify(fixture.notificationOutboxHelper, never()).saveOutboxMessage(any(), any());
        verify(fixture.profitRepository).saveAll(List.of());
        verify(fixture.contributionRepository).save(fixture.contribution);
    }

    @Test
    void outboxFailureStopsReleaseCompletionAndContributionSave() {
        final Fixture fixture = new Fixture();
        final Profit profit = mock(Profit.class);
        when(fixture.contributionRepository.findReleaseVariants(new IntegrationId(fixture.integrationId)))
                .thenReturn(fixture.affectedVariants);
        when(fixture.contributionRepository.findByIntegrationIdForUpdate(
                new IntegrationId(fixture.integrationId))).thenReturn(Optional.of(fixture.contribution));
        when(fixture.domainService.canReleaseProfits(fixture.contribution)).thenReturn(true);
        when(fixture.opportunityRepository.findAllByArticleVariants(fixture.affectedVariants))
                .thenReturn(fixture.opportunities);
        final ContributionReleasedEvent event = ContributionReleasedEvent.builder()
                .contribution(fixture.contribution)
                .profits(List.of(profit))
                .createdAt(CREATED_AT)
                .build();
        when(fixture.domainService.releaseProfits(
                fixture.contribution, fixture.affectedVariants, fixture.opportunities)).thenReturn(event);
        when(profit.getId()).thenReturn(new ProfitId(UUID.randomUUID()));
        when(fixture.profitDataMapper.toNotificationPayload(profit))
                .thenReturn(mock(NotificationEventPayload.class));
        doThrow(new IllegalStateException("forced notification outbox failure"))
                .when(fixture.notificationOutboxHelper)
                .saveOutboxMessage(any(), any());

        assertThatThrownBy(() -> fixture.service.releaseProfits(ReleaseRequest.builder()
                .sagaId(fixture.sagaId)
                .integrationId(fixture.integrationId)
                .build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("forced notification outbox failure");

        verify(fixture.profitRepository).saveAll(List.of(profit));
        verify(fixture.contributionRepository, never()).save(fixture.contribution);
    }

    private static OpportunityHistory history(final UUID opportunityId) {
        return history(new OpportunityId(opportunityId));
    }

    private static OpportunityHistory history(final OpportunityId opportunityId) {
        return OpportunityHistory.builder()
                .articleVariant(new ArticleVariant(UUID.randomUUID(), UUID.randomUUID()))
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .opportunityId(opportunityId)
                .build();
    }

    private static final class Fixture {
        private final ContributionRepository contributionRepository = mock(ContributionRepository.class);
        private final OpportunityRepository opportunityRepository = mock(OpportunityRepository.class);
        private final ProfitRepository profitRepository = mock(ProfitRepository.class);
        private final ProfitEvaluationLockRepository profitEvaluationLockRepository =
                mock(ProfitEvaluationLockRepository.class);
        private final ContributionDomainService domainService = mock(ContributionDomainService.class);
        private final ContributionDataMapper contributionDataMapper = mock(ContributionDataMapper.class);
        private final ProfitDataMapper profitDataMapper = mock(ProfitDataMapper.class);
        private final IntegrationOutboxHelper responseOutboxHelper = mock(IntegrationOutboxHelper.class);
        private final NotificationOutboxHelper notificationOutboxHelper = mock(NotificationOutboxHelper.class);
        private final ContributionResponseMessagePublisher responseMessagePublisher =
                mock(ContributionResponseMessagePublisher.class);
        private final UUID sagaId = UUID.randomUUID();
        private final UUID integrationId = UUID.randomUUID();
        private final ObservationId currentObservationId = new ObservationId(UUID.randomUUID());
        private final ProductMarketId marketId = new ProductMarketId("KREAM", "P-1");
        private final ProductMarketId outsideMarketId = new ProductMarketId("POIZON", "P-2");
        private final Contribution contribution = mock(Contribution.class);
        private final Opportunity marketOpportunity = mock(Opportunity.class);
        private final Opportunity outsideMarketOpportunity = mock(Opportunity.class);
        private final ArticleVariant articleVariant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        private final ContributionLine existingLine = ContributionLine.builder()
                .articleVariant(articleVariant)
                .build();
        private final List<Opportunity> marketOpportunities = List.of(marketOpportunity);
        private final List<Opportunity> opportunities = List.of(marketOpportunity, outsideMarketOpportunity);
        private final List<ArticleVariant> affectedVariants = List.of(articleVariant);
        private final IntegrationEventPayload payload = mock(IntegrationEventPayload.class);
        private final ContributionRequest request = ContributionRequest.builder()
                .sagaId(sagaId)
                .integrationId(integrationId)
                .observationId(currentObservationId.getValue())
                .revision(6L)
                .marketCode("KREAM")
                .marketProductCode("P-1")
                .observedAt(CREATED_AT.minusSeconds(60))
                .integratedAt(CREATED_AT.minusSeconds(30))
                .validUntil(CREATED_AT.plusSeconds(3600))
                .lines(List.of())
                .createdAt(CREATED_AT)
                .build();
        private final ContributionMessageListenerImpl service = new ContributionMessageListenerImpl(
                contributionRepository,
                opportunityRepository,
                profitRepository,
                profitEvaluationLockRepository,
                domainService,
                contributionDataMapper,
                responseOutboxHelper,
                responseMessagePublisher,
                notificationOutboxHelper,
                profitDataMapper);

        private Fixture() {
            when(responseOutboxHelper.getCompletedBySagaIdAndContributionStatuses(any(), any(), any()))
                    .thenReturn(Optional.empty());
            when(responseOutboxHelper.getCompletedBySagaIdAndContributionStatuses(any(), any()))
                    .thenReturn(Optional.empty());
            when(contributionDataMapper.toContribution(request)).thenReturn(contribution);
            when(domainService.resolveAffectedVariants(contribution, marketOpportunities))
                    .thenReturn(affectedVariants);
            when(opportunityRepository.findAllActiveVariantsByMarket(marketId))
                    .thenReturn(affectedVariants);
            when(opportunityRepository.findAllByMarket(marketId)).thenReturn(marketOpportunities);
            when(contribution.getMarketId()).thenReturn(marketId);
            when(contribution.getObservationId()).thenReturn(currentObservationId);
            when(contribution.getLines()).thenReturn(List.of(existingLine));
            when(marketOpportunity.getMarketId()).thenReturn(marketId);
            when(marketOpportunity.getArticleVariant()).thenReturn(articleVariant);
            when(outsideMarketOpportunity.getMarketId()).thenReturn(outsideMarketId);
            when(outsideMarketOpportunity.getArticleVariant()).thenReturn(articleVariant);
        }

        private void stubCreate(final List<OpportunityHistory> histories,
                                final ContributionEvent event,
                                final ContributionStatus status) {
            when(contribution.getHistories()).thenReturn(histories);
            when(contribution.getStatus()).thenReturn(status);
            when(contributionDataMapper.toIntegrationEventPayload(event)).thenReturn(payload);
            when(domainService.createContribution(eq(contribution), anyList(), anyList())).thenReturn(event);
        }
    }
}
