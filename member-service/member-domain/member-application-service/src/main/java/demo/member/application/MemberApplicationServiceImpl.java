package demo.member.application;

import demo.member.application.mapper.MemberDataMapper;
import demo.member.application.ports.input.service.MemberApplicationService;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.domain.MemberDomainService;
import demo.member.domain.entity.Member;
import demo.member.domain.event.MemberRegisteredEvent;
import demo.member.domain.exception.MemberNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class MemberApplicationServiceImpl implements MemberApplicationService {
    private final MemberRepository repository;
    private final MemberDomainService domain;
    private final Validator validator;
    private final MemberDataMapper mapper;

    @Override
    @Transactional
    public MemberRegisteredResult register(final RegisterMemberCommand command) {
        final Set<ConstraintViolation<RegisterMemberCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final MemberRegisteredEvent registered = domain.register(mapper.toMember(command));
        repository.save(registered.member());
        return mapper.toResult(registered);
    }

    @Override
    @Transactional
    public void updateSettings(final UpdateMemberSettingsCommand command) {
        final Member member = repository.findById(command.memberId()).orElseThrow(
                () -> new MemberNotFoundException("설정 대상 회원을 찾을 수 없습니다. ID=" + command.memberId()));
        member.replaceNotificationSettings(command.settings());
        repository.save(member);
    }
}
