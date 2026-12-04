package kr.system.reselling.shoes.service.member.domain.mapper;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationEvent;
import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DiscordDeliveryPayload;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityPayload;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProfitCalculationRequest;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import kr.system.reselling.shoes.domain.valueobject.MemberId;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class NotificationDataMapper {

    public @NonNull ProfitCalculationRequest toProfitCalculationRequest(final @NonNull CreationRequest candidate, final @NonNull Member member) {
        final var settings = member.getNotificationSettings();
        return new ProfitCalculationRequest(
                candidate.buyingMarketCode(),
                candidate.buyingMarketProductCode(),
                candidate.sellingMarketCode(),
                candidate.sellingMarketProductCode(),
                candidate.articleId(),
                candidate.sizeId(),
                new Condition(
                        settings.gradeMarketCode(),
                        settings.gradeLevel(),
                        settings.availablePaymentMethods(),
                        settings.includeEarningBenefits()));
    }

    public @NonNull Notification toNotification(final @NonNull ProductOutboxMessage message) {
        return Notification.builder()
                .memberId(new MemberId(message.getMemberId()))
                .channel(message.getChannel())
                .profitId(message.getFlowId())
                .build();
    }

    public @NonNull DiscordDeliveryPayload toDiscordDeliveryPayload(
            final @NonNull NotificationCalculatedEvent event,
            final @NonNull DiscordDeliveryTarget target,
            final @Nullable UUID profitCalculationId) {
        final Notification notification = event.getNotification();
        return new DiscordDeliveryPayload(
                notification.getId().getValue(),
                profitCalculationId,
                event.getProfit().getAmount(),
                notification.getCreatedAt(),
                new DiscordDeliveryPayload.DiscordRecipientPayload(
                        target.discordUserId(),
                        target.dmChannelId())
        );
    }

    public @NonNull OpportunityPayload toOpportunityPayload(final @NonNull NotificationEvent event) {
        final Notification notification = event.getNotification();
        final UUID notificationId = switch (notification.getStatus()) {
            case CALCULATED, SATISFIED -> notification.getId().getValue();
            case FAILED -> null;
            case PENDING -> throw new MemberApplicationException(
                    "완료되지 않은 Notification은 Opportunity 응답으로 변환할 수 없습니다.");
        };
        return OpportunityPayload.builder()
                .profitId(notification.getProfitId())
                .notificationId(notificationId)
                .acceptedAt(event.getCreatedAt())
                .build();
    }
}
