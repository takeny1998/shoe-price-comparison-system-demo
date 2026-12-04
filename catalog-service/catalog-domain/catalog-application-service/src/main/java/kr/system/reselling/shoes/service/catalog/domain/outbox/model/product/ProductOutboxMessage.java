package kr.system.reselling.shoes.service.catalog.domain.outbox.model.product;

import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class ProductOutboxMessage {

    private UUID id;

    private UUID flowId;

    private String type;

    private UUID resolutionId;

    private String payload;

    @Setter
    private OutboxStatus outboxStatus;

    private Instant createdAt;

    @Setter
    private @Nullable Instant processedAt;

    private int version;
}
