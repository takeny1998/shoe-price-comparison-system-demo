package demo.product.application;

import lombok.RequiredArgsConstructor;

import demo.product.application.ports.input.ProductMessageListener;

@RequiredArgsConstructor
public final class ProductMessageListenerImpl implements ProductMessageListener {
    private final ProductApprovalRequestHelper approval;
    private final ProductProfitCalculationRequestHelper profit;
    private final ResolutionMessageListenerImpl resolution;

    @Override
    public void approveIntegration(final ApprovalRequest request) {
        approval.acceptIntegration(request);
    }

    @Override
    public void cancelIntegration(final ApprovalRequest request) {
        approval.cancelIntegration(request);
    }

    @Override
    public void calculateProfit(final ProfitCalculationRequest request) {
        profit.calculateProfit(request);
    }

    @Override
    public void onReintegrationRequest(final ReintegrationRequest request) {
        resolution.onReintegrationRequest(request);
    }
}
