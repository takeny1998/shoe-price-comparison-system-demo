package demo.opportunity.application.service;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.mapper.OpportunityApplicationMapper;
import demo.opportunity.application.ports.input.OpportunityInputPort;
import demo.opportunity.application.ports.input.ProfitQueryHandler.Side;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.Candidate;
import demo.opportunity.application.ports.output.repository.ContributionCommitPort;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.repository.PublicationCommitOutputPort;
import demo.opportunity.application.ports.output.repository.ReleasedProfitIndexPort;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.service.ContributionDomainService;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ContributionMessageListenerImpl implements OpportunityInputPort {
    private final ContributionRepository contributions;
    private final OpportunityRepository markets;
    private final ContributionCommitPort commits;
    private final PublicationCommitOutputPort publications;
    private final ReleasedProfitIndexPort index;
    private final OpportunityEvidenceLookup evidence;
    private final ContributionDomainService domain;
    private final OpportunityApplicationMapper mapper;
    private final Clock clock;

    public ContributionMessageListenerImpl(ContributionRepository contributions, OpportunityRepository markets,
                                          ContributionCommitPort commits, PublicationCommitOutputPort publications,
                                          ReleasedProfitIndexPort index, OpportunityEvidenceLookup evidence,
                                          ContributionDomainService domain, OpportunityApplicationMapper mapper, Clock clock) {
        this.contributions = contributions;
        this.markets = markets;
        this.commits = commits;
        this.publications = publications;
        this.index = index;
        this.evidence = evidence;
        this.domain = domain;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public void contribute(ContributionRequest request) {
        if (contributions.byIntegration(new IntegrationId(request.integrationId())).isPresent()) {
            return;
        }
        var contribution = mapper.toContribution(request);
        var affected = new ArrayList<>(markets.byMarket(contribution.marketId()));
        var entry = contribution.lines().getFirst().entryId();
        if (affected.stream().noneMatch(row -> row.entryId().equals(entry))) {
            affected.add(Opportunity.create(contribution.marketId(), entry));
        }
        var result = domain.createContribution(contribution, affected);
        var changed = result.contribution().histories().stream().map(OpportunityHistory::opportunityId)
                .collect(Collectors.toSet());
        commits.commit(result.contribution(), affected.stream().filter(market -> changed.contains(market.id())).toList(),
                mapper.toResponse(request.sagaId(), result));
    }

    @Override
    public void cancel(RoundRequest request) {
        var id = new IntegrationId(request.integrationId());
        var saved = contributions.byIntegration(id)
                .filter(contribution -> contributions.matchesSaga(id, request.sagaId()))
                .filter(contribution -> contribution.status() != ContributionStatus.CANCELLED);
        if (saved.isEmpty()) {
            return;
        }
        var contribution = saved.get();
        var ids = contribution.histories().stream().map(OpportunityHistory::opportunityId).collect(Collectors.toSet());
        var current = markets.byIds(ids);
        var result = domain.cancelContribution(contribution, current, contributions.inMarketOrder(contribution.marketId()));
        commits.commit(result.contribution(), current, mapper.toResponse(request.sagaId(), result));
    }

    @Override
    public ReleaseResult release(RoundRequest request) {
        return releaseProfits(request);
    }

    public ReleaseResult releaseProfits(RoundRequest request) {
        var id = new IntegrationId(request.integrationId());
        var existing = contributions.byIntegration(id).filter(row -> contributions.matchesSaga(id, request.sagaId()));
        if (existing.isEmpty()) {
            return ReleaseResult.UNAVAILABLE;
        }
        var contribution = existing.get();
        if (contribution.releasedAt() != null) {
            return ReleaseResult.ALREADY_RELEASED;
        }
        if (!domain.canReleaseProfits(contribution)) {
            return ReleaseResult.UNAVAILABLE;
        }
        var at = clock.instant();
        var entries = domain.affectedEntries(contribution);
        var eligible = new ArrayList<Opportunity>();
        var sources = new HashMap<UUID, Side>();
        for (var market : markets.byEntries(entries)) {
            if (!market.isActive() || !market.validUntil().isAfter(at)) {
                continue;
            }
            var observed = evidence.interpretation(market.observationId().value());
            if (observed.isEmpty()) {
                continue;
            }
            var interpretation = observed.get();
            var owner = domain.currentContributor(market, contributions.inMarketOrder(market.marketId()));
            var entry = market.entryId().value();
            if (owner == null || !entry.equals(interpretation.entryId()) || owner.revision() != interpretation.revision()
                    || evidence.owner(interpretation.bindingText())
                    .filter(binding -> !binding.pendingTransfer() && entry.equals(binding.entryId())).isEmpty()) {
                continue;
            }
            var price = market.maxSellingPrice() == null ? market.minBuyingPrice() : market.maxSellingPrice();
            sources.put(market.observationId().value(), new Side(market.marketId().marketCode(),
                    market.marketId().marketProductCode(), market.observationId().value(), price.amount(),
                    interpretation.bindingText(), owner.revision(), market.validUntil()));
            eligible.add(market);
        }
        var released = domain.releaseProfits(contribution, eligible, at);
        var rows = released.profits().stream().map(profit -> mapper.toPublication(profit,
                sources.get(profit.buyingObservationId().value()), sources.get(profit.sellingObservationId().value()))).toList();
        var notices = rows.stream().map(Candidate::new).toList();
        return publications.commit(released, entries, rows, notices) ? ReleaseResult.COMMITTED : ReleaseResult.RETRY;
    }

    @Override
    public void invalidateBinding(BindingChange binding) {
        index.removeCurrentByBinding(binding.text(), binding.eventId());
    }
}
