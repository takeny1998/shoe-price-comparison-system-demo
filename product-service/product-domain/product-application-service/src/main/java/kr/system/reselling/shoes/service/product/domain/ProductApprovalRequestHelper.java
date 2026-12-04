package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationApprovalEvent;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.IntegrationApprovalRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProductApprovalRequestHelper {

    private final ObservationRepository observationRepository;
    private final ProductRepository productRepository;
    private final IntegrationApprovalRepository integrationApprovalRepository;
    private final ProductDomainService productDomainService;
    private final ProductDataMapper productDataMapper;
    private final IntegrationOutboxHelper integrationOutboxHelper;
    private final ProductApprovalResponseMessagePublisher responseMessagePublisher;
    private final Clock clock;

    @Transactional
    public void acceptIntegration(final @NonNull ApprovalRequest request) {
        final Optional<IntegrationOutboxMessage> completed = integrationOutboxHelper
                .getCompletedApprovalResponseBySagaIdAndApprovalStatus(
                        request.sagaId(), IntegrationApprovalStatus.APPROVED)
                .or(() -> integrationOutboxHelper
                        .getCompletedApprovalResponseBySagaIdAndApprovalStatus(
                                request.sagaId(), IntegrationApprovalStatus.FAILED));
        if (completed.isPresent()) {
            responseMessagePublisher.publish(completed.get(), integrationOutboxHelper::updateOutboxMessage);
            return;
        }

        final Optional<Observation> requested = observationRepository.findById(
                new ObservationId(request.observationId()));
        if (requested.isEmpty()) {
            final IntegrationEventPayload payload = productDataMapper
                    .toStaleProductIntegrationEventPayload(request, clock.instant());
            integrationOutboxHelper.saveResponseOutboxMessage(
                    payload,
                    IntegrationApprovalStatus.FAILED,
                    OutboxStatus.STARTED,
                    request.sagaId());
            return;
        }

        final Observation observation = requested.get();
        final Product product = productRepository.findByIdForUpdate(observation.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found for Observation: "
                                + observation.getProductId().getValue()));
        final List<String> failureMessages = new ArrayList<>();
        final IncomingIntegration incomingIntegration = productDataMapper.toIncomingIntegration(request);

        final IntegrationApprovalEvent event = productDomainService
                .acceptIntegration(product, observation, incomingIntegration, failureMessages);

        integrationApprovalRepository.save(event.getIntegrationApproval());
        final IntegrationEventPayload payload = productDataMapper.toIntegrationEventPayload(event);
        integrationOutboxHelper.saveResponseOutboxMessage(
                payload,
                payload.integrationApprovalStatus(),
                OutboxStatus.STARTED,
                request.sagaId()
        );
    }

    @Transactional
    public void cancelIntegration(final @NonNull ApprovalRequest request) {
        final Optional<IntegrationOutboxMessage> completed = integrationOutboxHelper
                .getCompletedApprovalResponseBySagaIdAndApprovalStatus(request.sagaId(), IntegrationApprovalStatus.CANCELLED);
        if (completed.isPresent()) {
            responseMessagePublisher.publish(completed.get(), integrationOutboxHelper::updateOutboxMessage);
            return;
        }

        final IntegrationApproval approval = findApproval(request.integrationId());
        final List<String> failureMessages = new ArrayList<>();
        final IntegrationApprovalEvent event = productDomainService.cancelIntegration(approval, failureMessages);

        integrationApprovalRepository.save(event.getIntegrationApproval());
        final IntegrationEventPayload payload = productDataMapper.toIntegrationEventPayload(event);
        integrationOutboxHelper.saveResponseOutboxMessage(
                payload,
                payload.integrationApprovalStatus(),
                OutboxStatus.STARTED,
                request.sagaId()
        );
    }

    private @NonNull IntegrationApproval findApproval(final @NonNull UUID integrationId) {
        final IntegrationId id = new IntegrationId(integrationId);
        return integrationApprovalRepository
                .findByIntegrationId(id)
                .orElseThrow(() -> new ProductNotFoundException(
                        "IntegrationAcceptance not found: %s".formatted(integrationId)));
    }

}
