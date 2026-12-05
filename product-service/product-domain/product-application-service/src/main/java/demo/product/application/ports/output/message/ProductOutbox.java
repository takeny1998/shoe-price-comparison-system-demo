package demo.product.application.ports.output.message;

import demo.product.application.ports.input.ProductInputPort.ApprovalView;
import demo.product.application.ports.input.ProductInputPort.QuoteView;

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
    record ApprovalResponse(ApprovalView response) implements Payload {}
    record QuoteResponse(QuoteView response) implements Payload {}

    <T extends Payload> Optional<T> next(Class<T> type, Predicate<T> filter);
    void delivered(Payload payload);
}
