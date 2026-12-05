package demo.product.application.mapper;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.model.ApprovalResult;
import demo.product.application.ports.input.service.ProductApplicationService.Observe;
import demo.product.application.model.ObservationView;
import demo.product.application.ports.input.message.listener.ProductMessageListener.Quote;
import demo.product.application.model.QuoteResult;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.event.IntegrationApprovalEvent;

import java.util.List;
import java.util.UUID;

public final class ProductApplicationMapper {
    public Observation toObservation(Product product, Observe input) {
        return new Observation(null, product.id(), new Money(input.price()), input.inStock(), null,
                input.observedAt(), input.validUntil(), null, 0);
    }

    public ObservationView toView(Observation observation, Product product, BindingText binding) {
        return new ObservationView(observation.id().value(),
                observation.catalogEntryId() == null ? null : observation.catalogEntryId().value(),
                product.marketId().marketCode(), product.marketId().marketProductCode(), binding.value(),
                product.tradeType() == TradeType.BUYING ? "BUY" : "SELL", observation.calculatedPrice().amount(), observation.inStock(),
                observation.revision(), observation.observedAt(), observation.validUntil(), observation.createdAt());
    }

    public StartIntegration toStart(Observation observation, Product product) {
        return new StartIntegration(UUID.randomUUID(), observation.id().value(), observation.revision(),
                product.marketId().marketCode(), product.marketId().marketProductCode(), product.tradeType() == TradeType.BUYING ? "BUY" : "SELL",
                observation.catalogEntryId().value(), observation.calculatedPrice().amount(),
                observation.observedAt(), observation.validUntil());
    }

    public ApprovalResult toApproval(UUID sagaId, IntegrationApprovalEvent event) {
        IntegrationApproval approval = event.approval();
        return new ApprovalResult(approval.id().value(), sagaId, approval.integrationId().value(),
                approval.status().name(), event.failureMessages());
    }

    public QuoteResult toQuote(Quote request, Money result) {
        return new QuoteResult(request.profitId(), request.memberId(), "COMPLETED", result.amount(), List.of());
    }
}
