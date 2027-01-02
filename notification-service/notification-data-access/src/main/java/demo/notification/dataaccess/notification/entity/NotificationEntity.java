package demo.notification.dataaccess.notification.entity;

import demo.notification.dataaccess.entity.InsertOnceEntity;
import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.outbox.entity.QuoteRequestEntity;
import demo.notification.domain.valueobject.NotificationDecision;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import jakarta.persistence.*;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "notification", check = @CheckConstraint(constraint = """
        (rejection is null and net_cost_won is not null and profit_won is not null)
        or (rejection is not null and net_cost_won is null and profit_won is null)"""))
public class NotificationEntity extends InsertOnceEntity<MemberOpportunityId> {
    @EmbeddedId
    private MemberOpportunityId id;

    /** 접수하지 않은 계산의 판단이 저장되지 않게 외래 키를 건다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opportunity_id", insertable = false, updatable = false)
    @JoinColumn(name = "member_id", insertable = false, updatable = false)
    private @Nullable QuoteRequestEntity request;

    @Column(name = "net_cost_won")
    private @Nullable Long netCostWon;

    @Column(name = "profit_won")
    private @Nullable Long profitWon;

    @Column(name = "rejection")
    private @Nullable String rejection;

    @Column(name = "minimum_won", nullable = false)
    private long minimumWon;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false)
    private NotificationDecision decision;

    @Column(name = "evaluated_at", nullable = false, secondPrecision = 9)
    private Instant evaluatedAt;

    @Builder
    public NotificationEntity(
            final MemberOpportunityId id,
            final @Nullable Long netCostWon,
            final @Nullable Long profitWon,
            final @Nullable String rejection,
            final long minimumWon,
            final NotificationDecision decision,
            final Instant evaluatedAt) {
        this.id = id;
        this.netCostWon = netCostWon;
        this.profitWon = profitWon;
        this.rejection = rejection;
        this.minimumWon = minimumWon;
        this.decision = decision;
        this.evaluatedAt = evaluatedAt;
    }

    @Override
    public MemberOpportunityId getId() {
        return id;
    }
}
