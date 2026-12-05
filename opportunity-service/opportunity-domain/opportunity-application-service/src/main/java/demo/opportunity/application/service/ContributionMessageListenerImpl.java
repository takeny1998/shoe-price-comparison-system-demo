package demo.opportunity.application.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.mapper.OpportunityApplicationMapper;
import demo.opportunity.application.ports.input.OpportunityMessageListener;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.input.ProfitQueryHandler.Side;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.Candidate;
import demo.opportunity.application.ports.output.repository.ContributionCommitPort;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup.Interpretation;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup.Ownership;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.repository.PublicationCommitOutputPort;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.service.ContributionDomainService;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ContributionMessageListenerImpl implements OpportunityMessageListener {
    private final ContributionRepository contributions;
    private final OpportunityRepository markets;
    private final ContributionCommitPort commits;
    private final PublicationCommitOutputPort publications;
    private final OpportunityEvidenceLookup evidence;
    private final ContributionDomainService domain;
    private final OpportunityApplicationMapper mapper;
    private final Clock clock;

    public ContributionMessageListenerImpl(ContributionRepository contributions, OpportunityRepository markets,
                                          ContributionCommitPort commits, PublicationCommitOutputPort publications,
                                          OpportunityEvidenceLookup evidence,
                                          ContributionDomainService domain, OpportunityApplicationMapper mapper, Clock clock) {
        this.contributions = contributions;
        this.markets = markets;
        this.commits = commits;
        this.publications = publications;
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
        Contribution contribution = mapper.toContribution(request);
        List<Opportunity> affected = new ArrayList<>(markets.byMarket(contribution.marketId()));
        CatalogEntryId entry = contribution.lines().getFirst().entryId();
        if (affected.stream().noneMatch(row -> row.entryId().equals(entry))) {
            affected.add(Opportunity.create(contribution.marketId(), entry));
        }
        ContributionEvent result = domain.createContribution(contribution, affected);
        Set<OpportunityId> changed = result.contribution().histories().stream().map(OpportunityHistory::opportunityId)
                .collect(Collectors.toSet());
        commits.commit(result.contribution(), affected.stream().filter(market -> changed.contains(market.id())).toList(),
                mapper.toResponse(request.sagaId(), result));
    }

    @Override
    public void cancel(RoundRequest request) {
        IntegrationId id = new IntegrationId(request.integrationId());
        Optional<Contribution> saved = contributions.byIntegration(id)
                .filter(contribution -> contributions.matchesSaga(id, request.sagaId()))
                .filter(contribution -> contribution.status() != ContributionStatus.CANCELLED);
        if (saved.isEmpty()) {
            return;
        }
        Contribution contribution = saved.get();
        Set<OpportunityId> ids = contribution.histories().stream().map(OpportunityHistory::opportunityId).collect(Collectors.toSet());
        List<Opportunity> current = markets.byIds(ids);
        ContributionEvent result = domain.cancelContribution(contribution, current, contributions.inMarketOrder(contribution.marketId()));
        commits.commit(result.contribution(), current, mapper.toResponse(request.sagaId(), result));
    }

    @Override
    public ReleaseResult releaseProfits(RoundRequest request) {
        IntegrationId id = new IntegrationId(request.integrationId());
        Optional<Contribution> existing = contributions.byIntegration(id).filter(row -> contributions.matchesSaga(id, request.sagaId()));
        if (existing.isEmpty()) {
            return ReleaseResult.UNAVAILABLE;
        }
        Contribution contribution = existing.get();
        if (contribution.releasedAt() != null) {
            return ReleaseResult.ALREADY_RELEASED;
        }
        if (!domain.canReleaseProfits(contribution)) {
            return ReleaseResult.UNAVAILABLE;
        }
        Instant at = clock.instant();
        Set<CatalogEntryId> entries = domain.affectedEntries(contribution);
        List<Opportunity> matched = new ArrayList<>();
        Map<UUID, Side> sources = new HashMap<>();
        Map<ProductMarketId, List<Contribution>> appliedByMarket = new HashMap<>();
        for (Opportunity market : markets.byEntries(entries)) {
            if (market.observationId() == null) {
                continue;
            }
            Optional<Interpretation> observed = evidence.interpretation(market.observationId().value());
            if (observed.isEmpty()) {
                continue;
            }
            Interpretation interpretation = observed.get();
            Optional<Ownership> catalog = evidence.owner(interpretation.bindingText());
            if (catalog.isEmpty()) {
                continue;
            }
            Ownership ownership = catalog.get();
            CatalogEntryId entryAtCatalog = new CatalogEntryId(ownership.entryId());
            CatalogEntryId entryAtObservation = interpretation.entryId() == null
                    ? null : new CatalogEntryId(interpretation.entryId());
            List<Contribution> applied = appliedByMarket.computeIfAbsent(market.marketId(), contributions::inMarketOrder);
            Optional<Contribution> owner = domain.currentForRelease(market, applied, entryAtCatalog,
                    ownership.pendingTransfer(), entryAtObservation, interpretation.revision());
            if (owner.isPresent()) {
                Money price = market.maxSellingPrice() == null ? market.minBuyingPrice() : market.maxSellingPrice();
                sources.put(market.observationId().value(), new Side(market.marketId().marketCode(),
                        market.marketId().marketProductCode(), market.observationId().value(), price.amount(),
                        interpretation.bindingText(), owner.get().revision(), market.validUntil()));
                matched.add(market);
            }
        }
        ContributionReleasedEvent released = domain.releaseProfits(contribution, matched, at);
        List<ProfitView> rows = released.profits().stream().map(profit -> mapper.toPublication(profit,
                sources.get(profit.buyingObservationId().value()), sources.get(profit.sellingObservationId().value()))).toList();
        List<Candidate> notices = rows.stream().map(Candidate::new).toList();
        return publications.commit(released, entries, rows, notices) ? ReleaseResult.COMMITTED : ReleaseResult.RETRY;
    }

}
