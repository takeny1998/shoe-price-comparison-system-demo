package demo.member.application;

import demo.member.domain.exception.MemberNotFoundException;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberCalculationOutbox;
import demo.member.application.ports.output.MemberReceiptOutbox;
import demo.member.application.ports.output.MemberNotificationTransaction;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import java.util.Optional;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationProfitCalculationRequestHelper {
    private final MemberRepository members;
    private final MemberCalculationOutbox calculations;
    private final MemberReceiptOutbox receipts;
    private final MemberNotificationTransaction transaction;

    public void requestCalculation(final NotificationCreationRequest request) {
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
