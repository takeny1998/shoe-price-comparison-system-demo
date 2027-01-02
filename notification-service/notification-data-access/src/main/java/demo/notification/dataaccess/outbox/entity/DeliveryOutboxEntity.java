package demo.notification.dataaccess.outbox.entity;

import demo.notification.dataaccess.entity.InsertOnceEntity;
import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.notification.entity.NotificationEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import jakarta.persistence.*;

import org.jspecify.annotations.Nullable;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "delivery_outbox")
public class DeliveryOutboxEntity extends InsertOnceEntity<MemberOpportunityId> {
    @EmbeddedId
    private MemberOpportunityId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opportunity_id", insertable = false, updatable = false)
    @JoinColumn(name = "member_id", insertable = false, updatable = false)
    private @Nullable NotificationEntity notification;

    @Column(name = "delivery_order", insertable = false, updatable = false,
            columnDefinition = "bigint generated always as identity")
    private long deliveryOrder;

    @Column(name = "delivered", nullable = false)
    private boolean delivered;

    public DeliveryOutboxEntity(final MemberOpportunityId id) {
        this.id = id;
    }

    @Override
    public MemberOpportunityId getId() {
        return id;
    }

    public void complete() {
        delivered = true;
    }
}
