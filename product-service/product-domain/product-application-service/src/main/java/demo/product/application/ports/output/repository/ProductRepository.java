package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.ProductMarketId;
import demo.product.domain.entity.Product;
import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;
import demo.product.domain.valueobject.ProductId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository {
    Optional<Product> byMarket(ProductMarketId market);
    Optional<Product> byId(ProductId id);
    BindingText bindingText(ProductId id);
    List<Product> byBinding(BindingText text);
    Optional<ApprovalResult> findApprovalResult(UUID integrationId);
    Optional<QuoteResult> findQuoteResult(UUID profitId, UUID memberId);
}
