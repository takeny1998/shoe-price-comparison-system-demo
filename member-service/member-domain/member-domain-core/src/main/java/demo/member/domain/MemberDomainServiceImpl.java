package demo.member.domain;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

@RequiredArgsConstructor
public final class MemberDomainServiceImpl implements MemberDomainService {
    private final Clock clock;

    @Override
    public MemberRegisteredEvent register(final Member member) {
        member.initialize();
        return new MemberRegisteredEvent(member, clock.instant());
    }
}
