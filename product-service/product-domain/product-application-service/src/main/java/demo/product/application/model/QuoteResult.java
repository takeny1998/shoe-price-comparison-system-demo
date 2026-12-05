package demo.product.application.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record QuoteResult(UUID profitId, UUID memberId, String status, BigDecimal amount, List<String> reasons) {
    public QuoteResult {
        reasons = List.copyOf(reasons);
    }
}
