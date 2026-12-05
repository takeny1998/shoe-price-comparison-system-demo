package demo.product.application;

import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductRepository;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;

public final class ResolutionMessageListenerImpl {
    private final ObservationRepository observations;
    private final ProductRepository products;
    private final ProductDataMapper mapper;
    private final ProductOutbox outbox;

    public ResolutionMessageListenerImpl(final ObservationRepository observations, final ProductRepository products,
                                         final ProductDataMapper mapper, final ProductOutbox outbox) {
        this.observations = observations;
        this.products = products;
        this.mapper = mapper;
        this.outbox = outbox;
    }

    public void onReintegrationRequest(final ReintegrationRequest request) {
        final Product product = products.findById(request.productId()).orElseThrow();
        if (!product.isCurrent(request.observationId())) {
            return;
        }
        final Observation observation = observations.findById(request.observationId()).orElseThrow();
        if (observation.updateCatalogEntry(request.catalogEntryId())) {
            observations.save(observation);
            outbox.saveIntegrationRequest(mapper.toIntegrationRequest(request, product, observation));
        }
    }
}
