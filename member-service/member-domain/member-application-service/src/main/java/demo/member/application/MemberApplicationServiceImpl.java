package demo.member.application;

import demo.member.domain.exception.MemberNotFoundException;
import demo.member.application.ports.input.service.MemberApplicationService;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.common.domain.valueobject.MembershipGrade;
import demo.member.domain.entity.Member;
import demo.member.domain.valueobject.NotificationSettings;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import demo.member.domain.MemberDomainService;
import demo.member.domain.event.MemberRegisteredEvent;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberApplicationServiceImpl implements MemberApplicationService {
    private final MemberRepository repository;
    private final MemberDomainService domain;
    private final Validator validator;

    @Override
    public MemberRegisteredResult register(final RegisterMemberCommand command) {
        final Set<ConstraintViolation<RegisterMemberCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final NotificationSettings settings = new NotificationSettings(command.subscribed(),
                MembershipGrade.fromLevel(command.gradeLevel()), command.minimumProfit());
        final MemberRegisteredEvent registered = domain.register(new Member.Draft(settings));
        repository.save(registered.member());
        return new MemberRegisteredResult(registered.member().id(), registered.createdAt());
    }

    @Override
    public void updateSettings(final UpdateMemberSettingsCommand command) {
        final Member member = repository.findById(command.memberId()).orElseThrow(
                () -> new MemberNotFoundException("설정 대상 회원을 찾을 수 없습니다. ID=" + command.memberId()));
        member.replaceNotificationSettings(command.settings());
        repository.save(member);
    }
}
