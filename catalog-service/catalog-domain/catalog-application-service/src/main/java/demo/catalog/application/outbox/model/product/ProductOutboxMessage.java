package demo.catalog.application.outbox.model.product;

import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductOutboxMessage(UUID messageId, UUID flowId, String type, InterpretationPayload payload) {
    public static final String PRODUCT_REINTEGRATION_FLOW_NAME = "ProductReintegrationFlow";
}
