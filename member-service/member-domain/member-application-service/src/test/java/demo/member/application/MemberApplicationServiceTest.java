package demo.member.application;

import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.member.application.mapper.MemberDataMapper;
import demo.member.application.ports.input.service.MemberApplicationService.RegisterMemberCommand;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.domain.MemberDomainServiceImpl;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

final class MemberApplicationServiceTest {
    @Test
    void rejectsUnsupportedGradeBeforeSavingAndRegistersAValidGrade() {
        final MemberRepository members = mock(MemberRepository.class);
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            final MemberApplicationServiceImpl application = new MemberApplicationServiceImpl(
                    members, new MemberDomainServiceImpl(Clock.systemUTC()), factory.getValidator(), new MemberDataMapper());
            final Money minimum = new Money(BigDecimal.TEN);
            assertThrows(ConstraintViolationException.class,
                    () -> application.register(new RegisterMemberCommand(true, 3, minimum)));
            verifyNoInteractions(members);

            application.register(new RegisterMemberCommand(true, 2, minimum));
            verify(members).save(argThat(member -> member.settings().grade() == MembershipGrade.LEVEL_2));
        }
    }
}
