package demo.product.application.ports.input.message.listener;

import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface ProductMessageListener {
    record Reinterpret(UUID eventId, UUID targetId, String bindingText) {}
    record Approve(UUID sagaId, UUID integrationId, String marketCode, String marketProductCode, UUID observationId,
                   long revision, Instant integratedAt) {}
    record Quote(UUID profitId, UUID memberId, Integer gradeLevel, BigDecimal buy, BigDecimal sell) {}

    void reinterpret(Reinterpret input);
    ApprovalResult approve(Approve input);
    QuoteResult quote(Quote input);
}
