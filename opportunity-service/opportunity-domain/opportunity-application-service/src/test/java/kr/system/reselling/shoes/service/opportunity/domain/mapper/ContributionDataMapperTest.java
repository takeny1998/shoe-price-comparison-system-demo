package kr.system.reselling.shoes.service.opportunity.domain.mapper;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ContributionDataMapperTest {

    private final ContributionDataMapper mapper = new ContributionDataMapper();

    @Test
    void mapsRevisionAndIntegrationTimesFromContributionRequest() {
        final Instant observedAt = Instant.parse("2026-09-01T10:00:00Z");
        final Instant integratedAt = Instant.parse("2026-09-01T10:01:00Z");
        final ContributionRequest request = ContributionRequest.builder()
                .sagaId(UUID.randomUUID())
                .integrationId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .revision(9L)
                .marketCode("KREAM")
                .marketProductCode("P-1")
                .observedAt(observedAt)
                .integratedAt(integratedAt)
                .validUntil(Instant.parse("2026-09-01T13:00:00Z"))
                .lines(List.of())
                .createdAt(Instant.parse("2026-09-01T10:01:10Z"))
                .build();

        final Contribution contribution = mapper.toContribution(request);

        assertThat(contribution.getRevision()).isEqualTo(9L);
        assertThat(contribution.getAuthorityAt()).isEqualTo(observedAt);
        assertThat(contribution.getIntegratedAt()).isEqualTo(integratedAt);
    }

}
