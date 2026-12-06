package demo.member.domain;

import demo.member.domain.event.MemberRegisteredEvent;

import demo.member.domain.entity.Member;

public interface MemberDomainService {
    MemberRegisteredEvent register(Member.Draft draft);
}
