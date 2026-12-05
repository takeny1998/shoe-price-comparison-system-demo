package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.product.application.ports.input.ProductInputPort.ApprovalView;
import demo.product.application.ports.input.ProductInputPort.QuoteView;
import demo.product.application.ports.output.message.ProductOutbox;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductCommitPort;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ApprovalSnapshot;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ObservationSnapshot;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ProductSnapshot;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.ProductId;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public final class MemoryProductRepository implements ProductRepository, ObservationRepository, ProductCommitPort, ProductOutbox {
    private record QuoteKey(UUID profitId, UUID memberId) {}
    private record ApprovalReceipt(ApprovalSnapshot approval, UUID sagaId, List<String> reasons) {}

    private record State(Map<UUID, ProductSnapshot> products, Map<ProductMarketId, UUID> markets,
                         Map<UUID, ObservationSnapshot> observations, Map<UUID, UUID> events,
                         Set<UUID> reinterpreted, Map<UUID, ApprovalReceipt> approvals,
                         Map<QuoteKey, QuoteView> quotes, List<Payload> outbox) {}

    private final ProductDataAccessMapper mapper;
    private State state = new State(Map.of(), Map.of(), Map.of(), Map.of(), Set.of(), Map.of(), Map.of(), List.of());

    public MemoryProductRepository(ProductDataAccessMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Product> byMarket(ProductMarketId market) {
        return Optional.ofNullable(state.markets().get(market)).flatMap(id -> byId(new ProductId(id)));
    }

    @Override
    public Optional<Product> byId(ProductId id) {
        return Optional.ofNullable(state.products().get(id.value())).map(mapper::toDomain);
    }

    @Override
    public BindingText bindingText(ProductId id) {
        return new BindingText(state.products().get(id.value()).bindingText());
    }

    @Override
    public List<Product> byBinding(BindingText text) {
        return state.products().values().stream().filter(product -> product.bindingText().equals(text.value()))
                .map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Observation> byId(ObservationId id) {
        return Optional.ofNullable(state.observations().get(id.value())).map(mapper::toDomain);
    }

    @Override
    public Optional<Observation> byEvent(UUID eventId) {
        return Optional.ofNullable(state.events().get(eventId)).flatMap(id -> byId(new ObservationId(id)));
    }

    @Override
    public boolean reinterpreted(UUID eventId) {
        return state.reinterpreted().contains(eventId);
    }

    @Override
    public void commitObservation(UUID eventId, Product product, Observation observation, BindingText binding,
                                  Optional<StartIntegration> obligation) {
        var products = new LinkedHashMap<>(state.products());
        var markets = new LinkedHashMap<>(state.markets());
        var observations = new LinkedHashMap<>(state.observations());
        var events = new LinkedHashMap<>(state.events());
        var outbox = new ArrayList<>(state.outbox());
        products.put(product.id().value(), mapper.toSnapshot(product, binding.value()));
        markets.put(product.marketId(), product.id().value());
        observations.put(observation.id().value(), mapper.toSnapshot(observation));
        events.put(eventId, observation.id().value());
        obligation.ifPresent(outbox::add);
        state = new State(Map.copyOf(products), Map.copyOf(markets), Map.copyOf(observations), Map.copyOf(events),
                state.reinterpreted(), state.approvals(), state.quotes(), List.copyOf(outbox));
    }

    @Override
    public void commitInterpretations(UUID eventId, List<Observation> changes, List<StartIntegration> obligations) {
        var observations = new LinkedHashMap<>(state.observations());
        changes.forEach(row -> observations.put(row.id().value(), mapper.toSnapshot(row)));
        var interpreted = new HashSet<>(state.reinterpreted());
        interpreted.add(eventId);
        var outbox = new ArrayList<>(state.outbox());
        outbox.addAll(obligations);
        state = new State(state.products(), state.markets(), Map.copyOf(observations), state.events(),
                Set.copyOf(interpreted), state.approvals(), state.quotes(), List.copyOf(outbox));
    }

    @Override
    public Optional<ApprovalView> approval(UUID integrationId) {
        return Optional.ofNullable(state.approvals().get(integrationId)).map(receipt -> {
            var restored = mapper.toDomain(receipt.approval());
            return new ApprovalView(restored.id().value(), receipt.sagaId(), restored.integrationId().value(),
                    restored.status().name(), receipt.reasons());
        });
    }

    @Override
    public void commitApproval(IntegrationApproval approval, ApprovalView response) {
        var approvals = new LinkedHashMap<>(state.approvals());
        approvals.put(response.integrationId(), new ApprovalReceipt(mapper.toSnapshot(approval), response.sagaId(),
                List.copyOf(response.reasons())));
        var outbox = new ArrayList<>(state.outbox());
        outbox.add(new ApprovalResponse(response));
        state = new State(state.products(), state.markets(), state.observations(), state.events(), state.reinterpreted(),
                Map.copyOf(approvals), state.quotes(), List.copyOf(outbox));
    }

    @Override
    public Optional<QuoteView> quote(UUID profitId, UUID memberId) {
        return Optional.ofNullable(state.quotes().get(new QuoteKey(profitId, memberId)));
    }

    @Override
    public void commitQuote(QuoteView response) {
        var quotes = new LinkedHashMap<>(state.quotes());
        quotes.put(new QuoteKey(response.profitId(), response.memberId()), response);
        var outbox = new ArrayList<>(state.outbox());
        outbox.add(new QuoteResponse(response));
        state = new State(state.products(), state.markets(), state.observations(), state.events(), state.reinterpreted(),
                state.approvals(), Map.copyOf(quotes), List.copyOf(outbox));
    }

    @Override
    public <T extends Payload> Optional<T> next(Class<T> type, Predicate<T> filter) {
        return state.outbox().stream().filter(type::isInstance).map(type::cast).filter(filter).findFirst();
    }

    @Override
    public void delivered(Payload payload) {
        var outbox = new ArrayList<>(state.outbox());
        outbox.remove(payload);
        state = new State(state.products(), state.markets(), state.observations(), state.events(), state.reinterpreted(),
                state.approvals(), state.quotes(), List.copyOf(outbox));
    }
}
