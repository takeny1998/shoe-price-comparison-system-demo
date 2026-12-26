package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

@Builder
public record UpdateEntity(UpdateId id, ReplacementId replacementId, ProductId productId, String marketCode,
                           long revision, Instant collectedAt, Instant validUntil, UpdateItemEmbeddable item,
                           List<ItemHistoryEntity> histories, List<String> failureMessages, Instant createdAt,
                           @Nullable Instant confirmedAt, UpdateStatus status) {
    public UpdateEntity {
        histories = List.copyOf(histories);
        failureMessages = List.copyOf(failureMessages);
    }
}
