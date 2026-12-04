package kr.system.reselling.shoes.service.integration.domain;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationMessageListenerValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsPriceOnOppositeTradeAxis() {
        final IntegrationMessageListener.CreationRequest.Line buyingPrice =
                IntegrationMessageListener.CreationRequest.Line.builder()
                        .articleId(UUID.randomUUID())
                        .sizeIds(List.of(UUID.randomUUID()))
                        .buyingPrice(new BigDecimal("120000"))
                        .build();

        final IntegrationMessageListener.CreationRequest.Line sellingPrice =
                IntegrationMessageListener.CreationRequest.Line.builder()
                        .articleId(UUID.randomUUID())
                        .sizeIds(List.of(UUID.randomUUID()))
                        .sellingPrice(new BigDecimal("120000"))
                        .build();

        assertThat(validator.validate(creationRequest(List.of(buyingPrice), TradeType.SELLING)))
                .extracting(violation -> violation.getMessage())
                .containsExactly("line prices must match the integration trade type");
        assertThat(validator.validate(creationRequest(List.of(sellingPrice), TradeType.BUYING)))
                .extracting(violation -> violation.getMessage())
                .containsExactly("line prices must match the integration trade type");
    }

    private static IntegrationMessageListener.CreationRequest creationRequest(
            final List<IntegrationMessageListener.CreationRequest.Line> lines,
            final TradeType tradeType) {
        return IntegrationMessageListener.CreationRequest.builder()
                .flowId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .revision(1L)
                .marketCode("POIZON")
                .marketProductCode("P-1")
                .tradeType(tradeType)
                .observedAt(Instant.parse("2026-08-31T09:00:00Z"))
                .validUntil(Instant.parse("2026-08-31T10:00:00Z"))
                .lines(lines)
                .build();
    }
}
