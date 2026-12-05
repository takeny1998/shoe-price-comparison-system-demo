package demo.member.application.ports.output;

import demo.common.domain.MemberId;

public interface DeliveryTargets {
    boolean exists(MemberId memberId);
}
