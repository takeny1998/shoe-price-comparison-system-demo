package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.entity.OpportunityHistory;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.exception.OpportunityNotFoundException;
import kr.system.reselling.shoes.service.opportunity.domain.mapper.ContributionDataMapper;
import kr.system.reselling.shoes.service.opportunity.domain.mapper.ProfitDataMapper;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.notification.NotificationOutboxHelper;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.CancellationRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ReleaseRequest;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher.ContributionResponseMessagePublisher;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ContributionRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.OpportunityRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitRepository;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitEvaluationLockRepository;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class ContributionMessageListenerImpl implements OpportunityMessageListener {

    private final ContributionRepository contributionRepository;
    private final OpportunityRepository opportunityRepository;
    private final ProfitRepository profitRepository;
    private final ProfitEvaluationLockRepository profitEvaluationLockRepository;
    private final ContributionDomainService contributionDomainService;
    private final ContributionDataMapper contributionDataMapper;
    private final IntegrationOutboxHelper responseOutboxHelper;
    private final ContributionResponseMessagePublisher responseMessagePublisher;
    private final NotificationOutboxHelper notificationOutboxHelper;
    private final ProfitDataMapper profitDataMapper;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void createContribution(final @NonNull ContributionRequest request) {
        if (publishIfProcessed(request.sagaId())) {
            return;
        }

        final Contribution contribution = contributionDataMapper.toContribution(request);
        final List<ArticleVariant> lockCandidates = new ArrayList<>(
                opportunityRepository.findAllActiveVariantsByMarket(contribution.getMarketId()));
        contribution.getLines().stream()
                .map(line -> line.articleVariant())
                .forEach(lockCandidates::add);

        acquireVariantLocks(lockCandidates);

        final List<Opportunity> marketOpportunities = opportunityRepository.findAllByMarket(
                contribution.getMarketId());
        final List<ArticleVariant> affectedVariants = contributionDomainService.resolveAffectedVariants(
                contribution, marketOpportunities);

        if (!lockCandidates.containsAll(affectedVariants)) {
            throw new ConcurrencyFailureException(
                    "Opportunity affected variants changed during lock acquisition");
        }

        final List<Opportunity> opportunities = new ArrayList<>(marketOpportunities);
        for (final ContributionLine line : contribution.getLines()) {
            if (opportunities.stream().anyMatch(opportunity -> line.articleVariant().equals(opportunity.getArticleVariant()))) continue;
            opportunities.add(Opportunity.create(contribution.getMarketId(), line.articleVariant()));
        }
        final List<String> failureMessages = new ArrayList<>();

        final ContributionEvent event = contributionDomainService.createContribution(
                contribution,
                opportunities,
                failureMessages);

        contributionRepository.save(contribution);
        if (contribution.getStatus() == ContributionStatus.COMPLETED) {
            opportunityRepository.saveAll(opportunities);
        }

        responseOutboxHelper.saveResponseOutboxMessage(
                contributionDataMapper.toIntegrationEventPayload(event),
                contribution.getStatus(),
                OutboxStatus.STARTED,
                request.sagaId());
    }

    private void acquireVariantLocks(final @NonNull List<ArticleVariant> variants) {
        final List<ArticleVariant> ordered = variants.stream()
                .distinct()
                .sorted(Comparator.comparing(ArticleVariant::articleId)
                        .thenComparing(ArticleVariant::sizeId))
                .toList();

        for (final ArticleVariant variant : ordered) {
            profitEvaluationLockRepository.acquire(variant);
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelContribution(final @NonNull CancellationRequest request) {
        if (publishCancelledIfProcessed(request.sagaId())) return;

        final IntegrationId id = new IntegrationId(request.integrationId());
        acquireVariantLocks(contributionRepository.findCompensationVariants(id));
        final Contribution contribution = contributionRepository.findByIntegrationIdForUpdate(id)
                .orElseThrow(() -> new OpportunityNotFoundException(
                        "Contribution not found: " + request.integrationId()));
        final List<OpportunityId> opportunityIds = contribution.getHistories().stream()
                .map(OpportunityHistory::getOpportunityId)
                .toList();
        final List<Opportunity> opportunities = opportunityIds.isEmpty()
                ? List.of()
                : opportunityRepository.findAllByIds(opportunityIds);
        final ContributionEvent event = contributionDomainService.cancelContribution(
                contribution, opportunities);

        if (!opportunities.isEmpty()) {
            opportunityRepository.saveAll(opportunities);
        }
        contributionRepository.save(contribution);

        responseOutboxHelper.saveResponseOutboxMessage(
                contributionDataMapper.toIntegrationEventPayload(event),
                ContributionStatus.CANCELLED,
                OutboxStatus.STARTED,
                request.sagaId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void releaseProfits(final @NonNull ReleaseRequest request) {
        final IntegrationId id = new IntegrationId(request.integrationId());
        final List<ArticleVariant> variants = contributionRepository.findReleaseVariants(id);
        acquireVariantLocks(variants);
        final Contribution contribution = contributionRepository.findByIntegrationIdForUpdate(id)
                .orElseThrow(() -> new OpportunityNotFoundException(
                        "Contribution not found: " + request.integrationId()));
        if (!contributionDomainService.canReleaseProfits(contribution)) return;

        final List<Opportunity> current = opportunityRepository.findAllByArticleVariants(variants);
        final ContributionReleasedEvent releasedEvent = contributionDomainService.releaseProfits(
                contribution, variants, current);
        profitRepository.saveAll(releasedEvent.getProfits());
        for (final Profit profit : releasedEvent.getProfits()) {
            notificationOutboxHelper.saveOutboxMessage(
                    profit.getId().getValue(), profitDataMapper.toNotificationPayload(profit));
        }
        contributionRepository.save(releasedEvent.getContribution());
    }

    private boolean publishIfProcessed(final @NonNull UUID sagaId) {
        final Optional<IntegrationOutboxMessage> completed = responseOutboxHelper
                .getCompletedBySagaIdAndContributionStatuses(
                        sagaId, ContributionStatus.COMPLETED, ContributionStatus.FAILED);
        if (completed.isEmpty()) return false;
        responseMessagePublisher.publish(completed.get(), responseOutboxHelper::updateOutboxMessage);
        return true;
    }

    private boolean publishCancelledIfProcessed(final @NonNull UUID sagaId) {
        final Optional<IntegrationOutboxMessage> cancelled = responseOutboxHelper
                .getCompletedBySagaIdAndContributionStatuses(sagaId, ContributionStatus.CANCELLED);
        if (cancelled.isEmpty()) return false;
        responseMessagePublisher.publish(cancelled.get(), responseOutboxHelper::updateOutboxMessage);
        return true;
    }
}
