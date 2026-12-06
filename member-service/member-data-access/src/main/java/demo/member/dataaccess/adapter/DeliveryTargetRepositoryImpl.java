package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.repository.DeliveryTargetRepository;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DeliveryTargetRepositoryImpl implements DeliveryTargetRepository {
    private final Set<MemberId> memberIds;

    @Override
    public boolean exists(final MemberId memberId) {
        return memberIds.contains(memberId);
    }
}
