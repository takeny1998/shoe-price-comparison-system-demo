package demo.product.application;

import demo.product.application.ports.input.ProductMessageListener;

public final class ProductMessageListenerImpl implements ProductMessageListener {
    private final ProductApprovalRequestHelper approval;
    private final ProductProfitCalculationRequestHelper profit;
    private final ResolutionMessageListenerImpl resolution;

    public ProductMessageListenerImpl(final ProductApprovalRequestHelper approval,
                                      final ProductProfitCalculationRequestHelper profit,
                                      final ResolutionMessageListenerImpl resolution) {
        this.approval = approval;
        this.profit = profit;
        this.resolution = resolution;
    }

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
