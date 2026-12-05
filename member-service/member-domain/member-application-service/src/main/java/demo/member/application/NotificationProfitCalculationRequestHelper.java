package demo.member.application;

import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.CalculationRequest;
import demo.member.application.ports.output.MemberRepository;
import java.util.UUID;

public final class NotificationProfitCalculationRequestHelper {
    private final MemberRepository members;
    private final MemberNotificationStore store;

    public NotificationProfitCalculationRequestHelper(final MemberRepository members, final MemberNotificationStore store) {
        this.members = members;
        this.store = store;
    }

    public void requestCalculation(final NotificationCreationRequest request) {
        if (store.replayOrStarted(request)) {
            return;
        }
        final var member = members.findById(request.memberId()).orElseThrow(
                () -> new IllegalStateException("견적을 요청한 회원이 없습니다."));
        store.start(new CalculationRequest(UUID.randomUUID(), UUID.randomUUID(), request, member.settings().gradeLevel()));
    }
}
