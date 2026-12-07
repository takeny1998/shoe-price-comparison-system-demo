package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.dataaccess.mapper.MemberDataAccessMapper;
import demo.member.dataaccess.mapper.MemberDataAccessMapper.MemberSnapshot;
import demo.member.domain.entity.Member;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MemberRepositoryImpl implements MemberRepository {
    private final Map<MemberId, MemberSnapshot> members = new HashMap<>();
    private final MemberDataAccessMapper mapper;

    @Override
    public Optional<Member> findById(final MemberId id) {
        return Optional.ofNullable(members.get(id)).map(mapper::toDomain);
    }

    @Override
    public void save(final Member member) {
        final MemberSnapshot snapshot = mapper.toSnapshot(member);
        members.put(snapshot.id(), snapshot);
    }

}
