package demo.product.messaging;

import demo.common.messaging.MemoryOutbox;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.output.ProductOutbox;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MemoryProductOutbox implements ProductOutbox {
    private final MemoryOutbox outbox;
    private final Map<ApprovalKey, MessageEnvelope<ProductMessages.ApprovalResponse>> approvals = new HashMap<>();
    private final Map<UUID, MessageEnvelope<ProductMessages.ProfitCalculationResponse>> calculations = new HashMap<>();

    public MemoryProductOutbox(final MemoryOutbox outbox) {
        this.outbox = outbox;
    }

    @Override
    public void saveIntegrationRequest(final IntegrationRequest request) {
        final var payload = new ProductMessages.IntegrationCreation(request.productId().value(),
                request.observationId().value(), request.revision(), request.catalogEntryId().value(),
                request.market().marketCode(), request.market().marketProductCode(), request.tradeType().name(),
                request.price().amount(), request.observedAt(), request.integratedAt(), request.validUntil());
        outbox.append(new MessageEnvelope<>(UUID.randomUUID(), request.flowId(), null, payload));
    }

    @Override
    public boolean hasApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final var response = approvals.get(new ApprovalKey(sagaId, cancellation));
        if (response == null) {
            return false;
        }
        outbox.append(response);
        return true;
    }

    @Override
    public void saveApprovalResponse(final ApprovalResponse response) {
        final var payload = new ProductMessages.ApprovalResponse(response.integrationId().value(),
                response.status().name(), response.cancellation(), response.failures());
        final var message = new MessageEnvelope<>(UUID.randomUUID(), response.flowId(), response.sagaId(), payload);
        approvals.put(new ApprovalKey(response.sagaId(), response.cancellation()), message);
        outbox.append(message);
    }

    @Override
    public boolean hasProfitResponse(final UUID sagaId) {
        final var response = calculations.get(sagaId);
        if (response == null) {
            return false;
        }
        outbox.append(response);
        return true;
    }

    @Override
    public void saveProfitResponse(final ProfitResponse response) {
        final var payload = new ProductMessages.ProfitCalculationResponse(response.profitId(), response.memberId().value(),
                response.profit() == null ? null : response.profit().amount(), response.failures());
        final var message = new MessageEnvelope<>(UUID.randomUUID(), response.flowId(), response.sagaId(), payload);
        calculations.put(response.sagaId(), message);
        outbox.append(message);
    }

    private record ApprovalKey(UUID sagaId, boolean cancellation) {}
}
