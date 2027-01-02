package demo.notification.dataaccess.outbox.entity;

import demo.notification.dataaccess.entity.InsertOnceEntity;
import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.member.entity.MemberEntity;
import demo.notification.dataaccess.opportunity.entity.OpportunityEntity;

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
@Table(name = "quote_request")
public class QuoteRequestEntity extends InsertOnceEntity<MemberOpportunityId> {
    @EmbeddedId
    private MemberOpportunityId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opportunity_id", insertable = false, updatable = false)
    private @Nullable OpportunityEntity opportunity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", insertable = false, updatable = false)
    private @Nullable MemberEntity member;

    @Column(name = "discount_won", nullable = false)
    private long discountWon;

    @Column(name = "request_order", insertable = false, updatable = false,
            columnDefinition = "bigint generated always as identity")
    private long requestOrder;

    @Column(name = "completed", nullable = false)
    private boolean completed;

    public QuoteRequestEntity(final MemberOpportunityId id, final long discountWon) {
        this.id = id;
        this.discountWon = discountWon;
    }

    @Override
    public MemberOpportunityId getId() {
        return id;
    }

    public void complete() {
        completed = true;
    }
}
