package kr.system.reselling.shoes.service.member.domain.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.service.member.domain.exception.NotificationDomainException;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationId;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@SuperBuilder
public class Notification extends AggregateRoot<NotificationId> {
    private @NonNull MemberId memberId;
    private @NonNull NotificationChannel channel;
    private @NonNull UUID profitId;
    private @Nullable NotificationStatus status;
    private @Nullable Money minimumProfitAtEvaluation;
    private @Nullable List<String> failureMessages;
    private @Nullable Instant createdAt;
    private @Nullable Instant readAt;

    public void validate() {
        if (getId() != null) {
            throw new NotificationDomainException("이미 초기화된 Notification입니다.");
        }
    }

    public void initialize(final @NonNull Instant createdAt) {
        if (createdAt == null) throw new NotificationDomainException("Notification 생성 시각은 필수입니다.");
        setId(new NotificationId(UUID.randomUUID()));
        this.createdAt = createdAt;
        this.status = NotificationStatus.PENDING;
        this.failureMessages = List.of();
    }

    public void initializeFailed(final @NonNull Instant createdAt, final @NonNull List<String> messages) {
        validateFailureMessages(messages);
        initialize(createdAt);
        this.status = NotificationStatus.FAILED;
        this.failureMessages = List.copyOf(messages);
    }

    public void calculate() {
        requirePending();
        this.status = NotificationStatus.CALCULATED;
        this.failureMessages = List.of();
    }

    public void recordMinimumProfitAtEvaluation(final @NonNull Money minimum) {
        requirePending();
        if (minimum == null || minimum.getAmount().signum() < 0) {
            throw new NotificationDomainException("Minimum profit is invalid");
        }
        this.minimumProfitAtEvaluation = minimum;
    }

    public void satisfy() {
        if (status != NotificationStatus.CALCULATED) {
            throw new NotificationDomainException("CALCULATED required");
        }
        this.status = NotificationStatus.SATISFIED;
    }

    public void fail(final @NonNull List<String> messages) {
        requirePending();
        validateFailureMessages(messages);
        this.status = NotificationStatus.FAILED;
        this.failureMessages = List.copyOf(messages);
    }

    private void validateFailureMessages(final @NonNull List<String> messages) {
        if (messages == null || messages.isEmpty()
                || messages.stream().anyMatch(message -> message.isBlank())) {
            throw new NotificationDomainException("Notification 실패 사유는 필수입니다.");
        }
    }

    public void read(final @NonNull Instant readAt) {
        if (status != NotificationStatus.CALCULATED
                && status != NotificationStatus.SATISFIED) {
            throw new NotificationDomainException("계산 완료된 Notification만 읽음 처리할 수 있습니다.");
        }
        if (readAt == null) throw new NotificationDomainException("Notification 읽음 시각은 필수입니다.");
        if (this.readAt == null) this.readAt = readAt;
    }

    private void requirePending() {
        if (status != NotificationStatus.PENDING) {
            throw new NotificationDomainException("Notification 상태 전이가 허용되지 않습니다. status=" + status);
        }
    }
}
