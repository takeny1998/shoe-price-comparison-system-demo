package kr.system.reselling.shoes.service.product.domain.outbox.model.catalog;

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
public class CatalogOutboxMessage {

    private UUID id;
    private UUID flowId;
    private String type;
    private String payload;
    @Setter
    private OutboxStatus outboxStatus;
    private Instant createdAt;
    @Setter
    private Instant processedAt;
    private int version;
}
