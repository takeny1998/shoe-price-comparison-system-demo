package kr.system.reselling.shoes.service.member.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import lombok.Builder;

import java.time.Instant;

public class MemberRegisteredEvent extends DomainEvent<Member> {

    @Builder
    public MemberRegisteredEvent(@NonNull Member member, @NonNull Instant createdAt) {
        super(member, createdAt);
    }

    public @NonNull Member getMember() {
        return getAggregateRoot();
    }

}
