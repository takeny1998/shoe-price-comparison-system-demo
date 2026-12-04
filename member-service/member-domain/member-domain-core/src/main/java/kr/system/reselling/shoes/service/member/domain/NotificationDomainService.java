package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationEvent;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

public interface NotificationDomainService {
    @NonNull NotificationEvent createNotification(
            @NonNull Notification notification,
            @Nullable Member member,
            @NonNull ProfitCalculationStatus calculationStatus,
            @Nullable Money profit,
            @NonNull List<String> calculationFailureMessages,
            boolean deliveryTargetAvailable);
}
