package demo.product.application;

import demo.product.application.exception.ProductApplicationException;
import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.ObservationId;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Optional;
import java.util.Set;

@RequiredArgsConstructor
public final class ProductApplicationServiceImpl implements ProductApplicationService {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final ProductDomainService domain;
    private final ProductDataMapper mapper;
    private final Validator validator;
    private final ProductTransaction transaction;

    @Override
    public CollectionReceipt collect(final CollectionCommand command) {
        final Set<ConstraintViolation<CollectionCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return transaction.execute(() -> {
            final Optional<Observation> repeated = observations.findById(command.observationId());
            if (repeated.isPresent()) {
                return mapper.toCollectionReceipt(repeated.get());
            }
            final Product product = products.findByMarket(command.market(), command.tradeType())
                    .orElseGet(() -> {
                        final Product created = mapper.toProduct(command);
                        created.initialize();
                        return created;
                    });
            final Optional<Observation> current = product.currentObservationId().map(id ->
                    observations.findById(id).orElseThrow(() -> new ProductApplicationException("현재 관측을 저장소에서 찾을 수 없습니다. ID=" + id)));
            final Observation created = domain.acceptCollection(product, mapper.toObservation(command, product.productId()), current)
                    .observation();
            observations.save(created);
            products.save(product);
            return mapper.toCollectionReceipt(created);
        });
    }

    @Override
    public Optional<ObservationFindResult> findObservation(final ObservationId id) {
        return observations.findById(id).map(mapper::toObservationResult);
    }
}
