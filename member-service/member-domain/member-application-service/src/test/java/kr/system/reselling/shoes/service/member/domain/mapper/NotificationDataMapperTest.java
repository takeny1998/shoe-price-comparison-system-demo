package kr.system.reselling.shoes.service.member.domain.mapper;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationFailedEvent;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityPayload;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationDataMapperTest {

    private final NotificationDataMapper mapper = new NotificationDataMapper();

    @Test
    void mapsCalculationIdentifiersAndMemberConditionWithoutNotificationHeaders() {
        final UUID memberId = UUID.randomUUID();
        final UUID flowId = UUID.randomUUID();
        final UUID articleId = UUID.randomUUID();
        final UUID sizeId = UUID.randomUUID();
        final CreationRequest candidate = CreationRequest.builder()
                .memberId(memberId)
                .channel(NotificationChannel.DISCORD)
                .flowId(flowId)
                .profitId(flowId)
                .buyingMarketCode("MUSINSA")
                .buyingMarketProductCode("BUY-1")
                .sellingMarketCode("POIZON")
                .sellingMarketProductCode("SELL-1")
                .articleId(articleId)
                .sizeId(sizeId)
                .build();
        final Member member = Member.builder()
                .email("user@example.com")
                .role(MemberRole.USER)
                .id(new MemberId(memberId))
                .notificationSettings(new NotificationSettings(
                        Map.of(NotificationChannel.DISCORD, true),
                        List.of(new PaymentMethod("카드", "삼성카드")),
                        "MUSINSA", 6, true, Money.ZERO))
                .build();

        final var request = mapper.toProfitCalculationRequest(candidate, member);

        assertThat(request.buyingMarketCode()).isEqualTo("MUSINSA");
        assertThat(request.buyingMarketProductCode()).isEqualTo("BUY-1");
        assertThat(request.sellingMarketCode()).isEqualTo("POIZON");
        assertThat(request.sellingMarketProductCode()).isEqualTo("SELL-1");
        assertThat(request.articleId()).isEqualTo(articleId);
        assertThat(request.sizeId()).isEqualTo(sizeId);
        assertThat(request.condition()).isEqualTo(new Condition(
                "MUSINSA", 6, List.of(new PaymentMethod("카드", "삼성카드")), true));
    }

    @Test
    void createsNotificationFromProductOutboxHeaders() {
        final UUID memberId = UUID.randomUUID();
        final UUID flowId = UUID.randomUUID();
        final ProductOutboxMessage message = ProductOutboxMessage.builder()
                .createdAt(Instant.parse("2026-10-12T00:00:00Z"))
                .id(UUID.randomUUID())
                .outboxStatus(OutboxStatus.STARTED)
                .payload("{}")
                .profitCalculationStatus(ProfitCalculationStatus.PENDING)
                .sagaId(UUID.randomUUID())
                .sagaStatus(SagaStatus.STARTED)
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .memberId(memberId)
                .channel(NotificationChannel.DISCORD)
                .flowId(flowId)
                .build();

        final Notification notification = mapper.toNotification(message);

        assertThat(notification.getMemberId()).isEqualTo(new MemberId(memberId));
        assertThat(notification.getChannel()).isEqualTo(NotificationChannel.DISCORD);
        assertThat(notification.getProfitId()).isEqualTo(flowId);
    }

    @Test
    void mapsCalculatedNotificationToOpportunityPayloadWithNotificationId() {
        final UUID memberId = UUID.randomUUID();
        final UUID profitId = UUID.randomUUID();
        final Instant notificationCreatedAt = Instant.parse("2026-08-31T09:01:00Z");
        final Instant acceptedAt = Instant.parse("2026-08-31T09:01:01Z");
        final Notification notification = notification(memberId, profitId);
        notification.initialize(notificationCreatedAt);
        notification.calculate();
        final NotificationCalculatedEvent event = NotificationCalculatedEvent.builder()
                .notification(notification)
                .profit(new Money(new BigDecimal("1000.00")))
                .createdAt(acceptedAt)
                .build();

        final OpportunityPayload payload = mapper.toOpportunityPayload(event);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.CALCULATED);
        assertThat(payload.getProfitId()).isEqualTo(profitId);
        assertThat(payload.getNotificationId()).isEqualTo(notification.getId().getValue());
        assertThat(payload.getAcceptedAt()).isEqualTo(acceptedAt);
    }

    @Test
    void mapsFailedNotificationToOpportunityPayloadWithoutNotificationId() {
        final UUID memberId = UUID.randomUUID();
        final UUID profitId = UUID.randomUUID();
        final Instant acceptedAt = Instant.parse("2026-08-31T09:03:00Z");
        final Notification notification = notification(memberId, profitId);
        notification.initialize(acceptedAt.minusSeconds(1));
        notification.fail(List.of("not profitable"));
        final NotificationFailedEvent event = NotificationFailedEvent.builder()
                .notification(notification)
                .createdAt(acceptedAt)
                .build();

        final OpportunityPayload payload = mapper.toOpportunityPayload(event);

        assertThat(notification.getId()).isNotNull();
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(payload.getProfitId()).isEqualTo(profitId);
        assertThat(payload.getNotificationId()).isNull();
        assertThat(payload.getAcceptedAt()).isEqualTo(acceptedAt);
    }

    private Notification notification(final UUID memberId, final UUID profitId) {
        return Notification.builder()
                .memberId(new MemberId(memberId))
                .channel(NotificationChannel.DISCORD)
                .profitId(profitId)
                .build();
    }

}
