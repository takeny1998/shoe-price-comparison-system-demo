package demo.notification.dataaccess.notification.mapper;

import demo.notification.dataaccess.entity.MemberOpportunityId;
import demo.notification.dataaccess.notification.entity.NotificationEntity;
import demo.notification.dataaccess.outbox.mapper.QuoteRequestDataAccessMapper;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.valueobject.Quote;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class NotificationDataAccessMapper {
    private final QuoteRequestDataAccessMapper requests;

    public NotificationEntity toEntity(final NotificationEvaluatedEvent event) {
        final Notification notification = event.notification();
        final NotificationEntity.NotificationEntityBuilder row = NotificationEntity.builder()
                .id(requests.toId(notification.quote().key()))
                .minimumWon(notification.minimumProfitWon())
                .decision(notification.decision())
                .evaluatedAt(event.occurredAt());
        return switch (notification.quote()) {
            case Quote.Calculated result ->
                    row.netCostWon(result.netCostWon()).profitWon(result.profitWon()).build();
            case Quote.Rejected failure -> row.rejection(failure.reason()).build();
        };
    }

    public Notification toDomain(final NotificationEntity entity) {
        final String reason = entity.rejection();
        return Notification.builder()
                .quote(reason == null
                        ? toCalculated(entity)
                        : Quote.Rejected.builder().key(toKey(entity.getId())).reason(reason).build())
                .minimumProfitWon(entity.minimumWon())
                .decision(entity.decision())
                .build();
    }

    public Quote.Calculated toCalculated(final NotificationEntity entity) {
        final Long netCostWon = entity.netCostWon();
        final Long profitWon = entity.profitWon();
        if (netCostWon == null || profitWon == null) {
            throw new IllegalStateException("계산한 판단에는 실구매가와 수익이 있어야 합니다.");
        }

        return Quote.Calculated.builder()
                .key(toKey(entity.getId())).netCostWon(netCostWon).profitWon(profitWon).build();
    }

    private static Key toKey(final MemberOpportunityId id) {
        return new Key(id.opportunityId(), id.memberId());
    }
}
