package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.member.domain.Member;
import java.util.Optional;

public interface MemberRepository {
    Optional<Member> findById(MemberId id);

    void save(Member member);
}
