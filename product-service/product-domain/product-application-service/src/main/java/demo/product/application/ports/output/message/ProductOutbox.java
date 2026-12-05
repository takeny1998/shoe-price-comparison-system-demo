package demo.product.application.ports.output.message;

import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

public interface ProductOutbox {
    sealed interface Payload permits StartIntegration, ApprovalResponse, QuoteResponse {}

    record StartIntegration(UUID eventId, UUID observationId, long revision, String marketCode, String marketProductCode,
                            String tradeType, UUID entryId, BigDecimal price, Instant observedAt,
                            Instant validUntil) implements Payload {}
    record ApprovalResponse(ApprovalResult response) implements Payload {}
    record QuoteResponse(QuoteResult response) implements Payload {}

    <T extends Payload> Optional<T> next(Class<T> type, Predicate<T> filter);
    void delivered(Payload payload);
}
