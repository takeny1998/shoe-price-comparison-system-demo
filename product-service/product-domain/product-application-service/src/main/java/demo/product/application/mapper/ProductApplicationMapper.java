package demo.product.application.mapper;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.ports.input.ProductInputPort.ApprovalView;
import demo.product.application.ports.input.ProductInputPort.Observe;
import demo.product.application.ports.input.ProductInputPort.ObservationView;
import demo.product.application.ports.input.ProductInputPort.Quote;
import demo.product.application.ports.input.ProductInputPort.QuoteView;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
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

    public ApprovalView toApproval(UUID sagaId, IntegrationApprovalEvent event) {
        var approval = event.approval();
        return new ApprovalView(approval.id().value(), sagaId, approval.integrationId().value(),
                approval.status().name(), event.failureMessages());
    }

    public QuoteView toQuote(Quote request, Money result) {
        return new QuoteView(request.profitId(), request.memberId(), "COMPLETED", result.amount(), List.of());
    }
}
