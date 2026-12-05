package demo.product.application.ports.input;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProductInputPort {
    record Observe(UUID eventId, String marketCode, String marketProductCode, String tradeType, String bindingText,
                   BigDecimal price, boolean inStock, Instant observedAt, Instant validUntil) {}
    record Reinterpret(UUID eventId, UUID targetId, String bindingText) {}
    record Approve(UUID sagaId, UUID integrationId, String marketCode, String marketProductCode,
                   UUID observationId, long revision, Instant integratedAt) {}
    record Quote(UUID profitId, UUID memberId, Integer gradeLevel, BigDecimal buy, BigDecimal sell) {}

    record ObservationView(UUID observationId, UUID entryId, String marketCode, String marketProductCode,
                           String bindingText, String tradeType, BigDecimal price, boolean inStock, long revision,
                           Instant observedAt, Instant validUntil, Instant createdAt) {}
    record ApprovalView(UUID acceptanceId, UUID sagaId, UUID integrationId, String status, List<String> reasons) {}
    record QuoteView(UUID profitId, UUID memberId, String status, BigDecimal amount, List<String> reasons) {}

    ObservationView observe(Observe command);
    void reinterpret(Reinterpret command);
    ApprovalView approve(Approve command);
    QuoteView quote(Quote command);
}
