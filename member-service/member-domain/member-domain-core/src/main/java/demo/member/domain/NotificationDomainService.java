package demo.member.domain;

import org.jspecify.annotations.Nullable;
import demo.common.domain.Money;
import java.util.List;

public interface NotificationDomainService {
    Notification createNotification(Notification notification, @Nullable Member member, @Nullable Money profit,
                                    List<String> calculationFailures, boolean deliveryTargetAvailable);
}
