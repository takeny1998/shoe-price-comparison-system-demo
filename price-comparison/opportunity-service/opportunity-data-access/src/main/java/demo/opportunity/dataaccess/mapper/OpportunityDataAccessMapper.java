package demo.opportunity.dataaccess.mapper;

import demo.opportunity.dataaccess.entity.OpportunityEntity;
import demo.opportunity.dataaccess.entity.OpportunityStateEmbeddable;
import demo.opportunity.domain.entity.Opportunity;

public final class OpportunityDataAccessMapper {
    public OpportunityEntity toEntity(final Opportunity opportunity) {
        return OpportunityEntity.builder()
                .id(opportunity.opportunityId())
                .productId(opportunity.productId())
                .marketCode(opportunity.marketCode())
                .entryId(opportunity.entryId())
                .state(opportunity.state().map(this::toEmbeddable))
                .build();
    }

    public Opportunity toDomain(final OpportunityEntity entity) {
        return Opportunity.builder()
                .id(entity.id())
                .productId(entity.productId())
                .marketCode(entity.marketCode())
                .entryId(entity.entryId())
                .state(entity.state().map(this::toDomainState))
                .build();
    }

    OpportunityStateEmbeddable toEmbeddable(final Opportunity.State state) {
        return OpportunityStateEmbeddable.builder()
                .integrationId(state.integrationId())
                .productId(state.productId())
                .observationId(state.observationId())
                .sellingPrice(state.sellingPrice())
                .buyingPrice(state.buyingPrice())
                .authorityAt(state.authorityAt())
                .integratedAt(state.integratedAt())
                .validUntil(state.validUntil())
                .invalidatedAt(state.invalidatedAt())
                .build();
    }

    Opportunity.State toDomainState(final OpportunityStateEmbeddable state) {
        return Opportunity.State.builder()
                .integrationId(state.integrationId())
                .productId(state.productId())
                .observationId(state.observationId())
                .sellingPrice(state.sellingPrice())
                .buyingPrice(state.buyingPrice())
                .authorityAt(state.authorityAt())
                .integratedAt(state.integratedAt())
                .validUntil(state.validUntil())
                .invalidatedAt(state.invalidatedAt())
                .build();
    }
}
