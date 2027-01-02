package demo.common.application.validation;

import demo.common.domain.valueobject.BaseIdentifier;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.jspecify.annotations.Nullable;

@Target({ElementType.PARAMETER, ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RequiredId.Validator.class)
public @interface RequiredId {
    String message() default "식별자 값이 필요합니다.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    final class Validator implements ConstraintValidator<RequiredId, BaseIdentifier<?>> {
        @Override
        public boolean isValid(final @Nullable BaseIdentifier<?> id, final ConstraintValidatorContext context) {
            return id != null && id.value() != null;
        }
    }
}
