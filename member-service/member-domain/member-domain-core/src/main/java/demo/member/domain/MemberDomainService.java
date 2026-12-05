package demo.member.domain;

import java.time.Instant;

public interface MemberDomainService {
    MemberRegisteredEvent register(Member member);

    record MemberRegisteredEvent(Member member, Instant createdAt) {}
}
