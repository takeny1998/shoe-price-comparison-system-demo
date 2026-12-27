package demo.market.application.ports.input.handler.query;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import jakarta.validation.constraints.NotNull;
import java.util.Optional;

public interface ItemQueryHandler {
    Optional<Money> findActivePrice(@NotNull ProductId productId, @NotNull ItemId itemId);
}
