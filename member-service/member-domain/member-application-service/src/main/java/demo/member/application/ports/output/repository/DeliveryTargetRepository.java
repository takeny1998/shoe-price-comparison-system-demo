package demo.member.application.ports.output.repository;

import demo.common.domain.valueobject.MemberId;

public interface DeliveryTargetRepository {
    boolean exists(MemberId memberId);
}
