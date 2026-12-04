package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.subscriptionchannel;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelPayload;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.SubscriptionChannelOutboxRepository;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.member.FlowConstants.MEMBER_SUBSCRIPTION_CHANNEL_FLOW_NAME;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionChannelOutboxHelper {

    private final SubscriptionChannelOutboxRepository subscriptionChannelOutboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Optional<SubscriptionChannelOutboxMessage> getCompletedSubscriptionChannelOutboxMessageByFlowId(
            final @NonNull UUID flowId) {
        return subscriptionChannelOutboxRepository.findByTypeAndFlowIdAndOutboxStatus(
                MEMBER_SUBSCRIPTION_CHANNEL_FLOW_NAME, flowId, OutboxStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public Optional<List<SubscriptionChannelOutboxMessage>> getSubscriptionChannelOutboxMessageByOutboxStatus(
            final @NonNull OutboxStatus outboxStatus) {
        return subscriptionChannelOutboxRepository.findByTypeAndOutboxStatus(
                MEMBER_SUBSCRIPTION_CHANNEL_FLOW_NAME, outboxStatus);
    }

    @Transactional
    public void deleteSubscriptionChannelOutboxMessageByOutboxStatus(final @NonNull OutboxStatus outboxStatus) {
        subscriptionChannelOutboxRepository.deleteByTypeAndOutboxStatus(
                MEMBER_SUBSCRIPTION_CHANNEL_FLOW_NAME, outboxStatus);
    }

    @Transactional
    public void saveSubscriptionChannelOutboxMessage(final @NonNull SubscriptionChannelPayload payload,
                                                     final @NonNull OutboxStatus outboxStatus,
                                                     final @NonNull UUID flowId) {
        save(SubscriptionChannelOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(flowId)
                .createdAt(clock.instant())
                .type(MEMBER_SUBSCRIPTION_CHANNEL_FLOW_NAME)
                .payload(createPayload(payload))
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull SubscriptionChannelOutboxMessage outboxMessage,
                                    final @NonNull OutboxStatus outboxStatus) {
        outboxMessage.setOutboxStatus(outboxStatus);
        if (outboxStatus == OutboxStatus.COMPLETED) {
            outboxMessage.setProcessedAt(clock.instant());
        }
        save(outboxMessage);
        log.info("Subscription channel outbox table status is updated as: {}", outboxStatus.name());
    }

    private @NonNull String createPayload(final @NonNull SubscriptionChannelPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            log.error("Could not create SubscriptionChannelPayload json!", exception);
            throw new MemberApplicationException("Could not create SubscriptionChannelPayload json!", exception);
        }
    }

    private void save(final @NonNull SubscriptionChannelOutboxMessage outboxMessage) {
        subscriptionChannelOutboxRepository.save(outboxMessage);
        log.info("SubscriptionChannelOutboxMessage is saved with id: {}", outboxMessage.getId());
    }
}
