package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.PaymentMethodInput;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.UpdateAvailablePaymentMethodsCommand;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.UpdateMusinsaBenefitPreferencesCommand;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.NotificationSettingsResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MemberApplicationServiceValidationTest {

    private static final UUID MEMBER_ID = UUID.randomUUID();

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void platformOwnedGradeValuesHaveNoLegacyOneToNineValidation() {
        final NotificationSettingsResult settings = new NotificationSettingsResult(
                Map.of(), List.of(), 0, true, BigDecimal.ZERO);
        final UpdateMusinsaBenefitPreferencesCommand command =
                new UpdateMusinsaBenefitPreferencesCommand(MEMBER_ID, "MUSINSA", 0, true);

        assertThat(validator.validate(settings)).isEmpty();
        assertThat(validator.validate(command)).isEmpty();
    }

    @Test
    void duplicateCheckIgnoresNullElements() {
        final var input = command(java.util.Arrays.asList(null, null));
        assertThat(input.hasUniquePaymentMethods()).isTrue();
    }

    private static UpdateAvailablePaymentMethodsCommand command(
            final List<PaymentMethodInput> paymentMethods) {
        return UpdateAvailablePaymentMethodsCommand.builder()
                .memberId(MEMBER_ID)
                .paymentMethods(paymentMethods)
                .build();
    }

}
