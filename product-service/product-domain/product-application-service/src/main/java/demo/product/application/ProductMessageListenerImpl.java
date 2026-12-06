package demo.product.application;

import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;

import demo.product.application.helper.ProductApprovalRequestHelper;
import demo.product.application.helper.ProductProfitCalculationRequestHelper;

import demo.common.domain.valueobject.MembershipGrade;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import lombok.RequiredArgsConstructor;

import demo.product.application.ports.input.message.listener.ProductMessageListener;

@RequiredArgsConstructor
public final class ProductMessageListenerImpl implements ProductMessageListener {
    private final ProductApprovalRequestHelper approval;
    private final ProductProfitCalculationRequestHelper profit;
    private final ResolutionMessageListenerImpl resolution;
    private final Validator validator;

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
        final Set<ConstraintViolation<ProfitCalculationRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        profit.calculateProfit(request, MembershipGrade.fromLevel(request.gradeLevel()));
    }

    @Override
    public void onReintegrationRequest(final ReintegrationRequest request) {
        resolution.onReintegrationRequest(request);
    }
}
