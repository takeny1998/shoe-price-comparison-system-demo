package demo.member.application.helper;

import demo.member.domain.exception.MemberNotFoundException;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import java.util.Optional;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.domain.entity.Member;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationProfitCalculationRequestHelper {
    private final MemberRepository members;
    private final ProductOutboxRepository calculations;
    private final OpportunityOutboxRepository receipts;
    private final MemberNotificationTransaction transaction;

    public void requestCalculation(final CreationRequest request) {
        transaction.execute(() -> {
            final Optional<Receipt> completed = receipts.findReceipt(request);
            if (completed.isPresent()) {
                receipts.queueReceipt(completed.get());
                return;
            }
            if (calculations.hasStarted(request)) {
                return;
            }
            final Member member = members.findById(request.memberId()).orElseThrow(
                    () -> new MemberNotFoundException("견적을 요청한 회원이 없습니다. ID=" + request.memberId()));
            calculations.start(new CalculationRequest(UUID.randomUUID(), UUID.randomUUID(), request, member.settings().grade()));
        });
    }
}
