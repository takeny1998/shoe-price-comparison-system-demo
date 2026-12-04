package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.application.exception.ErrorDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/products")
public class ProductRestController {

    private final ProductApplicationService productApplicationService;

    @GetMapping("/{productId}")
    public ResponseEntity<ProductApplicationService.ObservationFindResult> find(
            @PathVariable final @NonNull UUID productId) {
        return ResponseEntity.ok(productApplicationService.find(productId));
    }

    @GetMapping("/{productId}/integration-form")
    public ResponseEntity<ProductApplicationService.IntegrationFormResult> getIntegrationForm(
            @PathVariable final @NonNull UUID productId) {
        return ResponseEntity.ok(productApplicationService.getIntegrationForm(productId));
    }

    @GetMapping("/by-resolutions")
    public ResponseEntity<List<ProductApplicationService.ObservationFindResult>>
            findByResolutions(
                    @RequestParam("resolutionId")
                    final @NonNull List<UUID> resolutionIds) {
        return ResponseEntity.ok(productApplicationService.findAllByResolutionIds(resolutionIds));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDTO> handleInvalidParameter(
            final @NonNull MethodArgumentTypeMismatchException exception) {
        return ResponseEntity.badRequest().body(ErrorDTO.builder()
                .code(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Invalid value for '" + exception.getName() + "'.")
                .build());
    }
}
