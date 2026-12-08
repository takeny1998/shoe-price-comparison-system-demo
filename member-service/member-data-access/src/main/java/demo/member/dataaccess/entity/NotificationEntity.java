package demo.member.dataaccess.entity;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.domain.valueobject.NotificationId;
import demo.member.domain.valueobject.NotificationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record NotificationEntity(
        NotificationId id,
        MemberId memberId,
        UUID profitId,
        NotificationStatus status,
        Optional<Money> minimum,
        Optional<Money> profit,
        Instant createdAt,
        List<String> failures) {
    public NotificationEntity {
        failures = List.copyOf(failures);
    }
}
