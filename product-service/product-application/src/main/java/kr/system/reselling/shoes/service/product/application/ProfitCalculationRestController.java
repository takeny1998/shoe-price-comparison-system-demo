package kr.system.reselling.shoes.service.product.application;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/products/profit-calculations")
public class ProfitCalculationRestController {

    private final ProductApplicationService service;

    @GetMapping("/{profitCalculationId}")
    public ResponseEntity<ProductApplicationService.ProfitCalculationFindResult> find(
            @PathVariable final @NonNull UUID profitCalculationId) {
        return ResponseEntity.ok(service.findProfitCalculation(profitCalculationId));
    }
}
