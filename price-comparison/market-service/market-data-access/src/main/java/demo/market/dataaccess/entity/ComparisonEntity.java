package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.market.domain.valueobject.ComparisonId;
import demo.market.domain.valueobject.ComparisonStatus;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

@Builder
public record ComparisonEntity(
        ComparisonId id,
        UpdateId updateId,
        List<ItemId> itemIds,
        Instant createdAt,
        ComparisonStatus status,
        List<ProfitEntity> profits,
        List<String> failureMessages) {}
