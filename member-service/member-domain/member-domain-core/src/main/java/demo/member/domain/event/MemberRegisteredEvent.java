package demo.member.domain.event;

import lombok.Builder;
import demo.common.domain.event.DomainEvent;
import demo.member.domain.entity.Member;
import java.time.Instant;

public final class MemberRegisteredEvent extends DomainEvent<Member> {
    @Builder
    public MemberRegisteredEvent(final Member member, final Instant createdAt) {
        super(member, createdAt);
    }

    public Member member() {
        return aggregateRoot();
    }
}
