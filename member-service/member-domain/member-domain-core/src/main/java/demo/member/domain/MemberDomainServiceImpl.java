package demo.member.domain;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

@RequiredArgsConstructor
public final class MemberDomainServiceImpl implements MemberDomainService {
    private final Clock clock;

    @Override
    public MemberRegisteredEvent register(final NotificationSettings settings) {
        final Member member = Member.create(settings);
        return new MemberRegisteredEvent(member, clock.instant());
    }
}
