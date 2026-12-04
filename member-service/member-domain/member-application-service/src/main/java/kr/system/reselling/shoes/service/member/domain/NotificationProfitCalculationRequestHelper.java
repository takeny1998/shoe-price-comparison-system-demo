package kr.system.reselling.shoes.service.member.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.mapper.NotificationDataMapper;
import kr.system.reselling.shoes.service.member.domain.exception.MemberNotFoundException;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProfitCalculationRequest;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class NotificationProfitCalculationRequestHelper {
    private final OpportunityOutboxHelper opportunityOutboxHelper;
    private final OpportunityResponseMessagePublisher opportunityPublisher;
    private final ProductOutboxHelper productOutboxHelper;
    private final MemberRepository memberRepository;
    private final NotificationDataMapper notificationDataMapper;

    @Transactional
    public void requestCalculation(final @NonNull CreationRequest candidate) {
        final var receipt = opportunityOutboxHelper.getOpportunityOutboxMessageByScope(
                candidate.memberId(), candidate.channel(), candidate.flowId());
        if (receipt.isPresent()) {
            replayIfCompleted(receipt.get());
            return;
        }

        if (productOutboxHelper.getByMemberChannelFlow(
                candidate.memberId(), candidate.channel(), candidate.flowId()).isPresent()) {
            return;
        }

        final Member member = memberRepository.findById(
                        new MemberId(candidate.memberId()))
                .orElseThrow(() -> new MemberNotFoundException(
                        "Member를 찾을 수 없습니다. memberId=" + candidate.memberId()));
        final ProfitCalculationRequest request = notificationDataMapper.toProfitCalculationRequest(candidate, member);
        productOutboxHelper.saveRequestOutboxMessage(candidate, request);
    }

    private void replayIfCompleted(final @NonNull OpportunityOutboxMessage message) {
        if (message.getOutboxStatus() == OutboxStatus.COMPLETED) {
            opportunityPublisher.publish(message, opportunityOutboxHelper::updateOutboxMessage);
        }
    }
}
