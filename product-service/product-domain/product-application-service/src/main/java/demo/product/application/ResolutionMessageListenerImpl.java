package demo.product.application;

import demo.product.application.exception.ProductApplicationException;
import demo.product.domain.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;

import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductIntegrationOutbox;
import demo.product.application.ports.output.ProductTransaction;
import demo.product.application.ports.output.ProductRepository;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;

@RequiredArgsConstructor
public final class ResolutionMessageListenerImpl {
    private final ObservationRepository observations;
    private final ProductRepository products;
    private final ProductDataMapper mapper;
    private final ProductIntegrationOutbox outbox;
    private final ProductTransaction transaction;

    public void onReintegrationRequest(final ReintegrationRequest request) {
        transaction.execute(() -> {
            final Product product = products.findById(request.productId()).orElseThrow(
                    () -> new ProductNotFoundException("재해석 대상 상품을 찾을 수 없습니다. ID=" + request.productId()));
            if (!product.isCurrent(request.observationId())) {
                return;
            }
            final Observation observation = observations.findById(request.observationId()).orElseThrow(
                    () -> new ProductApplicationException("상품의 현재 관측을 찾을 수 없습니다. ID=" + request.observationId()));
            if (observation.updateCatalogEntry(request.catalogEntryId())) {
                observations.save(observation);
                outbox.saveIntegrationRequest(mapper.toIntegrationRequest(request, product, observation));
            }
        });
    }
}
