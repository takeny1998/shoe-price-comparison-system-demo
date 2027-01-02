package demo.notification.dataaccess.opportunity.entity;

import demo.notification.dataaccess.entity.InsertOnceEntity;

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
@Table(name = "opportunity")
public class OpportunityEntity extends InsertOnceEntity<String> {
    @Id
    @Column(name = "opportunity_id", nullable = false)
    private String opportunityId;

    @Column(name = "buying_won", nullable = false)
    private long buyingWon;

    @Column(name = "selling_won", nullable = false)
    private long sellingWon;

    @Builder
    public OpportunityEntity(final String opportunityId, final long buyingWon, final long sellingWon) {
        this.opportunityId = opportunityId;
        this.buyingWon = buyingWon;
        this.sellingWon = sellingWon;
    }

    @Override
    public String getId() {
        return opportunityId;
    }
}
