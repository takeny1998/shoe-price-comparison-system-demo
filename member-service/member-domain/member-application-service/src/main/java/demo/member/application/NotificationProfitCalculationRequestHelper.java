package demo.member.application;

import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.domain.entity.Member;
import demo.member.domain.exception.MemberNotFoundException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationProfitCalculationRequestHelper {
    private final MemberRepository members;
    private final ProductOutboxHelper calculations;
    private final OpportunityOutboxHelper receipts;
    private final MemberNotificationTransaction transaction;
    private final NotificationDataMapper mapper = new NotificationDataMapper();

    public void requestCalculation(final CreationRequest request) {
        transaction.execute(() -> {
            if (receipts.replayReceipt(request)) {
                return;
            }
            if (calculations.hasStarted(request)) {
                return;
            }
            final Member member = members.findById(request.memberId()).orElseThrow(
                    () -> new MemberNotFoundException("견적을 요청한 회원이 없습니다. ID=" + request.memberId()));
            calculations.saveRequestOutboxMessage(mapper.toProductPayload(request, member.settings().grade()));
        });
    }
}
