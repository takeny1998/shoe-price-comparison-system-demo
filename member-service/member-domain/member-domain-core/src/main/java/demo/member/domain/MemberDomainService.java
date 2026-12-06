package demo.member.domain;

import java.time.Instant;

public interface MemberDomainService {
    MemberRegisteredEvent register(NotificationSettings settings);

    record MemberRegisteredEvent(Member member, Instant createdAt) {}
}
