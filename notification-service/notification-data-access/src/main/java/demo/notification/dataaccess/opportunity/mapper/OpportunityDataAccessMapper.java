package demo.notification.dataaccess.opportunity.mapper;

import demo.notification.dataaccess.opportunity.entity.OpportunityEntity;
import demo.notification.domain.entity.Opportunity;

import org.springframework.stereotype.Component;

@Component
public final class OpportunityDataAccessMapper {
    public OpportunityEntity toEntity(final Opportunity opportunity) {
        return OpportunityEntity.builder()
                .opportunityId(opportunity.id())
                .buyingWon(opportunity.buyingWon())
                .sellingWon(opportunity.sellingWon())
                .build();
    }

    public Opportunity toDomain(final OpportunityEntity entity) {
        return Opportunity.builder()
                .id(entity.getId())
                .buyingWon(entity.buyingWon())
                .sellingWon(entity.sellingWon())
                .build();
    }
}
