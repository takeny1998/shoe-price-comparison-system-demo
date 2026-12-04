package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/markets")
@RequiredArgsConstructor
@Validated
public class PromotionRestController {

    private final MarketApplicationService applicationService;

    @GetMapping(value = "/promotions", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<MarketApplicationService.ManagedPromotionResult>> findAll(
            @RequestParam("marketCode") @NotBlank final @NonNull String marketCode) {
        return ResponseEntity.ok(applicationService.findPromotions(marketCode));
    }

    @PostMapping(value = "/promotions", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MarketApplicationService.ManagedPromotionResult> create(
            @RequestBody @Valid final MarketApplicationService.@NonNull PromotionInput input) {
        return ResponseEntity.status(201).body(applicationService.createPromotion(input));
    }

    @PutMapping(value = "/promotions/{promotionCode}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MarketApplicationService.ManagedPromotionResult> update(
            @PathVariable @NotBlank final @NonNull String promotionCode,
            @RequestBody @Valid final MarketApplicationService.@NonNull PromotionInput input) {
        return ResponseEntity.ok(applicationService.updatePromotion(promotionCode, input));
    }
    @GetMapping(value = "/grades", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Integer>> findGrades(
            @RequestParam("marketCode") @NotBlank final @NonNull String marketCode) {
        return ResponseEntity.ok(applicationService.findGrades(marketCode));
    }
}
