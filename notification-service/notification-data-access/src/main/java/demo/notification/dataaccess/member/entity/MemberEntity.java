package demo.notification.dataaccess.member.entity;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import jakarta.persistence.*;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "member_settings")
public class MemberEntity {
    @Id
    @Column(name = "member_id", nullable = false)
    private String memberId;

    @Column(name = "subscribed", nullable = false)
    private boolean subscribed;

    @Column(name = "discount_won", nullable = false)
    private long discountWon;

    @Column(name = "minimum_won", nullable = false)
    private long minimumWon;

    @Column(name = "delivery_available", nullable = false)
    private boolean deliveryAvailable;

    @Builder
    public MemberEntity(
            final String memberId, final boolean subscribed, final long discountWon, final long minimumWon,
            final boolean deliveryAvailable) {
        this.memberId = memberId;
        this.subscribed = subscribed;
        this.discountWon = discountWon;
        this.minimumWon = minimumWon;
        this.deliveryAvailable = deliveryAvailable;
    }
}
