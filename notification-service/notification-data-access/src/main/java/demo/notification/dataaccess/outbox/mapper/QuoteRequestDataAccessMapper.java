package demo.notification.dataaccess.outbox.mapper;

import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.opportunity.entity.OpportunityEntity;
import demo.notification.dataaccess.opportunity.mapper.OpportunityDataAccessMapper;
import demo.notification.dataaccess.outbox.entity.QuoteRequestEntity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class QuoteRequestDataAccessMapper {
    private final OpportunityDataAccessMapper opportunities;

    public QuoteRequestEntity toEntity(final QuoteRequest request) {
        return new QuoteRequestEntity(toId(request.key()), request.discountWon());
    }

    public QuoteRequest toDomain(final QuoteRequestEntity entity) {
        final OpportunityEntity opportunity = entity.opportunity();
        if (opportunity == null) {
            throw new IllegalStateException("계산 요청은 상품과 함께 조회해야 합니다.");
        }

        return QuoteRequest.builder()
                .opportunity(opportunities.toDomain(opportunity))
                .memberId(entity.getId().memberId())
                .discountWon(entity.discountWon())
                .build();
    }

    public MemberOpportunityId toId(final Key key) {
        return new MemberOpportunityId(key.opportunityId(), key.memberId());
    }
}
