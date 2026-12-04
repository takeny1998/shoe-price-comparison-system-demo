package kr.system.reselling.shoes.service.opportunity.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ContributionTest {

    @Test
    void initializesIdentityAndCreationTime() {
        final Instant createdAt = Instant.parse("2026-08-18T00:00:00Z");
        final Contribution contribution = Contribution.builder()
                .authorityAt(createdAt.minusSeconds(60))
                .integratedAt(createdAt.minusSeconds(1))
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .observationId(new ObservationId(UUID.randomUUID()))
                .validUntil(createdAt.plusSeconds(3600))
                .lines(List.of())
                .build();

        contribution.initialize(createdAt);

        assertThat(contribution.getId()).isNotNull();
        assertThat(contribution.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void snapshotsHistoriesAndStoresReleaseTime() {
        final Contribution contribution = Contribution.builder()
                .authorityAt(Instant.parse("2026-08-18T00:00:00Z"))
                .integratedAt(Instant.parse("2026-08-18T00:00:00Z").plusSeconds(1))
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .observationId(new ObservationId(UUID.randomUUID()))
                .validUntil(Instant.parse("2026-08-18T00:00:00Z").plusSeconds(3600))
                .build();
        final OpportunityHistory history = OpportunityHistory.builder()
                .articleVariant(new ArticleVariant(UUID.randomUUID(), UUID.randomUUID()))
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .opportunityId(new OpportunityId(UUID.randomUUID()))
                .build();
        final List<OpportunityHistory> histories = new ArrayList<>(List.of(history));
        final Instant releasedAt = Instant.parse("2026-08-18T00:01:00Z");

        contribution.bindHistories(histories);
        contribution.updateReleasedAt(releasedAt);
        histories.clear();

        assertThat(contribution.getHistories()).containsExactly(history);
        assertThat(contribution.getReleasedAt()).isEqualTo(releasedAt);
    }

}
