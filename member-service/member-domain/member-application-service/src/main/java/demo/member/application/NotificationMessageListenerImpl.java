package demo.member.application;

import demo.member.application.helper.NotificationProfitCalculationRequestHelper;
import demo.member.application.saga.MemberProfitCalculationSaga;

import lombok.RequiredArgsConstructor;

import demo.member.application.ports.input.message.listener.NotificationMessageListener;

@RequiredArgsConstructor
public final class NotificationMessageListenerImpl implements NotificationMessageListener {
    private final NotificationProfitCalculationRequestHelper helper;
    private final MemberProfitCalculationSaga saga;

    @Override
    public void createNotification(final CreationRequest request) {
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
