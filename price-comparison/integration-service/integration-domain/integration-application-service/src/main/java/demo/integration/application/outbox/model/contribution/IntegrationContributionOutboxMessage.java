package demo.integration.application.outbox.model.contribution;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationContributionOutboxMessage(UUID messageId, ContributionSaga saga, String type, Payload payload) {
    public static final String INTEGRATION_SAGA_NAME = "IntegrationPublicationSaga";

    public IntegrationContributionOutboxMessage withSaga(final ContributionSaga current) {
        return new IntegrationContributionOutboxMessage(messageId, current, type, payload);
    }

    public sealed interface Payload permits Contribution, Cancellation {}

    @Builder
    public record Contribution(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        long revision, ProductMarketId market, CatalogEntryId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    public record Cancellation(IntegrationId integrationId) implements Payload {}
}
