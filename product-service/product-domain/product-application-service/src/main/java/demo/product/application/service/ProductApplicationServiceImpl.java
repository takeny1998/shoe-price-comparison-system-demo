package demo.product.application.service;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.model.ObservationView;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductCatalogLookup;
import demo.product.application.ports.output.repository.ProductCommitPort;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.ObservationCreatedEvent;
import demo.product.domain.service.ProductDomainService;

import java.util.Optional;
import java.util.UUID;

public final class ProductApplicationServiceImpl implements ProductApplicationService {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final ProductCommitPort commits;
    private final ProductCatalogLookup catalog;
    private final ProductDomainService domain;
    private final ProductApplicationMapper mapper;

    public ProductApplicationServiceImpl(ProductRepository products, ObservationRepository observations,
                                         ProductCommitPort commits, ProductCatalogLookup catalog,
                                         ProductDomainService domain, ProductApplicationMapper mapper) {
        this.products = products;
        this.observations = observations;
        this.commits = commits;
        this.catalog = catalog;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public ObservationView observe(Observe input) {
        Optional<Observation> existing = observations.byEvent(input.eventId());
        if (existing.isPresent()) {
            return view(existing.get());
        }
        ProductMarketId market = new ProductMarketId(input.marketCode(), input.marketProductCode());
        TradeType tradeType = input.tradeType().equals("BUY") ? TradeType.BUYING : TradeType.SELLING;
        Product product = products.byMarket(market).orElseGet(() -> Product.initialize(market, tradeType));
        BindingText binding = new BindingText(input.bindingText());
        CatalogEntryId entryId = catalog.resolve(binding.value()).map(CatalogEntryId::new).orElse(null);
        Observation current = product.currentObservationId() == null ? null
                : observations.byId(product.currentObservationId()).orElseThrow();
        ObservationCreatedEvent event = domain.acceptCollection(product, current, mapper.toObservation(product, input), entryId, tradeType);
        Product updated = event.product();
        Observation observation = event.observation();
        Optional<StartIntegration> outbound = updated.isCurrent(observation.id()) && observation.inStock() && observation.catalogEntryId() != null
                ? Optional.of(mapper.toStart(observation, updated)) : Optional.<StartIntegration>empty();
        commits.commitObservation(input.eventId(), updated, observation, binding, outbound);
        return mapper.toView(observation, updated, binding);
    }

    @Override
    public Optional<ObservationView> interpretation(UUID id) {
        return observations.byId(new ObservationId(id)).map(this::view);
    }

    @Override
    public Optional<ObservationView> current(String marketCode, String marketProductCode) {
        return products.byMarket(new ProductMarketId(marketCode, marketProductCode))
                .flatMap(product -> observations.byId(product.currentObservationId())
                        .map(observed -> mapper.toView(observed, product, products.bindingText(product.id()))));
    }

    private ObservationView view(Observation observation) {
        Product product = products.byId(observation.productId()).orElseThrow();
        return mapper.toView(observation, product, products.bindingText(product.id()));
    }
}
