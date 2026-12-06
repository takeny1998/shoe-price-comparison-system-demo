package demo.product.dataaccess;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.ports.output.repository.IntegrationApprovalRepository;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class MemoryProductAccess implements ProductRepository, ObservationRepository, IntegrationApprovalRepository,
        IntegrationOutboxRepository, MemberOutboxRepository, ProductOutboxDispatchRepository, ProductTransaction {
    private final ProductDataAccessMapper productMapper = new ProductDataAccessMapper();
    private final ObservationDataAccessMapper observationMapper = new ObservationDataAccessMapper();
    private State state = new State();

    @Override
    public synchronized <T> T execute(final Supplier<T> operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            final T result = operation.get();
            committed = true;
            return result;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    @Override
    public synchronized Optional<Product> findById(final ProductId id) {
        return Optional.ofNullable(state.products().get(id)).map(productMapper::toDomain);
    }

    @Override
    public synchronized Optional<Product> findByMarket(final ProductMarketId market, final TradeType tradeType) {
        return state.products().values().stream()
                .filter(snapshot -> snapshot.market().equals(market) && snapshot.tradeType() == tradeType)
                .findFirst()
                .map(productMapper::toDomain);
    }

    @Override
    public synchronized void save(final Product product) {
        state.products().put(product.id(), productMapper.toSnapshot(product));
    }

    @Override
    public synchronized Optional<Observation> findById(final ObservationId id) {
        return Optional.ofNullable(state.observations().get(id)).map(observationMapper::toDomain);
    }

    @Override
    public synchronized void save(final Observation observation) {
        state.observations().put(observation.id(), observationMapper.toSnapshot(observation));
    }

    @Override
    public synchronized Optional<IntegrationApproval> findByIntegrationId(final IntegrationId id) {
        return Optional.ofNullable(state.approvals().get(id)).map(IntegrationApprovalSnapshot::toDomain);
    }

    @Override
    public synchronized void save(final IntegrationApproval approval) {
        state.approvals().put(approval.integrationId(), IntegrationApprovalSnapshot.from(approval));
    }

    @Override
    public synchronized void saveIntegrationRequest(final IntegrationRequest request) {
        queue(new Transmission(UUID.randomUUID(), request.flowId(), Optional.empty(), request));
    }

    @Override
    public synchronized Optional<Transmission> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        return Optional.ofNullable(state.approvalResponses().get(new ApprovalKey(sagaId, cancellation)));
    }

    @Override
    public synchronized void saveApprovalResponse(final ApprovalResponse response) {
        final Transmission transmission = new Transmission(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
        state.approvalResponses().put(new ApprovalKey(response.sagaId(), response.cancellation()), transmission);
        queue(transmission);
    }

    @Override
    public synchronized Optional<Transmission> findProfitResponse(final UUID sagaId) {
        return Optional.ofNullable(state.profitResponses().get(sagaId));
    }

    @Override
    public synchronized void saveProfitResponse(final ProfitResponse response) {
        final Transmission transmission = new Transmission(UUID.randomUUID(), response.flowId(), Optional.of(response.sagaId()), response);
        state.profitResponses().put(response.sagaId(), transmission);
        queue(transmission);
    }

    @Override
    public synchronized void queue(final Transmission transmission) {
        state.pending().put(transmission.messageId(), transmission);
    }

    @Override
    public synchronized List<Transmission> pending() {
        return List.copyOf(state.pending().values());
    }

    @Override
    public synchronized void markPublished(final UUID messageId) {
        state.pending().remove(messageId);
    }

    private record ApprovalKey(UUID sagaId, boolean cancellation) {}

    private record State(Map<ProductId, ProductSnapshot> products, Map<ObservationId, ObservationSnapshot> observations,
                         Map<IntegrationId, IntegrationApprovalSnapshot> approvals, Map<UUID, Transmission> pending,
                         Map<ApprovalKey, Transmission> approvalResponses, Map<UUID, Transmission> profitResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new LinkedHashMap<>(), new HashMap<>(), new HashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(products), new HashMap<>(observations), new HashMap<>(approvals),
                    new LinkedHashMap<>(pending), new HashMap<>(approvalResponses), new HashMap<>(profitResponses));
        }
    }
}
