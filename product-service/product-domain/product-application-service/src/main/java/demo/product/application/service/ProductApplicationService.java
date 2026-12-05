package demo.product.application.service;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.ports.input.ProductInputPort;
import demo.product.application.ports.input.ProductReadInputPort;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductCatalogLookup;
import demo.product.application.ports.output.repository.ProductCommitPort;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.service.ProductDomainService;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

public final class ProductApplicationService implements ProductInputPort, ProductReadInputPort {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final ProductCommitPort commits;
    private final ProductCatalogLookup catalog;
    private final ProductDomainService domain;
    private final ProductApplicationMapper mapper;

    public ProductApplicationService(ProductRepository products, ObservationRepository observations,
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
        var existing = observations.byEvent(input.eventId());
        if (existing.isPresent()) {
            return view(existing.get());
        }
        var market = new ProductMarketId(input.marketCode(), input.marketProductCode());
        var product = products.byMarket(market).orElseGet(() -> Product.initialize(market, input.tradeType().equals("BUY") ? TradeType.BUYING : TradeType.SELLING));
        if ((product.tradeType() == TradeType.BUYING) != input.tradeType().equals("BUY")) {
            throw new IllegalArgumentException("기존 시장 상품의 거래 방향이 다릅니다.");
        }
        var binding = new BindingText(input.bindingText());
        var entryId = catalog.resolve(binding.value()).map(CatalogEntryId::new).orElse(null);
        var current = product.currentObservationId() == null ? null
                : observations.byId(product.currentObservationId()).orElseThrow();
        var event = domain.acceptCollection(product, current, mapper.toObservation(product, input), entryId);
        var updated = event.product();
        var observation = event.observation();
        var outbound = updated.isCurrent(observation.id()) && observation.inStock() && observation.catalogEntryId() != null
                ? Optional.of(mapper.toStart(observation, updated)) : Optional.<StartIntegration>empty();
        commits.commitObservation(input.eventId(), updated, observation, binding, outbound);
        return mapper.toView(observation, updated, binding);
    }

    @Override
    public void reinterpret(Reinterpret input) {
        if (observations.reinterpreted(input.eventId())) {
            return;
        }
        var binding = new BindingText(input.bindingText());
        var target = new CatalogEntryId(input.targetId());
        var changes = new ArrayList<Observation>();
        var obligations = new ArrayList<StartIntegration>();
        for (var product : products.byBinding(binding)) {
            var current = observations.byId(product.currentObservationId()).orElseThrow();
            var updated = current.updateArticleVariants(target);
            if (current != updated) {
                changes.add(updated);
                if (updated.revision() != current.revision()) {
                    obligations.add(mapper.toStart(updated, product));
                }
            }
        }
        commits.commitInterpretations(input.eventId(), changes, obligations);
    }

    @Override
    public ApprovalView approve(Approve input) {
        var previous = commits.approval(input.integrationId());
        if (previous.isPresent()) {
            var result = previous.get();
            if (!result.sagaId().equals(input.sagaId())) {
                throw new IllegalArgumentException("이미 다른 상관 식별자로 승인 요청을 처리했습니다.");
            }
            return result;
        }
        var market = new ProductMarketId(input.marketCode(), input.marketProductCode());
        var id = new ObservationId(input.observationId());
        var product = products.byMarket(market).orElse(null);
        var observed = observations.byId(id).filter(row -> product != null && row.productId().equals(product.id()))
                .orElse(null);
        var result = domain.acceptIntegration(product, observed, id, input.revision(), market,
                new IntegrationId(input.integrationId()), input.integratedAt());
        var response = mapper.toApproval(input.sagaId(), result);
        commits.commitApproval(result.approval(), response);
        return response;
    }

    @Override
    public QuoteView quote(Quote input) {
        var previous = commits.quote(input.profitId(), input.memberId());
        if (previous.isPresent()) {
            return previous.get();
        }
        var amount = domain.calculateProfit(new Money(input.buy()), new Money(input.sell()), input.gradeLevel());
        var response = mapper.toQuote(input, amount);
        commits.commitQuote(response);
        return response;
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
        var product = products.byId(observation.productId()).orElseThrow();
        return mapper.toView(observation, product, products.bindingText(product.id()));
    }
}
