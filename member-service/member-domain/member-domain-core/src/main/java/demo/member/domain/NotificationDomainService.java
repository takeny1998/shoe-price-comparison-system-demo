package demo.member.domain;

import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;

import demo.member.domain.event.NotificationEvent;
import demo.common.domain.valueobject.Money;
import java.util.List;
import java.util.Optional;

public interface NotificationDomainService {
    NotificationEvent createNotification(Notification.Draft draft, Optional<Member> member,
                                                  Optional<Money> profit, List<String> calculationFailures,
                                                  boolean deliveryTargetAvailable);
}
