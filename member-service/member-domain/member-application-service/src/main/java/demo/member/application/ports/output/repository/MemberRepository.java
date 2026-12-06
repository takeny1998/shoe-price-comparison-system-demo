package demo.member.application.ports.output.repository;

import demo.common.domain.valueobject.MemberId;
import demo.member.domain.entity.Member;
import java.util.Optional;

public interface MemberRepository {
    Optional<Member> findById(MemberId id);

    void save(Member member);
}
