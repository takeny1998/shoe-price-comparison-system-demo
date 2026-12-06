package demo.member.application;

import demo.member.domain.exception.MemberNotFoundException;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.CalculationRequest;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationProfitCalculationRequestHelper {
    private final MemberRepository members;
    private final MemberNotificationStore store;

    public void requestCalculation(final NotificationCreationRequest request) {
        if (store.replayOrStarted(request)) {
            return;
        }
        final Member member = members.findById(request.memberId()).orElseThrow(
                () -> new MemberNotFoundException("견적을 요청한 회원이 없습니다. ID=" + request.memberId()));
        store.start(new CalculationRequest(UUID.randomUUID(), UUID.randomUUID(), request, member.settings().grade()));
    }
}
