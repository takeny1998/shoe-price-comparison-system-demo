package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/markets/coupon-groups")
@RequiredArgsConstructor
@Validated
public class CouponGroupRestController {

    private final MarketApplicationService applicationService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<MarketApplicationService.CouponGroupResult>> findAll(
            @RequestParam("marketCode") @NotBlank final @NonNull String marketCode) {
        return ResponseEntity.ok(applicationService.findCouponGroups(marketCode));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MarketApplicationService.CouponGroupResult> create(
            @RequestBody @Valid final MarketApplicationService.@NonNull CouponGroupInput input) {
        return ResponseEntity.status(201).body(applicationService.createCouponGroup(input));
    }

    @PutMapping(value = "/{couponGroupId}", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MarketApplicationService.CouponGroupResult> update(
            @PathVariable final @NonNull UUID couponGroupId,
            @RequestBody @Valid final MarketApplicationService.@NonNull CouponGroupInput input) {
        return ResponseEntity.ok(applicationService.updateCouponGroup(couponGroupId, input));
    }

    @DeleteMapping("/{couponGroupId}")
    public ResponseEntity<Void> delete(@PathVariable final @NonNull UUID couponGroupId) {
        applicationService.deleteCouponGroup(couponGroupId);
        return ResponseEntity.noContent().build();
    }
}
