package demo.opportunity.application.ports.input;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface OpportunityMessageListener {
    record ContributionRequest(UUID sagaId, UUID integrationId, UUID observationId, long revision, String marketCode,
                               String marketProductCode, UUID entryId, BigDecimal sellingPrice, BigDecimal buyingPrice,
                               Instant observedAt, Instant integratedAt, Instant validUntil) {}
    record RoundRequest(UUID sagaId, UUID integrationId) {}

    enum ReleaseResult { COMMITTED, ALREADY_RELEASED, RETRY, UNAVAILABLE }

    void contribute(ContributionRequest request);
    void cancel(RoundRequest request);
    ReleaseResult releaseProfits(RoundRequest request);
}
