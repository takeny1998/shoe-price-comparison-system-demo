package kr.system.reselling.shoes.service.member.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener;
import kr.system.reselling.shoes.service.member.domain.saga.MemberProfitCalculationSaga;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class NotificationMessageListenerImpl implements NotificationMessageListener {

    private final NotificationProfitCalculationRequestHelper requestHelper;

    private final MemberProfitCalculationSaga saga;

    @Override
    public void createNotification(final @NonNull CreationRequest creationRequest) {
        requestHelper.requestCalculation(creationRequest);
    }

    @Override
    @Transactional
    public void onProfitCalculationCompleted(final @NonNull ProfitCalculationResponse response) {
        saga.process(response);
    }

    @Override
    @Transactional
    public void onProfitCalculationFailed(final @NonNull ProfitCalculationResponse response) {
        saga.rollback(response);
    }
}
