package demo.market.application;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.market.application.ports.input.service.ItemApplicationService;
import demo.market.application.ports.output.repository.ItemRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class ItemApplicationServiceImpl implements ItemApplicationService {
    private final ItemRepository items;

    @Override
    @Transactional(readOnly = true)
    public Optional<Money> findActivePrice(final ProductId productId, final ItemId itemId) {
        return items.findActivePrice(productId, itemId);
    }
}
