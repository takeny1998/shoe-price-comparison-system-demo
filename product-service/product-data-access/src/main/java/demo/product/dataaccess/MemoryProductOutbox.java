package demo.product.dataaccess;

import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductOutbox.Transmission;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryProductOutbox implements ProductOutbox {
    private final Map<UUID, Transmission> pending = new LinkedHashMap<>();
    private final Map<ApprovalKey, Transmission> approvals = new HashMap<>();
    private final Map<UUID, Transmission> calculations = new HashMap<>();

    @Override
    public void saveIntegrationRequest(final IntegrationRequest request) {
        queue(new Transmission(UUID.randomUUID(), request.flowId(), Optional.empty(), request));
    }

    @Override
    public Optional<Transmission> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        return Optional.ofNullable(approvals.get(new ApprovalKey(sagaId, cancellation)));
    }

    @Override
    public void saveApprovalResponse(final ApprovalResponse response) {
        final Transmission transmission = new Transmission(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
        approvals.put(new ApprovalKey(response.sagaId(), response.cancellation()), transmission);
        queue(transmission);
    }

    @Override
    public Optional<Transmission> findProfitResponse(final UUID sagaId) {
        return Optional.ofNullable(calculations.get(sagaId));
    }

    @Override
    public void saveProfitResponse(final ProfitResponse response) {
        final Transmission transmission = new Transmission(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
        calculations.put(response.sagaId(), transmission);
        queue(transmission);
    }

    @Override
    public void queue(final Transmission transmission) {
        pending.put(transmission.messageId(), transmission);
    }

    @Override
    public List<Transmission> pending() {
        return List.copyOf(pending.values());
    }

    @Override
    public void markPublished(final UUID messageId) {
        pending.remove(messageId);
    }

    private record ApprovalKey(UUID sagaId, boolean cancellation) {}
}
