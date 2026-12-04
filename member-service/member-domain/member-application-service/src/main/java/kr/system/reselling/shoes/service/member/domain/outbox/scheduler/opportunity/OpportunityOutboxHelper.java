package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.opportunity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityPayload;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.OpportunityOutboxRepository;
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

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Slf4j
@Component
@RequiredArgsConstructor
public class OpportunityOutboxHelper {

    private final OpportunityOutboxRepository opportunityOutboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public @NonNull Optional<OpportunityOutboxMessage> getOpportunityOutboxMessageByScope(
            final @NonNull UUID memberId,
            final @NonNull NotificationChannel channel,
            final @NonNull UUID flowId) {
        return opportunityOutboxRepository.findByTypeAndMemberIdAndChannelAndFlowId(
                PROFITABILITY_NOTIFICATION_FLOW_NAME, memberId, channel, flowId);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<OpportunityOutboxMessage> getCompletedOpportunityOutboxMessageByScope(
            final @NonNull UUID memberId,
            final @NonNull NotificationChannel channel,
            final @NonNull UUID flowId) {
        return opportunityOutboxRepository.findByTypeAndMemberIdAndChannelAndFlowIdAndOutboxStatus(
                PROFITABILITY_NOTIFICATION_FLOW_NAME, memberId, channel, flowId, OutboxStatus.COMPLETED);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<List<OpportunityOutboxMessage>> getOpportunityOutboxMessageByOutboxStatus(
            final @NonNull OutboxStatus outboxStatus) {
        return opportunityOutboxRepository.findByTypeAndOutboxStatus(
                PROFITABILITY_NOTIFICATION_FLOW_NAME, outboxStatus);
    }

    @Transactional
    public void saveOpportunityOutboxMessage(final @NonNull OpportunityPayload payload,
                                             final @NonNull OutboxStatus outboxStatus,
                                             final @NonNull UUID flowId,
                                             final @NonNull UUID memberId,
                                             final @NonNull NotificationChannel channel) {
        save(OpportunityOutboxMessage.builder()
                .id(UUID.randomUUID())
                .flowId(flowId)
                .memberId(memberId)
                .channel(channel)
                .createdAt(clock.instant())
                .type(PROFITABILITY_NOTIFICATION_FLOW_NAME)
                .payload(createPayload(payload))
                .outboxStatus(outboxStatus)
                .build());
    }

    @Transactional
    public void updateOutboxMessage(final @NonNull OpportunityOutboxMessage outboxMessage,
                                    final @NonNull OutboxStatus outboxStatus) {
        outboxMessage.setOutboxStatus(outboxStatus);
        if (outboxStatus == OutboxStatus.COMPLETED) {
            outboxMessage.setProcessedAt(clock.instant());
        }
        save(outboxMessage);
        log.info("Opportunity outbox table status is updated as: {}", outboxStatus.name());
    }

    private @NonNull String createPayload(final @NonNull OpportunityPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException exception) {
            throw new MemberApplicationException("Could not create OpportunityPayload json!", exception);
        }
    }

    private void save(final @NonNull OpportunityOutboxMessage outboxMessage) {
        opportunityOutboxRepository.save(outboxMessage);
        log.info("OpportunityOutboxMessage is saved with id: {}", outboxMessage.getId());
    }
}
