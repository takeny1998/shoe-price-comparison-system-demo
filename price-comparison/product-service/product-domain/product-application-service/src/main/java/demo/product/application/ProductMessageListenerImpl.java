package demo.product.application;

import demo.product.application.ports.input.message.listener.ProductMessageListener;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductMessageListenerImpl implements ProductMessageListener {
    private final ProductApprovalRequestHelper approval;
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
    public void onReintegrationRequest(final ReintegrationRequest request) {
        resolution.onReintegrationRequest(request);
    }
}
