package demo.product.application.mapper;

import demo.common.domain.valueobject.ProductId;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.ObservationFindResult;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;

public final class ProductDataMapper {
    public Product.Draft toProduct(final CollectionCommand command) {
        return new Product.Draft(command.market(), command.tradeType());
    }

    public Observation.Draft toObservation(final CollectionCommand command, final ProductId productId) {
        return new Observation.Draft(command.observationId(), productId, command.price(), command.observedAt(), command.validUntil());
    }

    public ObservationFindResult toObservationResult(final Observation observation) {
        return new ObservationFindResult(observation.productId(), observation.id(), observation.observedPrice(),
                observation.observedAt(), observation.validUntil(), observation.revision(), observation.catalogEntryId());
    }

    public IntegrationRequest toIntegrationRequest(final ReintegrationRequest request, final Product product,
                                                   final Observation observation) {
        return new IntegrationRequest(request.flowId(), product.id(), observation.id(),
                observation.revision(), request.catalogEntryId(), product.market(), product.tradeType(),
                observation.observedPrice(), observation.observedAt(), request.changedAt(), observation.validUntil());
    }
}
