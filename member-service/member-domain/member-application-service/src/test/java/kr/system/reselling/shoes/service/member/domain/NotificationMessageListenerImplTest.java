package kr.system.reselling.shoes.service.member.domain;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationMessageListenerImplTest {

    @Test
    void validatesProfitCalculationResponseStatesAndProfit() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            final var validator = factory.getValidator();
            assertThat(validator.validate(response(ProfitCalculationStatus.COMPLETED,
                    new BigDecimal("200000.00"), List.of()))).isEmpty();
            assertThat(validator.validate(response(ProfitCalculationStatus.FAILED,
                    null, List.of("missing product")))).isEmpty();
            assertThat(validator.validate(response(null,
                    ProfitCalculationStatus.COMPLETED, new BigDecimal("10.00"), List.of()))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.PENDING, new BigDecimal("10.00"), List.of()))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.COMPLETED, null, List.of()))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.COMPLETED, new BigDecimal("10.00"),
                    List.of("contradictory failure")))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.FAILED, null, List.of()))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.FAILED, new BigDecimal("1.00"),
                    List.of("contradictory profit")))).isNotEmpty();
            assertThat(validator.validate(response(
                    ProfitCalculationStatus.COMPLETED, new BigDecimal("-1.00"), List.of()))).isEmpty();
        }
    }

    private static ProfitCalculationResponse response(
            final ProfitCalculationStatus status,
            final BigDecimal profit,
            final List<String> failureMessages) {
        return response(UUID.randomUUID(), status, profit, failureMessages);
    }

    private static ProfitCalculationResponse response(
            final UUID sagaId,
            final ProfitCalculationStatus status,
            final BigDecimal profit,
            final List<String> failureMessages) {
        return new ProfitCalculationResponse(
                sagaId, UUID.randomUUID(), status,
                profit == null ? null : new Money(profit), failureMessages);
    }

}
