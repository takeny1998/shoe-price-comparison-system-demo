package demo.market.application.ports.input.service;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;

import java.util.Optional;

public interface ItemApplicationService {
    Optional<Money> findActivePrice(@RequiredId ProductId productId, @RequiredId ItemId itemId);
}
