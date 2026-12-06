package demo.member.application;

import lombok.RequiredArgsConstructor;

import demo.member.application.ports.input.NotificationMessageListener;

@RequiredArgsConstructor
public final class NotificationMessageListenerImpl implements NotificationMessageListener {
    private final NotificationProfitCalculationRequestHelper helper;
    private final MemberProfitCalculationSaga saga;

    @Override
    public void createNotification(final NotificationCreationRequest request) {
        helper.requestCalculation(request);
    }

    @Override
    public void onProfitCalculationCompleted(final ProfitCalculationResponse response) {
        saga.complete(response);
    }

    @Override
    public void onProfitCalculationFailed(final ProfitCalculationResponse response) {
        saga.complete(response);
    }
}
