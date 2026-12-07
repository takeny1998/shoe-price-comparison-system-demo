package demo.member.domain;

import demo.member.domain.event.MemberRegisteredEvent;

import demo.member.domain.entity.Member;
import demo.member.domain.exception.MemberDomainException;

import lombok.RequiredArgsConstructor;

import java.time.Clock;

@RequiredArgsConstructor
public final class MemberDomainServiceImpl implements MemberDomainService {
    private final Clock clock;

    @Override
    public MemberRegisteredEvent register(final Member member) {
        if (member.id() != null) {
            throw new MemberDomainException("이미 등록된 회원은 다시 등록할 수 없습니다.");
        }
        member.initialize();
        return MemberRegisteredEvent.builder()
                .member(member)
                .createdAt(clock.instant())
                .build();
    }
}
