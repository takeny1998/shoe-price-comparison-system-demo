package demo.member.application;

import demo.member.application.ports.input.MemberApplicationService;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.MemberDomainService;

public final class MemberApplicationServiceImpl implements MemberApplicationService {
    private final MemberRepository repository;
    private final MemberDomainService domain;

    public MemberApplicationServiceImpl(final MemberRepository repository, final MemberDomainService domain) {
        this.repository = repository;
        this.domain = domain;
    }

    @Override
    public MemberRegisteredResult register(final RegisterMemberCommand command) {
        final var registered = domain.register(new Member(null, command.settings()));
        repository.save(registered.member());
        return new MemberRegisteredResult(registered.member().id(), registered.createdAt());
    }

    @Override
    public void updateSettings(final UpdateMemberSettingsCommand command) {
        final var member = repository.findById(command.memberId()).orElseThrow();
        member.replaceNotificationSettings(command.settings());
        repository.save(member);
    }
}
