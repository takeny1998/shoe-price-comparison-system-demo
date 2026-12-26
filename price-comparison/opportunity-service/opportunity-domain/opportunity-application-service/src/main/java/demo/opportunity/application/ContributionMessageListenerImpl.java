package demo.opportunity.application;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import demo.opportunity.domain.ContributionDomainService;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository opportunities;
    private final ReplacementOutboxHelper responses;
    private final ContributionDomainService domain;
    private final ProfitRepository profits;
    private final Validator validator;
    private final ContributionDataMapper mapper;

    @Override
    @Transactional
    public void createContribution(final ContributionRequest request) {
        final Set<ConstraintViolation<ContributionRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        if (responses.replayResponse(request.sagaId(), false)) {
            return;
        }
        final Contribution contribution = mapper.toContribution(request);
        final List<Opportunity> candidates = new ArrayList<>(opportunities.findAllByProductId(request.productId()));
        final ItemId entryId = contribution.line().catalogEntryId();
        if (candidates.stream().noneMatch(opportunity -> opportunity.entryId().equals(entryId))) {
            candidates.add(mapper.toOpportunityCandidate(contribution.productId(), contribution.marketCode(), entryId));
        }
        final ContributionEvent event = domain.createContribution(contribution, candidates);
        contributions.save(event.contribution());
        opportunities.saveOpportunities(event.changed());
        responses.saveResponseOutboxMessage(request.flowId(), request.sagaId(), mapper.toResponsePayload(event), event.createdAt());
    }

    @Override
    @Transactional
    public void cancelContribution(final CancellationRequest request) {
        if (responses.replayResponse(request.sagaId(), true)) {
            return;
        }
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow(
                () -> new OpportunityNotFoundException("기여를 찾을 수 없습니다. 통합 ID=" + request.integrationId()));
        final Map<ReplacementId, ContributionStatus> predecessorStatuses = contribution.histories().stream()
                .flatMap(history -> history.activePrevious().stream())
                .map(Opportunity.State::integrationId)
                .distinct()
                .collect(Collectors.toMap(Function.identity(),
                        id -> contributions.findByIntegrationId(id).orElseThrow(() ->
                                new OpportunityNotFoundException("이력의 선행 기여를 찾을 수 없습니다. 통합 ID=" + id)).resolvedStatus()));
        final ContributionEvent event = domain.cancelContribution(contribution,
                opportunities.findAllByIds(contribution.histories().stream().map(OpportunityHistory::opportunityId).toList()),
                predecessorStatuses);
        opportunities.saveOpportunities(event.changed());
        contributions.save(event.contribution());
        responses.saveResponseOutboxMessage(request.flowId(), request.sagaId(), mapper.toResponsePayload(event), event.createdAt());
    }

    @Override
    @Transactional
    public void releaseProfits(final ReleaseRequest request) {
        final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow(
                () -> new OpportunityNotFoundException("기여를 찾을 수 없습니다. 통합 ID=" + request.integrationId()));
        if (!domain.canReleaseProfits(contribution)) {
            return;
        }
        final Set<ItemId> affected = new LinkedHashSet<>();
        affected.add(contribution.line().catalogEntryId());
        for (final OpportunityHistory history : contribution.histories()) {
            affected.add(history.entryId());
        }
        final List<ItemId> entryIds = List.copyOf(affected);
        final ContributionReleasedEvent event = domain.releaseProfits(
                contribution, entryIds, opportunities.findAllByCatalogEntries(entryIds));
        profits.saveProfits(event.profits());
        contributions.save(event.contribution());
    }
}
