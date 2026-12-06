package demo.member.domain;

import java.time.Instant;

public interface MemberDomainService {
    MemberRegisteredEvent register(Member.Draft draft);

    record MemberRegisteredEvent(Member member, Instant createdAt) {}
}
