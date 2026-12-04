package kr.system.reselling.shoes.service.integration.domain.entity;

import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationPublicationLifecycleTest {

    @Test
    void contributionPrecedesProductApprovalInTheForwardFlow() {
        final Integration integration = integration(IntegrationStatus.PENDING);

        integration.contribute();
        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.CONTRIBUTED);

        integration.approve();
        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.APPROVED);
    }

    @Test
    void startsCompensationFromContributionAndCancels() {
        final Integration integration = integration(IntegrationStatus.CONTRIBUTED);
        final List<String> failures = List.of("Contribution failed");

        integration.initCancellation(failures);
        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.CANCELLING);

        integration.cancel(List.of());
        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.CANCELLED);
        assertThat(integration.getFailureMessages()).containsExactlyElementsOf(failures);
    }

    private Integration integration(final IntegrationStatus status) {
        return Integration.builder()
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .observedAt(Instant.parse("2026-08-15T23:00:00Z"))
                .trackingId(new TrackingId(UUID.randomUUID()))
                .validUntil(Instant.parse("2026-08-16T01:00:00Z"))
                .id(new IntegrationId(UUID.randomUUID()))
                .observationId(new ObservationId(UUID.randomUUID()))
                .tradeType(TradeType.BUYING)
                .status(status)
                .createdAt(Instant.parse("2026-08-16T00:00:00Z"))
                .failureMessages(new ArrayList<>())
                .build();
    }
}
