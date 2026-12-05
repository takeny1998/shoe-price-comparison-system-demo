package demo.opportunity.application.ports.input;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@FunctionalInterface
public interface ProfitQueryHandler {
    record Side(String marketCode, String marketProductCode, UUID observationId, BigDecimal price,
                String bindingText, long revision, Instant validUntil) {}
    record ProfitView(UUID profitId, UUID entryId, Side buy, Side sell, BigDecimal amount, Instant publishedAt) {}

    List<ProfitView> find(UUID entryId);
}
