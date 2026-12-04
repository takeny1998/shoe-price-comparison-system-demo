package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProfitCalculationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
public class ProductMessageListenerImpl implements ProductMessageListener {

    private final ProductApprovalRequestHelper productApprovalRequestHelper;

    private final ProductProfitCalculationRequestHelper profitCalculationRequestHelper;

    private final ResolutionMessageListenerImpl resolutionListener;

    @Override
    public void approveIntegration(final @NonNull ApprovalRequest approvalRequest) {
        productApprovalRequestHelper.acceptIntegration(approvalRequest);
    }

    @Override
    public void cancelIntegration(final @NonNull ApprovalRequest cancellationRequest) {
        productApprovalRequestHelper.cancelIntegration(cancellationRequest);
    }

    @Override
    public void calculateProfit(final @NonNull ProfitCalculationRequest request) {
        profitCalculationRequestHelper.calculateProfit(request);
    }

    @Override
    public void onReintegrationRequest(final @NonNull ReintegrationRequest request) {
        resolutionListener.onReintegrationRequest(request);
    }
}
