package kr.system.reselling.shoes.service.product.domain.outbox.model.collection;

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
public class CollectionOutboxMessage {

    private UUID id;

    private UUID flowId;

    private Instant createdAt;

    @Setter
    private Instant processedAt;

    private String type;

    private String payload;

    @Setter
    private OutboxStatus outboxStatus;

    private int version;
}
