package demo.product.application.helper;

import demo.product.domain.exception.ProductNotFoundException;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.output.repository.IntegrationApprovalRepository;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.ProductDomainService;
import demo.product.domain.event.IntegrationApprovalEvent;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalRequestHelper {
    private final ProductRepository products;
    private final ObservationRepository observations;
    private final IntegrationApprovalRepository approvals;
    private final ProductDomainService domain;
    private final IntegrationOutboxRepository outbox;
    private final ProductTransaction transaction;

    public void acceptIntegration(final ApprovalRequest request) {
        transaction.execute(() -> {
            final Optional<Transmission> previous = outbox.findApprovalResponse(request.sagaId(), false);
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
            final Product product = products.findById(observation.productId()).orElseThrow(
                    () -> new ProductNotFoundException("관측의 상품을 찾을 수 없습니다. ID=" + observation.productId()));
            final IntegrationApprovalEvent result = domain.acceptIntegration(product, observation,
                    new IncomingIntegration(request.integrationId(), request.observationId(), request.revision()));
            approvals.save(result.approval());
            outbox.saveApprovalResponse(new ApprovalResponse(request.flowId(), request.sagaId(), request.integrationId(),
                    result.approval().status(), false, result.failureMessages()));
        });
    }

    public void cancelIntegration(final ApprovalRequest request) {
        transaction.execute(() -> {
            final Optional<Transmission> previous = outbox.findApprovalResponse(request.sagaId(), true);
            if (previous.isPresent()) {
                outbox.queue(previous.get());
                return;
            }
            final IntegrationApprovalEvent result = domain.cancelIntegration(
                    approvals.findByIntegrationId(request.integrationId()).orElseThrow(() ->
                            new ProductNotFoundException("통합 승인 기록을 찾을 수 없습니다. ID=" + request.integrationId())));
            approvals.save(result.approval());
            outbox.saveApprovalResponse(new ApprovalResponse(request.flowId(), request.sagaId(), request.integrationId(),
                    result.approval().status(), true, result.failureMessages()));
        });
    }
}
