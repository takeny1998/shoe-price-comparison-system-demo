package demo.member.domain;

import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;

import demo.member.domain.event.NotificationEvent;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import java.util.List;
import java.util.Optional;

public interface NotificationDomainService {
    NotificationEvent createNotification(Notification notification, Optional<Member> member,
                                                  ProfitCalculationStatus calculationStatus,
                                                  Optional<Money> profit, List<String> calculationFailures,
                                                  boolean deliveryTargetAvailable);
}
