package demo.opportunity.application;

import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.mapper.ProfitDataMapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.transaction.OpportunityTransaction;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import demo.opportunity.domain.ContributionDomainService;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import demo.common.domain.valueobject.ContributionStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository opportunities;
    private final IntegrationOutboxRepository responses;
    private final ContributionDomainService domain;
    private final ProfitRepository profits;
    private final NotificationOutboxRepository notices;
    private final OpportunityTransaction transaction;
    private final Validator validator;
    private final ContributionDataMapper mapper = new ContributionDataMapper();
    private final ProfitDataMapper profitMapper = new ProfitDataMapper();

    @Override
    public void createContribution(final ContributionRequest request) {
        final Set<ConstraintViolation<ContributionRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        transaction.execute(() -> {
            if (replayResponse(request.sagaId(), false)) {
                return;
            }
            final Draft draft = mapper.toDraft(request);
            final List<Opportunity> candidates = new ArrayList<>(opportunities.findAllByMarket(request.marketId()));
            final CatalogEntryId entryId = draft.line().catalogEntryId();
            if (candidates.stream().noneMatch(opportunity -> opportunity.entryId().equals(entryId))) {
                candidates.add(Opportunity.create(draft.marketId(), entryId));
            }
            final ContributionEvent event = domain.createContribution(draft, candidates);
            contributions.save(event.contribution());
            opportunities.saveOpportunities(event.changed());
            responses.saveResponse(mapper.toResponse(request.flowId(), request.sagaId(), event));
        });
    }

    @Override
    public void cancelContribution(final CancellationRequest request) {
        transaction.execute(() -> {
            if (replayResponse(request.sagaId(), true)) {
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
            opportunities.saveOpportunities(event.changed());
            contributions.save(event.contribution());
            responses.saveResponse(mapper.toResponse(request.flowId(), request.sagaId(), event));
        });
    }

    @Override
    public void releaseProfits(final ReleaseRequest request) {
        transaction.execute(() -> {
            final Contribution contribution = contributions.findByIntegrationId(request.integrationId()).orElseThrow(
                    () -> new OpportunityNotFoundException("기여를 찾을 수 없습니다. 통합 ID=" + request.integrationId()));
            if (!domain.canReleaseProfits(contribution)) {
                return;
            }
            final Set<CatalogEntryId> affected = new LinkedHashSet<>();
            affected.add(contribution.line().catalogEntryId());
            for (final OpportunityHistory history : contribution.histories()) {
                affected.add(history.entryId());
            }
            final List<CatalogEntryId> entryIds = List.copyOf(affected);
            final ContributionReleasedEvent event = domain.releaseProfits(
                    contribution, entryIds, opportunities.findAllByCatalogEntries(entryIds));
            profits.saveProfits(event.profits());
            for (final Profit profit : event.profits()) {
                notices.saveNotice(profitMapper.toNotification(request.flowId(), request.sagaId(), profit));
            }
            contributions.save(event.contribution());
        });
    }

    private boolean replayResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ContributionResponse> stored = responses.findResponse(sagaId, cancellation);
        stored.ifPresent(responses::queueResponse);
        return stored.isPresent();
    }
}
