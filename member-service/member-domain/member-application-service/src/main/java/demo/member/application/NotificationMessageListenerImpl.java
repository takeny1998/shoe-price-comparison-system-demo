package demo.member.application;

import demo.member.application.ports.input.NotificationMessageListener;

public final class NotificationMessageListenerImpl implements NotificationMessageListener {
    private final NotificationProfitCalculationRequestHelper helper;
    private final MemberProfitCalculationSaga saga;

    public NotificationMessageListenerImpl(final NotificationProfitCalculationRequestHelper helper,
                                           final MemberProfitCalculationSaga saga) {
        this.helper = helper;
        this.saga = saga;
    }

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
