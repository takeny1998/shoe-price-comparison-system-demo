package demo.market.application.ports.input.handler.query;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.util.Optional;

public interface ItemQueryHandler {
    Optional<Money> findActivePrice(@RequiredId ProductId productId, @RequiredId ItemId itemId);
}
