package demo.opportunity.application;

import jakarta.validation.ConstraintViolation;
import java.util.Set;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import lombok.RequiredArgsConstructor;

import demo.opportunity.application.ports.input.OpportunityMessageListener;
import demo.opportunity.application.ports.output.ContributionCommitPort;
import demo.opportunity.application.ports.output.ContributionCommitPort.ContributionResponse;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.application.ports.output.OpportunityRepository;
import demo.opportunity.application.ports.output.ReleaseRepository;
import demo.opportunity.application.ports.output.ReleaseRepository.NotificationOutboxMessage;
import demo.opportunity.domain.ContributionDomainService;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public final class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository opportunities;
    private final ContributionCommitPort commits;
    private final ContributionDomainService domain;
    private final ReleaseRepository releases;
    private final Validator validator;
    private final ContributionDataMapper mapper = new ContributionDataMapper();

    @Override
    public void createContribution(final ContributionRequest request) {
        final Set<ConstraintViolation<ContributionRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        if (commits.replayResponse(request.sagaId(), false)) {
            return;
        }
        final Draft draft = mapper.toDraft(request);
        final List<Opportunity> candidates = new ArrayList<>(opportunities.findAllByMarket(request.marketId()));
        final CatalogEntryId entryId = draft.line().catalogEntryId();
        if (candidates.stream().noneMatch(opportunity -> opportunity.entryId().equals(entryId))) {
            candidates.add(Opportunity.create(draft.marketId(), entryId));
        }
        final ContributionEvent event = domain.createContribution(draft, candidates);
        final Contribution contribution = event.contribution();
        commits.commit(event, new ContributionResponse(UUID.randomUUID(), request.flowId(), request.sagaId(), request.integrationId(),
                contribution.id(), contribution.status(), event.failures()));
    }

    @Override
    public void cancelContribution(final CancellationRequest request) {
        if (commits.replayResponse(request.sagaId(), true)) {
            return;
        }
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow(
                () -> new OpportunityNotFoundException("기여를 찾을 수 없습니다. 통합 ID=" + request.integrationId()));
        final Map<IntegrationId, ContributionStatus> predecessorStatuses = contribution.histories().stream()
                .flatMap(history -> history.activePrevious().stream())
                .map(Opportunity.State::integrationId)
                .distinct()
                .collect(Collectors.toMap(Function.identity(),
                        id -> contributions.findByIntegrationId(id).orElseThrow(() ->
                                new OpportunityNotFoundException("이력의 선행 기여를 찾을 수 없습니다. 통합 ID=" + id)).status()));
        final ContributionEvent event = domain.cancelContribution(contribution,
                opportunities.findAllByIds(contribution.histories().stream().map(OpportunityHistory::opportunityId).toList()),
                predecessorStatuses);
        commits.commit(event, new ContributionResponse(UUID.randomUUID(), request.flowId(), request.sagaId(), request.integrationId(),
                contribution.id(), contribution.status(), event.failures()));
    }

    @Override
    public void releaseProfits(final ReleaseRequest request) {
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow(
                () -> new OpportunityNotFoundException("기여를 찾을 수 없습니다. 통합 ID=" + request.integrationId()));
        if (!domain.canReleaseProfits(contribution)) {
            return;
        }
        final LinkedHashSet<CatalogEntryId> affected = new LinkedHashSet<CatalogEntryId>();
        affected.add(contribution.line().catalogEntryId());
        for (final OpportunityHistory history : contribution.histories()) {
            affected.add(history.entryId());
        }
        final List<CatalogEntryId> entryIds = List.copyOf(affected);
        final ContributionReleasedEvent event = domain.releaseProfits(
                contribution, entryIds, opportunities.findAllByCatalogEntries(entryIds));
        final List<NotificationOutboxMessage> messages = event.profits().stream()
                .map(profit -> new NotificationOutboxMessage(UUID.randomUUID(), request.flowId(), request.sagaId(), profit))
                .toList();
        releases.commitRelease(event.contribution(), event.profits(), messages);
    }
}
