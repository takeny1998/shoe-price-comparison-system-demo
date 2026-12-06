package demo.member.domain;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationDomainService {
    NotificationEvaluatedEvent createNotification(MemberId memberId, UUID profitId, Optional<Member> member,
                                                  Optional<Money> profit, List<String> calculationFailures,
                                                  boolean deliveryTargetAvailable);

    record NotificationEvaluatedEvent(Notification notification, Optional<Money> deliveryProfit) {}
}
