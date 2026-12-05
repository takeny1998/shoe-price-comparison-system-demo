package demo.product.application.service;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductCommitPort;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.IntegrationApprovalEvent;
import demo.product.domain.service.ProductDomainService;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ProductMessageListenerImpl implements ProductMessageListener {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final ProductCommitPort commits;
    private final ProductDomainService domain;
    private final ProductApplicationMapper mapper;

    public ProductMessageListenerImpl(ProductRepository products, ObservationRepository observations,
                                      ProductCommitPort commits, ProductDomainService domain,
                                      ProductApplicationMapper mapper) {
        this.products = products;
        this.observations = observations;
        this.commits = commits;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public void reinterpret(Reinterpret input) {
        if (observations.reinterpreted(input.eventId())) {
            return;
        }
        BindingText binding = new BindingText(input.bindingText());
        CatalogEntryId target = new CatalogEntryId(input.targetId());
        List<Observation> changes = new ArrayList<Observation>();
        List<StartIntegration> obligations = new ArrayList<StartIntegration>();
        for (Product product : products.byBinding(binding)) {
            Observation current = observations.byId(product.currentObservationId()).orElseThrow();
            Observation updated = current.updateArticleVariants(target);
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
    public ApprovalResult approve(Approve input) {
        Optional<ApprovalResult> previous = products.findApprovalResult(input.integrationId());
        if (previous.isPresent()) {
            ApprovalResult result = previous.get();
            if (!result.sagaId().equals(input.sagaId())) {
                throw new IllegalArgumentException("이미 다른 상관 식별자로 승인 요청을 처리했습니다.");
            }
            return result;
        }
        ProductMarketId market = new ProductMarketId(input.marketCode(), input.marketProductCode());
        ObservationId id = new ObservationId(input.observationId());
        Product product = products.byMarket(market).orElse(null);
        Observation observed = observations.byId(id).filter(row -> product != null && row.productId().equals(product.id()))
                .orElse(null);
        IntegrationApprovalEvent result = domain.acceptIntegration(product, observed, id, input.revision(), market,
                new IntegrationId(input.integrationId()), input.integratedAt());
        ApprovalResult response = mapper.toApproval(input.sagaId(), result);
        commits.commitApproval(result.approval(), response);
        return response;
    }

    @Override
    public QuoteResult quote(Quote input) {
        Optional<QuoteResult> previous = products.findQuoteResult(input.profitId(), input.memberId());
        if (previous.isPresent()) {
            return previous.get();
        }
        Money amount = domain.calculateProfit(new Money(input.buy()), new Money(input.sell()), input.gradeLevel());
        QuoteResult response = mapper.toQuote(input, amount);
        commits.commitQuote(response);
        return response;
    }
}
