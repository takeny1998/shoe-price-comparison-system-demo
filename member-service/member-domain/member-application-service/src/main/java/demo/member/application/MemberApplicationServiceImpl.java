package demo.member.application;

import demo.member.domain.exception.MemberNotFoundException;
import demo.member.application.ports.input.MemberApplicationService;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.MemberDomainService;
import demo.member.domain.MemberDomainService.MemberRegisteredEvent;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberApplicationServiceImpl implements MemberApplicationService {
    private final MemberRepository repository;
    private final MemberDomainService domain;

    @Override
    public MemberRegisteredResult register(final RegisterMemberCommand command) {
        final MemberRegisteredEvent registered = domain.register(new Member.Draft(command.settings()));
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
