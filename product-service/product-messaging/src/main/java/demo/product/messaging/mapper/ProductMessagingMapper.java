package demo.product.messaging.mapper;

import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;
import demo.product.application.ports.input.message.listener.ProductMessageListener.Approve;
import demo.product.application.ports.input.service.ProductApplicationService.Observe;
import demo.product.application.ports.input.message.listener.ProductMessageListener.Quote;
import demo.product.application.ports.input.message.listener.ProductMessageListener.Reinterpret;
import demo.product.application.ports.output.message.ProductOutbox.ApprovalResponse;
import demo.product.application.ports.output.message.ProductOutbox.QuoteResponse;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ProductMessagingMapper {
    public record Collection(UUID eventId, String marketCode, String marketProductCode, String tradeType,
                             String bindingText, BigDecimal price, boolean inStock, Instant observedAt, Instant validUntil) {}
    public record BindingChanged(UUID eventId, UUID targetId, String text) {}
    public record ApprovalRequest(UUID sagaId, UUID integrationId, String marketCode, String marketProductCode,
                                  UUID observationId, long revision, Instant integratedAt) {}
    public record QuoteRequest(UUID profitId, UUID memberId, Integer gradeLevel, BigDecimal buy, BigDecimal sell) {}
    public record IntegrationStart(UUID eventId, UUID observationId, long revision, String marketCode,
                                   String marketProductCode, String tradeType, UUID entryId, BigDecimal price,
                                   Instant observedAt, Instant validUntil) {}
    public record Approved(UUID sagaId, UUID integrationId, String status, List<String> reasons) {}
    public record Quoted(UUID profitId, UUID memberId, String status, BigDecimal amount, List<String> reasons) {}

    public Observe toCommand(Collection message) {
        if (!"BUY".equals(message.tradeType()) && !"SELL".equals(message.tradeType())) {
            throw new IllegalArgumentException("매수 또는 매도 거래 방향이 필요합니다.");
        }
        if (!Objects.requireNonNull(message.validUntil()).isAfter(Objects.requireNonNull(message.observedAt()))) {
            throw new IllegalArgumentException("유효 종료 시각은 관측 시각보다 늦어야 합니다.");
        }
        return new Observe(Objects.requireNonNull(message.eventId()), requireText(message.marketCode()),
                requireText(message.marketProductCode()), message.tradeType(), requireText(message.bindingText()),
                requirePositive(message.price()), message.inStock(), message.observedAt(), message.validUntil());
    }

    public Reinterpret toCommand(BindingChanged message) {
        return new Reinterpret(Objects.requireNonNull(message.eventId()), Objects.requireNonNull(message.targetId()),
                requireText(message.text()));
    }

    public Approve toCommand(ApprovalRequest message) {
        if (message.revision() < 1) {
            throw new IllegalArgumentException("관측 리비전은 양수여야 합니다.");
        }
        return new Approve(Objects.requireNonNull(message.sagaId()), Objects.requireNonNull(message.integrationId()),
                requireText(message.marketCode()), requireText(message.marketProductCode()),
                Objects.requireNonNull(message.observationId()), message.revision(), Objects.requireNonNull(message.integratedAt()));
    }

    public Quote toCommand(QuoteRequest message) {
        return new Quote(Objects.requireNonNull(message.profitId()), Objects.requireNonNull(message.memberId()),
                message.gradeLevel(), requirePositive(message.buy()), requirePositive(message.sell()));
    }

    public IntegrationStart toMessage(StartIntegration payload) {
        return new IntegrationStart(payload.eventId(), payload.observationId(), payload.revision(), payload.marketCode(),
                payload.marketProductCode(), payload.tradeType(), payload.entryId(), payload.price(),
                payload.observedAt(), payload.validUntil());
    }

    public Approved toMessage(ApprovalResponse payload) {
        ApprovalResult response = payload.response();
        return new Approved(response.sagaId(), response.integrationId(), response.status(), response.reasons());
    }

    public Quoted toMessage(QuoteResponse payload) {
        QuoteResult response = payload.response();
        return new Quoted(response.profitId(), response.memberId(), response.status(), response.amount(), response.reasons());
    }

    private static String requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("외부 시장 또는 바인딩 식별값이 필요합니다.");
        }
        return text;
    }

    private static BigDecimal requirePositive(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("가격은 양수여야 합니다.");
        }
        return price;
    }
}
