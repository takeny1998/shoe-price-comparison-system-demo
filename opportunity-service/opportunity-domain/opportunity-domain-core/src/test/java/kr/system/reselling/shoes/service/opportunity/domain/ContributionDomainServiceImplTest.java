package kr.system.reselling.shoes.service.opportunity.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.Money;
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
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ContributionDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-08-29T12:00:00Z");
    private static final Instant T0 = NOW.minusSeconds(120);
    private static final Instant T1 = NOW.minusSeconds(60);
    private static final Instant T2 = NOW.minusSeconds(30);
    private static final Instant VALID_UNTIL = NOW.plusSeconds(600);
    private static final ProductMarketId MARKET = new ProductMarketId("KREAM", "P-1");
    private static final ProductMarketId BUYING_MARKET = new ProductMarketId("POIZON", "P-2");

    private final OpportunityDomainService opportunityDomainService = new OpportunityDomainServiceImpl();
    private final ContributionDomainService service = new ContributionDomainServiceImpl(
            Clock.fixed(NOW, ZoneOffset.UTC), opportunityDomainService);
    private final ArticleVariant variantA = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
    private final ArticleVariant variantB = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());

    @Test
    void resolvesVariantsFromCurrentProjectionAndNewLines() {
        final ArticleVariant currentVariant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        final ArticleVariant newLineVariant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        final ProductMarketId marketId = new ProductMarketId("KREAM", "P-1");
        final Contribution contribution = Contribution.builder()
                .authorityAt(NOW)
                .integratedAt(NOW.plusSeconds(1))
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .validUntil(NOW.plusSeconds(3600))
                .observationId(new ObservationId(UUID.randomUUID()))
                .marketId(marketId)
                .lines(List.of(ContributionLine.builder().articleVariant(newLineVariant).build()))
                .build();
        final Opportunity currentOpportunity = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(marketId)
                .articleVariant(currentVariant)
                .observationId(new ObservationId(UUID.randomUUID()))
                .build();
        final Opportunity inactiveOpportunity = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(marketId)
                .articleVariant(new ArticleVariant(UUID.randomUUID(), UUID.randomUUID()))
                .invalidatedAt(Instant.parse("2026-09-01T09:00:00Z"))
                .build();

        assertThat(service.resolveAffectedVariants(
                contribution, List.of(currentOpportunity, inactiveOpportunity)))
                .containsExactly(currentVariant, newLineVariant);
    }

    @Test
    void activatesNewOpportunityWithPriorAbsentHistoryWithoutCreatingProfit() {
        final ObservationId observationId = observationId();
        final Opportunity buying = opportunity(BUYING_MARKET, observationId(), variantA, null, "5000", T0, T0);
        final Opportunity shell = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(MARKET)
                .articleVariant(variantA)
                .build();
        final List<Opportunity> opportunities = new ArrayList<>(List.of(buying, shell));
        final Contribution contribution = contribution(observationId, 3L, T1, T1, List.of(
                line(variantA, "6500", null, T1, VALID_UNTIL)));

        final ContributionEvent event = service.createContribution(
                contribution, opportunities, new ArrayList<>());

        assertThat(event).isInstanceOf(ContributionCompletedEvent.class);
        assertThat(contribution.getStatus()).isEqualTo(ContributionStatus.COMPLETED);
        assertThat(contribution.getHistories()).singleElement().satisfies(history -> {
            assertThat(history.getId()).isNotNull();
            assertThat(history.getContributionId()).isEqualTo(contribution.getId());
            assertThat(history.getOpportunityId()).isEqualTo(shell.getId());
            assertThat(history.getObservationId()).isNull();
            assertThat(history.isActive()).isFalse();
        });
        assertThat(shell.isActive()).isTrue();
        assertThat(shell.getObservationId()).isEqualTo(observationId);
        assertThat(shell.getMaxSellingPrice()).isEqualTo(money("6500"));
        assertThat(contribution.getProfits()).isEmpty();
    }

    @Test
    void newContributionUpdatesProjectionAndRecordsPreviousPrice() {
        final ObservationId observationId = observationId();
        final Opportunity selling = opportunity(MARKET, observationId, variantA, "100", null, T1, T1);
        final Contribution nextContribution = contribution(observationId, 5L, T2, T2, List.of(
                line(variantA, "120", null, T2, VALID_UNTIL)));
        final List<Opportunity> opportunities = new ArrayList<>(List.of(selling));

        service.createContribution(nextContribution, opportunities, new ArrayList<>());

        assertThat(selling.getMaxSellingPrice()).isEqualTo(money("120"));
        assertThat(nextContribution.getHistories()).singleElement().satisfies(previous ->
                assertThat(previous.getMaxSellingPrice()).isEqualTo(money("100")));
    }

    @Test
    void cancellingOlderContributionDoesNotOverwriteNewerContribution() {
        final ObservationId observationId = observationId();
        final Opportunity selling = opportunity(MARKET, observationId, variantA, "80", null, T0, T0);
        final List<Opportunity> opportunities = new ArrayList<>(List.of(selling));
        final Contribution c1 = contribution(observationId, 1L, T1, T1, List.of(
                line(variantA, "100", null, T1, VALID_UNTIL)));
        service.createContribution(c1, opportunities, new ArrayList<>());

        final Contribution c2 = contribution(observationId, 2L, T2, T2, List.of(
                line(variantA, "120", null, T2, VALID_UNTIL)));
        service.createContribution(c2, opportunities, new ArrayList<>());
        service.cancelContribution(c1, opportunities);

        assertThat(c1.getStatus()).isEqualTo(ContributionStatus.CANCELLED);
        assertThat(selling.getMaxSellingPrice()).isEqualTo(money("120"));
        assertThat(selling.getIntegratedAt()).isEqualTo(T2);
        assertThat(selling.isActive()).isTrue();
    }

    @Test
    void cancellationDoesNotDependOnNonPersistentContributionLines() {
        final ObservationId observationId = observationId();
        final Opportunity selling = opportunity(MARKET, observationId, variantA, "80", null, T0, T0);
        final List<Opportunity> opportunities = new ArrayList<>(List.of(selling));
        final Contribution created = contribution(observationId, 1L, T1, T1, List.of(
                line(variantA, "100", null, T1, VALID_UNTIL)));
        service.createContribution(created, opportunities, new ArrayList<>());

        final Contribution reconstructed = contributionRoot(
                observationId,
                1L,
                T1,
                T1,
                ContributionStatus.COMPLETED,
                List.of(),
                created.getHistories());

        service.cancelContribution(reconstructed, opportunities);

        assertThat(reconstructed.getStatus()).isEqualTo(ContributionStatus.CANCELLED);
        assertThat(selling.getMaxSellingPrice()).isEqualTo(money("80"));
        assertThat(selling.getIntegratedAt()).isEqualTo(T0);
    }

    @Test
    void cancellationRestoresOnlyOpportunityIdsChangedByContribution() {
        final ObservationId observationId = observationId();
        final Opportunity unchangedSelling = opportunity(MARKET, observationId, variantA, "110", null, T1, T1);
        final Opportunity changedSelling = opportunity(MARKET, observationId, variantB, "220", null, T2, T2);
        final ContributionId contributionId = contributionId();
        final Contribution contribution = contributionRoot(observationId, 3L, T2, T2,
                ContributionStatus.COMPLETED,
                List.of(line(variantB, "220", null, T2, VALID_UNTIL)),
                List.of(history(contributionId, changedSelling, observationId, true,
                        "200", null, T0, T0, VALID_UNTIL, T1)));

        service.cancelContribution(contribution, new ArrayList<>(List.of(unchangedSelling, changedSelling)));

        assertThat(unchangedSelling.getMaxSellingPrice()).isEqualTo(money("110"));
        assertThat(unchangedSelling.getIntegratedAt()).isEqualTo(T1);
        assertThat(changedSelling.getMaxSellingPrice()).isEqualTo(money("200"));
        assertThat(changedSelling.getIntegratedAt()).isEqualTo(T0);
    }

    @Test
    void staleCancellationDoesNotOverwriteNewerOpportunityState() {
        final ObservationId observationId = observationId();
        final ObservationId newerObservationId = observationId();
        final Opportunity selling = opportunity(MARKET, newerObservationId, variantA, "120", null, T2, T2);
        final ContributionId c1Id = contributionId();
        final Contribution c1 = contributionRoot(observationId, 1L, T1, T1,
                ContributionStatus.COMPLETED,
                List.of(line(variantA, "100", null, T1, VALID_UNTIL)),
                List.of(history(c1Id, selling, observationId, true, "80", null, T0, T0, VALID_UNTIL, T0)));

        service.cancelContribution(c1, new ArrayList<>(List.of(selling)));

        assertThat(c1.getStatus()).isEqualTo(ContributionStatus.CANCELLED);
        assertThat(selling.getObservationId()).isEqualTo(newerObservationId);
        assertThat(selling.getMaxSellingPrice()).isEqualTo(money("120"));
        assertThat(selling.isActive()).isTrue();
    }

    @Test
    void identicalReinputCreatesNoOpportunityHistory() {
        final ObservationId observationId = observationId();
        final Opportunity selling = opportunity(MARKET, observationId, variantA, "100", null, T1, T1);
        final Contribution contribution = contribution(observationId, 1L, T1, T1, List.of(
                line(variantA, "100", null, T1, VALID_UNTIL)));

        service.createContribution(contribution, new ArrayList<>(List.of(selling)), new ArrayList<>());

        assertThat(contribution.getStatus()).isEqualTo(ContributionStatus.COMPLETED);
        assertThat(contribution.getHistories()).isEmpty();
        assertThat(selling.isActive()).isTrue();
    }

    @Test
    void omittedActiveVariantStoresItsPriorStateAndDeactivatesIt() {
        final ObservationId observationId = observationId();
        final Opportunity sellingA = opportunity(MARKET, observationId, variantA, "100", null, T1, T1);
        final Opportunity sellingB = opportunity(MARKET, observationId, variantB, "200", null, T1, T1);
        final Contribution contribution = contribution(observationId, 2L, T2, T2, List.of(
                line(variantA, "100", null, T1, VALID_UNTIL)));
        final List<Opportunity> opportunities = new ArrayList<>(List.of(sellingA, sellingB));

        service.createContribution(contribution, opportunities, new ArrayList<>());

        assertThat(contribution.getHistories()).singleElement().satisfies(rollback -> {
            assertThat(rollback.getOpportunityId()).isEqualTo(sellingB.getId());
            assertThat(rollback.isActive()).isTrue();
            assertThat(rollback.getMaxSellingPrice()).isEqualTo(money("200"));
        });
        assertThat(sellingA.isActive()).isTrue();
        assertThat(sellingB.isActive()).isFalse();
    }

    @Test
    void staleCreateFailsWithoutCompensatingCurrentProjection() {
        final ObservationId observationId = observationId();
        final Opportunity selling = opportunity(MARKET, observationId, variantA, "6000", null, T1, T1);
        final Contribution stale = contribution(observationId, 5L, T1, T1.minusSeconds(1), List.of(
                line(variantA, "9000", null, T1, VALID_UNTIL)));

        final ContributionEvent event = service.createContribution(
                stale, new ArrayList<>(List.of(selling)), new ArrayList<>());

        assertThat(event).isInstanceOf(ContributionFailedEvent.class);
        assertThat(stale.getStatus()).isEqualTo(ContributionStatus.FAILED);
        assertThat(stale.getHistories()).isEmpty();
        assertThat(stale.getProfits()).isEmpty();
        assertThat(selling.getMaxSellingPrice()).isEqualTo(money("6000"));
    }

    @Test
    void canReleaseProfitsOnlyForCompletedContributionThatHasNotBeenReleased() {
        final Contribution completed = contributionRoot(observationId(), 1L, T1, T1,
                ContributionStatus.COMPLETED, List.of(), List.of());
        final Contribution cancelled = contributionRoot(observationId(), 2L, T1, T1,
                ContributionStatus.CANCELLED, List.of(), List.of());

        assertThat(service.canReleaseProfits(completed)).isTrue();
        assertThat(service.canReleaseProfits(cancelled)).isFalse();

        completed.updateReleasedAt(NOW);
        assertThat(service.canReleaseProfits(completed)).isFalse();
    }

    @Test
    void releaseProfitsReturnsCurrentMarketResultAndCompletesContributionAtEvaluationTime() {
        final Contribution completed = contributionRoot(observationId(), 1L, T1, T1,
                ContributionStatus.COMPLETED, List.of(), List.of());
        final List<Opportunity> current = List.of(
                opportunity(MARKET, observationId(), variantA, "300000", null, T1, T1),
                opportunity(BUYING_MARKET, observationId(), variantA, null, "100000", T1, T1));

        final ContributionReleasedEvent released = service.releaseProfits(
                completed, List.of(variantA), current);

        assertThat(released.getContribution()).isSameAs(completed);
        assertThat(released.getProfits()).singleElement().satisfies(profit -> {
            assertThat(profit.getAmount().getAmount()).isEqualByComparingTo("200000.00");
            assertThat(profit.getCreatedAt()).isEqualTo(NOW);
        });
        assertThat(released.getCreatedAt()).isEqualTo(NOW);
        assertThat(completed.getReleasedAt()).isEqualTo(released.getCreatedAt());
    }

    @Test
    void releaseProfitsCanCompleteWithNoProfits() {
        final Contribution completed = contributionRoot(observationId(), 1L, T1, T1,
                ContributionStatus.COMPLETED, List.of(), List.of());

        final ContributionReleasedEvent released = service.releaseProfits(
                completed, List.of(variantA), List.of());

        assertThat(released.getProfits()).isEmpty();
        assertThat(released.getCreatedAt()).isEqualTo(NOW);
        assertThat(completed.getReleasedAt()).isEqualTo(NOW);
    }

    @Test
    void failedProfitCalculationDoesNotCompleteContribution() {
        final Contribution completed = contributionRoot(observationId(), 1L, T1, T1,
                ContributionStatus.COMPLETED, List.of(), List.of());
        final OpportunityDomainService failingCalculator = new OpportunityDomainServiceImpl() {
            @Override
            public ContributionReleasedEvent releaseProfits(
                    final Contribution contribution,
                    final List<ArticleVariant> variants,
                    final List<Opportunity> opportunities,
                    final Instant evaluatedAt) {
                throw new IllegalStateException("calculation failed");
            }
        };
        final ContributionDomainService failingService = new ContributionDomainServiceImpl(
                Clock.fixed(NOW, ZoneOffset.UTC), failingCalculator);

        assertThatThrownBy(() -> failingService.releaseProfits(
                completed, List.of(variantA), List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("calculation failed");
        assertThat(completed.getReleasedAt()).isNull();
    }

    @Test
    void mixedNewAndExistingOpportunitiesCreateTwoHistoriesAndRestoreIndependently() {
        final ObservationId previousObservationId = observationId();
        final ObservationId currentObservationId = observationId();

        final Opportunity shell = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(MARKET)
                .articleVariant(variantA)
                .build();

        final Opportunity existing = opportunity(
                MARKET,
                previousObservationId,
                variantB,
                "100",
                null,
                T0,
                T0);

        final List<Opportunity> opportunities =
                new ArrayList<>(List.of(shell, existing));

        final Contribution created = contribution(
                currentObservationId,
                2L,
                T1,
                T1,
                List.of(
                        line(variantA, "300", null, T1, VALID_UNTIL),
                        line(variantB, "150", null, T1, VALID_UNTIL)));

        service.createContribution(
                created,
                opportunities,
                new ArrayList<>());

        assertThat(created.getStatus())
                .isEqualTo(ContributionStatus.COMPLETED);
        assertThat(created.getHistories()).hasSize(2);

        assertThat(created.getHistories())
                .filteredOn(history ->
                        history.getOpportunityId().equals(shell.getId()))
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getContributionId())
                            .isEqualTo(created.getId());
                    assertThat(history.getObservationId()).isNull();
                    assertThat(history.isActive()).isFalse();
                    assertThat(history.getMaxSellingPrice()).isNull();
                });

        assertThat(created.getHistories())
                .filteredOn(history ->
                        history.getOpportunityId().equals(existing.getId()))
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getContributionId())
                            .isEqualTo(created.getId());
                    assertThat(history.getObservationId())
                            .isEqualTo(previousObservationId);
                    assertThat(history.getMaxSellingPrice())
                            .isEqualTo(money("100"));
                    assertThat(history.getIntegratedAt()).isEqualTo(T0);
                    assertThat(history.isActive()).isTrue();
                });

        assertThat(shell.getObservationId()).isEqualTo(currentObservationId);
        assertThat(shell.getMaxSellingPrice()).isEqualTo(money("300"));
        assertThat(shell.isActive()).isTrue();

        assertThat(existing.getObservationId()).isEqualTo(currentObservationId);
        assertThat(existing.getMaxSellingPrice()).isEqualTo(money("150"));
        assertThat(existing.isActive()).isTrue();

        final Contribution reconstructed = contributionRoot(
                currentObservationId,
                2L,
                T1,
                T1,
                ContributionStatus.COMPLETED,
                List.of(),
                created.getHistories());

        final ContributionEvent cancelled = service.cancelContribution(
                reconstructed,
                opportunities);

        assertThat(cancelled).isInstanceOf(ContributionCancelledEvent.class);
        assertThat(reconstructed.getStatus())
                .isEqualTo(ContributionStatus.CANCELLED);

        assertThat(shell.getObservationId()).isEqualTo(currentObservationId);
        assertThat(shell.getMaxSellingPrice()).isEqualTo(money("300"));
        assertThat(shell.getAuthorityAt()).isEqualTo(T1);
        assertThat(shell.getIntegratedAt()).isEqualTo(T1);
        assertThat(shell.getValidUntil()).isEqualTo(VALID_UNTIL);
        assertThat(shell.getInvalidatedAt()).isEqualTo(NOW);
        assertThat(shell.isActive()).isFalse();

        assertThat(existing.getObservationId()).isEqualTo(previousObservationId);
        assertThat(existing.getMaxSellingPrice()).isEqualTo(money("100"));
        assertThat(existing.getAuthorityAt()).isEqualTo(T0);
        assertThat(existing.getIntegratedAt()).isEqualTo(T0);
        assertThat(existing.getValidUntil()).isEqualTo(VALID_UNTIL);
        assertThat(existing.getInvalidatedAt()).isNull();
        assertThat(existing.isActive()).isTrue();
    }

    @Test
    void cancellingReactivatedOpportunityRestoresPreviousInvalidationTime() {
        final ObservationId previousObservationId = observationId();
        final ObservationId currentObservationId = observationId();

        final Opportunity existingInactive = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(MARKET)
                .articleVariant(variantA)
                .observationId(previousObservationId)
                .maxSellingPrice(money("100"))
                .authorityAt(T0)
                .integratedAt(T0)
                .validUntil(VALID_UNTIL)
                .invalidatedAt(T0)
                .build();

        final List<Opportunity> opportunities =
                new ArrayList<>(List.of(existingInactive));

        final Contribution created = contribution(
                currentObservationId,
                2L,
                T1,
                T1,
                List.of(
                        line(variantA, "150", null, T1, VALID_UNTIL)));

        service.createContribution(
                created,
                opportunities,
                new ArrayList<>());

        assertThat(created.getStatus())
                .isEqualTo(ContributionStatus.COMPLETED);

        assertThat(created.getHistories())
                .singleElement()
                .satisfies(history -> {
                    assertThat(history.getOpportunityId())
                            .isEqualTo(existingInactive.getId());
                    assertThat(history.getObservationId())
                            .isEqualTo(previousObservationId);
                    assertThat(history.isActive()).isFalse();
                    assertThat(history.getMaxSellingPrice())
                            .isEqualTo(money("100"));
                    assertThat(history.getAuthorityAt()).isEqualTo(T0);
                    assertThat(history.getIntegratedAt()).isEqualTo(T0);
                    assertThat(history.getCreatedAt()).isEqualTo(T0);
                });

        assertThat(existingInactive.getObservationId())
                .isEqualTo(currentObservationId);
        assertThat(existingInactive.getMaxSellingPrice())
                .isEqualTo(money("150"));
        assertThat(existingInactive.getInvalidatedAt()).isNull();
        assertThat(existingInactive.isActive()).isTrue();

        final Contribution reconstructed = contributionRoot(
                currentObservationId,
                2L,
                T1,
                T1,
                ContributionStatus.COMPLETED,
                List.of(),
                created.getHistories());

        service.cancelContribution(reconstructed, opportunities);

        assertThat(reconstructed.getStatus())
                .isEqualTo(ContributionStatus.CANCELLED);

        assertThat(existingInactive.getObservationId())
                .isEqualTo(previousObservationId);
        assertThat(existingInactive.getMaxSellingPrice())
                .isEqualTo(money("100"));
        assertThat(existingInactive.getAuthorityAt()).isEqualTo(T0);
        assertThat(existingInactive.getIntegratedAt()).isEqualTo(T0);
        assertThat(existingInactive.getValidUntil())
                .isEqualTo(VALID_UNTIL);
        assertThat(existingInactive.getInvalidatedAt()).isEqualTo(T0);
        assertThat(existingInactive.isActive()).isFalse();
    }

    private Contribution contribution(final ObservationId observationId,
                                      final long revision,
                                      final Instant authorityAt,
                                      final Instant integratedAt,
                                      final List<ContributionLine> lines) {
        return Contribution.builder()
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .observationId(observationId)
                .marketId(MARKET)
                .revision(revision)
                .authorityAt(authorityAt)
                .integratedAt(integratedAt)
                .validUntil(VALID_UNTIL)
                .lines(lines)
                .build();
    }

    private Contribution contributionRoot(final ObservationId observationId,
                                          final long revision,
                                          final Instant authorityAt,
                                          final Instant integratedAt,
                                          final ContributionStatus status,
                                          final List<ContributionLine> lines,
                                          final List<OpportunityHistory> histories) {
        return Contribution.builder()
                .id(contributionId())
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .observationId(observationId)
                .marketId(MARKET)
                .revision(revision)
                .authorityAt(authorityAt)
                .integratedAt(integratedAt)
                .validUntil(VALID_UNTIL)
                .lines(lines)
                .status(status)
                .createdAt(NOW)
                .histories(histories)
                .build();
    }

    private Opportunity opportunity(final ProductMarketId marketId,
                                    final ObservationId observationId,
                                    final ArticleVariant articleVariant,
                                    final String selling,
                                    final String buying,
                                    final Instant authorityAt,
                                    final Instant integratedAt) {
        return Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(marketId)
                .articleVariant(articleVariant)
                .observationId(observationId)
                .maxSellingPrice(money(selling))
                .minBuyingPrice(money(buying))
                .authorityAt(authorityAt)
                .integratedAt(integratedAt)
                .validUntil(VALID_UNTIL)
                .build();
    }

    private OpportunityHistory history(final ContributionId ownerId,
                                       final Opportunity opportunity,
                                       final ObservationId observationId,
                                       final boolean active,
                                       final String selling,
                                       final String buying,
                                       final Instant authorityAt,
                                       final Instant integratedAt,
                                       final Instant validUntil,
                                       final Instant createdAt) {
        final OpportunityHistory history = OpportunityHistory.builder()
                .opportunityId(opportunity.getId())
                .observationId(observationId)
                .marketId(opportunity.getMarketId())
                .articleVariant(opportunity.getArticleVariant())
                .active(active)
                .maxSellingPrice(money(selling))
                .minBuyingPrice(money(buying))
                .authorityAt(authorityAt)
                .integratedAt(integratedAt)
                .validUntil(validUntil)
                .createdAt(createdAt)
                .build();
        history.initialize(ownerId);
        return history;
    }

    private ContributionLine line(final ArticleVariant articleVariant,
                                  final String selling,
                                  final String buying,
                                  final Instant authorityAt,
                                  final Instant validUntil) {
        return ContributionLine.builder()
                .articleVariant(articleVariant)
                .sellingPrice(money(selling))
                .buyingPrice(money(buying))
                .authorityAt(authorityAt)
                .validUntil(validUntil)
                .build();
    }

    private static Money money(final String value) {
        return value == null ? null : new Money(new BigDecimal(value));
    }

    private static ObservationId observationId() {
        return new ObservationId(UUID.randomUUID());
    }

    private static ContributionId contributionId() {
        return new ContributionId(UUID.randomUUID());
    }
}
