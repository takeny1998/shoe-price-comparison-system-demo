package demo.member.domain;

import demo.member.domain.event.MemberRegisteredEvent;

import demo.member.domain.entity.Member;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

@RequiredArgsConstructor
public final class MemberDomainServiceImpl implements MemberDomainService {
    private final Clock clock;

    @Override
    public MemberRegisteredEvent register(final Member.Draft draft) {
        final Member member = draft.initialize();
        return MemberRegisteredEvent.builder()
                .member(member)
                .createdAt(clock.instant())
                .build();
    }
}
