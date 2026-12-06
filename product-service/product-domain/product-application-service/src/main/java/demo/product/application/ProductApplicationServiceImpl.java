package demo.product.application;

import demo.common.domain.ObservationId;
import lombok.RequiredArgsConstructor;

import demo.common.domain.ObservationId;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.ProductApplicationService;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductRepository;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import java.util.Optional;

@RequiredArgsConstructor
public final class ProductApplicationServiceImpl implements ProductApplicationService {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final ProductDomainService domain;
    private final ProductDataMapper mapper;

    @Override
    public CollectionReceipt collect(final CollectionCommand command) {
        final Optional<Observation> repeated = observations.findById(command.observationId());
        if (repeated.isPresent()) {
            return new CollectionReceipt(repeated.get().productId(), repeated.get().id());
        }
        final Product product = products.findByMarket(command.market(), command.tradeType())
                .orElseGet(() -> Product.initialize(command.market(), command.tradeType()));
        final ObservationId currentId = product.currentObservationId();
        final Observation current = currentId == null ? null : observations.findById(currentId).orElseThrow();
        final Observation created = domain.acceptCollection(product, current, command.observationId(),
                command.price(), command.observedAt(), command.validUntil());
        observations.save(created);
        products.save(product);
        return new CollectionReceipt(product.id(), created.id());
    }

    @Override
    public Optional<ObservationResult> findObservation(final ObservationId id) {
        return observations.findById(id).map(mapper::toObservationResult);
    }
}
