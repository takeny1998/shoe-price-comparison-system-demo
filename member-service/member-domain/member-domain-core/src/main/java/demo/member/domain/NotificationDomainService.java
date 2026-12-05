package demo.member.domain;

import demo.common.domain.Money;
import java.util.List;

public interface NotificationDomainService {
    Notification createNotification(Notification notification, Member member, Money profit,
                                    List<String> calculationFailures, boolean deliveryTargetAvailable);
}
