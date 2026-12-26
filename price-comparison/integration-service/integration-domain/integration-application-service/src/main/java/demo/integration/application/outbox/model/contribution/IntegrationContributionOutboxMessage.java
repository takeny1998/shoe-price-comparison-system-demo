package demo.integration.application.outbox.model.contribution;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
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
    public record Contribution(ReplacementId integrationId, ProductId productId, CollectionId observationId,
                        long revision, String marketCode, ItemId entry, Optional<Money> sellingPrice,
                        Optional<Money> buyingPrice, Instant observedAt, Instant integratedAt, Instant validUntil) implements Payload {}

    public record Cancellation(ReplacementId integrationId) implements Payload {}
}
