package kr.system.reselling.shoes.service.member.domain.saga;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.saga.integration.SagaConstants;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.SagaStep;
import kr.system.reselling.shoes.service.member.domain.NotificationDomainService;
import kr.system.reselling.shoes.service.member.domain.MemberSagaHelper;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationEvent;
import kr.system.reselling.shoes.service.member.domain.mapper.NotificationDataMapper;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityPayload;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.delivery.DeliveryOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.DiscordDeliveryTargetRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.MemberRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.NotificationRepository;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemberProfitCalculationSaga implements SagaStep<ProfitCalculationResponse> {
    private final ProductOutboxHelper productOutboxHelper;
    private final OpportunityOutboxHelper opportunityOutboxHelper;
    private final MemberRepository memberRepository;
    private final NotificationDataMapper notificationDataMapper;
    private final NotificationDomainService notificationDomainService;
    private final NotificationRepository notificationRepository;
    private final DiscordDeliveryTargetRepository discordDeliveryTargetRepository;
    private final DeliveryOutboxHelper deliveryOutboxHelper;
    private final MemberSagaHelper memberSagaHelper;
    private final Clock clock;

    @Override
    @Transactional
    public void process(final @NonNull ProfitCalculationResponse response) {
        complete(response);
    }

    @Override
    @Transactional
    public void rollback(final @NonNull ProfitCalculationResponse response) {
        complete(response);
    }

    private void complete(final @NonNull ProfitCalculationResponse response) {
        final Optional<ProductOutboxMessage> loaded = loadStarted(response);
        if (loaded.isEmpty()) return;

        final ProductOutboxMessage current = loaded.get();

        final Member member = memberRepository
                .findById(new MemberId(current.getMemberId()))
                .orElse(null);

        final Notification notification = notificationDataMapper.toNotification(current);
        final DiscordDeliveryTarget target;
        if (response.profitCalculationStatus() == ProfitCalculationStatus.COMPLETED
                && member != null
                && current.getChannel() == NotificationChannel.DISCORD) {
            target = discordDeliveryTargetRepository.findByMemberId(member.getId()).orElse(null);
        } else {
            target = null;
        }

        final NotificationEvent event = notificationDomainService.createNotification(
                notification,
                member,
                response.profitCalculationStatus(),
                response.profit(),
                response.failureMessages(),
                target != null);

        notificationRepository.save(event.getNotification());

        if (event instanceof NotificationCalculatedEvent calculated
                && notification.getStatus() == NotificationStatus.SATISFIED) {
            deliveryOutboxHelper.saveDiscordDelivery(notificationDataMapper.toDiscordDeliveryPayload(
                    calculated,
                    target,
                    response.profitCalculationId()));
        }

        final OpportunityPayload receipt = notificationDataMapper.toOpportunityPayload(event);
        saveReceipt(current, receipt);
        current.setProfitCalculationStatus(response.profitCalculationStatus());
        current.setSagaStatus(
                memberSagaHelper.notificationStatusToSagaStatus(notification.getStatus()));
        current.setProcessedAt(clock.instant());
        productOutboxHelper.save(current);
    }

    private @NonNull Optional<ProductOutboxMessage> loadStarted(final @NonNull ProfitCalculationResponse response) {
        final ProductOutboxMessage outbox = productOutboxHelper
                .getBySagaId(response.sagaId(), SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .orElse(null);
        if (outbox == null) {
            log.warn("Profit calculation response has no ProductOutbox: sagaId={}", response.sagaId());
            return Optional.empty();
        }
        if (outbox.getSagaStatus() != SagaStatus.STARTED) return Optional.empty();

        return Optional.of(outbox);
    }

    private void saveReceipt(
            final @NonNull ProductOutboxMessage message,
            final @NonNull OpportunityPayload payload) {
        opportunityOutboxHelper.saveOpportunityOutboxMessage(
                payload,
                OutboxStatus.STARTED,
                message.getFlowId(),
                message.getMemberId(),
                message.getChannel());
    }
}
