package demo.product.application;

import demo.product.application.ports.input.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.output.IntegrationApprovalRepository;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductOutbox.ApprovalResponse;
import demo.product.application.ports.output.ProductRepository;
import demo.product.domain.ProductDomainService;
import demo.product.domain.ProductDomainService.ApprovalResult;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.util.List;
import java.util.Optional;

public final class ProductApprovalRequestHelper {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final IntegrationApprovalRepository approvals;
    private final ProductDomainService domain;
    private final ProductOutbox outbox;

    public ProductApprovalRequestHelper(final ProductRepository products, final ObservationRepository observations,
                                        final IntegrationApprovalRepository approvals,
                                        final ProductDomainService domain, final ProductOutbox outbox) {
        this.products = products;
        this.observations = observations;
        this.approvals = approvals;
        this.domain = domain;
        this.outbox = outbox;
    }

    public void acceptIntegration(final ApprovalRequest request) {
        final var previous = outbox.findApprovalResponse(request.sagaId(), false);
        if (previous.isPresent()) {
            outbox.queue(previous.get());
            return;
        }
        final Optional<Observation> requested = observations.findById(request.observationId());
        if (requested.isEmpty()) {
            outbox.saveApprovalResponse(new ApprovalResponse(request.flowId(), request.sagaId(),
                    request.integrationId(), IntegrationApprovalStatus.FAILED, false,
                    List.of("관측을 찾을 수 없습니다.")));
            return;
        }
        final Observation observation = requested.get();
        final Product product = products.findById(observation.productId()).orElseThrow();
        final ApprovalResult result = domain.acceptIntegration(product, observation,
                new IncomingIntegration(request.integrationId(), request.observationId(), request.revision()));
        approvals.save(result.approval());
        outbox.saveApprovalResponse(new ApprovalResponse(request.flowId(), request.sagaId(), request.integrationId(),
                result.approval().status(), false, result.failures()));
    }

    public void cancelIntegration(final ApprovalRequest request) {
        final var previous = outbox.findApprovalResponse(request.sagaId(), true);
        if (previous.isPresent()) {
            outbox.queue(previous.get());
            return;
        }
        final ApprovalResult result = domain.cancelIntegration(
                approvals.findByIntegrationId(request.integrationId()).orElseThrow());
        approvals.save(result.approval());
        outbox.saveApprovalResponse(new ApprovalResponse(request.flowId(), request.sagaId(), request.integrationId(),
                result.approval().status(), true, result.failures()));
    }
}
