package demo.member.dataaccess;

import demo.common.domain.MemberId;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.NotificationSettings;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class MemoryMemberRepository implements MemberRepository {
    private final Map<MemberId, MemberSnapshot> members = new HashMap<>();

    @Override
    public Optional<Member> findById(final MemberId id) {
        return Optional.ofNullable(members.get(id)).map(snapshot -> new Member(snapshot.id(), snapshot.settings()));
    }

    @Override
    public void save(final Member member) {
        members.put(member.id(), new MemberSnapshot(member.id(), member.settings()));
    }

    private record MemberSnapshot(MemberId id, NotificationSettings settings) {}
}
