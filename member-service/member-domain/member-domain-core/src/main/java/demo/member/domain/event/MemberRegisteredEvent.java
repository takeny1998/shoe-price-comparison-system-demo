package demo.member.domain.event;

import demo.member.domain.entity.Member;
import java.time.Instant;

public record MemberRegisteredEvent(Member member, Instant createdAt) {}
