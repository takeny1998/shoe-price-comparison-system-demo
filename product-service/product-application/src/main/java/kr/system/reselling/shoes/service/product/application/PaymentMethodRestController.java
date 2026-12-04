package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/markets/payment-methods")
@RequiredArgsConstructor
public class PaymentMethodRestController {

    private final MarketApplicationService applicationService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<MarketApplicationService.PaymentMethodResult>> findAll(
            @RequestParam("marketCode") final @NonNull String marketCode) {
        return ResponseEntity.ok(applicationService.findPaymentMethods(marketCode));
    }
}
