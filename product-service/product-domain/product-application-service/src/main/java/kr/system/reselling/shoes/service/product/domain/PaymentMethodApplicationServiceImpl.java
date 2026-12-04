package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.*;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PaymentMethodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@RequiredArgsConstructor
public class PaymentMethodApplicationServiceImpl {

    private final PaymentMethodRepository repository;

    @Transactional(readOnly = true)
    public @NonNull List<PaymentMethodResult> findAll(final @NonNull String marketCode) {
        return repository.findAllByMarketCode(marketCode);
    }
}
