package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;

import java.util.List;

public interface PaymentMethodRepository {

    @NonNull List<MarketApplicationService.PaymentMethodResult> findAllByMarketCode(
            @NonNull String marketCode);

    void registerAll(@NonNull String marketCode,
                     @NonNull List<kr.system.reselling.shoes.domain.valueobject.PaymentMethod> methods);
}
