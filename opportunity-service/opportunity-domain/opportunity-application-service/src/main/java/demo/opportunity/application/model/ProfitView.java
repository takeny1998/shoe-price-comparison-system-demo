package demo.opportunity.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProfitView(UUID profitId, UUID entryId, Side buy, Side sell, BigDecimal amount, Instant publishedAt) {
    public record Side(String marketCode, String marketProductCode, UUID observationId, BigDecimal price,
                       String bindingText, long revision, Instant validUntil) {}
}
