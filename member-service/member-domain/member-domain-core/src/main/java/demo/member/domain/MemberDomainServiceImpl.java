package demo.member.domain;

import java.time.Clock;

public final class MemberDomainServiceImpl implements MemberDomainService {
    private final Clock clock;

    public MemberDomainServiceImpl(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public MemberRegisteredEvent register(final Member member) {
        member.initialize();
        return new MemberRegisteredEvent(member, clock.instant());
    }
}
