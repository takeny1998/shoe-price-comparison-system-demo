package demo.product.application.mapper;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import demo.product.application.outbox.model.member.MemberOutboxMessage.ProfitResponse;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.ObservationFindResult;
import demo.product.domain.entity.Observation;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import demo.product.domain.entity.Product;
import java.util.List;
import java.util.Optional;

public final class ProductDataMapper {
    public CollectionReceipt toCollectionReceipt(final Observation observation) {
        return CollectionReceipt.builder()
                .productId(observation.productId())
                .observationId(observation.id())
                .build();
    }

    public IncomingIntegration toIncomingIntegration(final ApprovalRequest request) {
        return IncomingIntegration.builder()
                .integrationId(request.integrationId())
                .observationId(request.observationId())
                .revision(request.revision())
                .build();
    }

    public Product toProduct(final CollectionCommand command) {
        return Product.builder().currentObservationId(Optional.empty())
                .market(command.market())
                .tradeType(command.tradeType())
                .build();
    }

    public Observation toObservation(final CollectionCommand command, final ProductId productId) {
        return Observation.builder().catalogEntryId(Optional.empty())
                .id(command.observationId())
                .productId(productId)
                .observedPrice(command.price())
                .observedAt(command.observedAt())
                .validUntil(command.validUntil())
                .build();
    }

    public ObservationFindResult toObservationResult(final Observation observation) {
        return ObservationFindResult.builder()
                .productId(observation.productId())
                .observationId(observation.id())
                .price(observation.observedPrice())
                .observedAt(observation.observedAt())
                .validUntil(observation.validUntil())
                .revision(observation.revision())
                .catalogEntryId(observation.catalogEntryId())
                .build();
    }

    public IntegrationRequest toIntegrationRequest(final ReintegrationRequest request, final Product product,
                                                   final Observation observation) {
        return IntegrationRequest.builder()
                .flowId(request.flowId())
                .productId(product.productId())
                .observationId(observation.id())
                .revision(observation.revision())
                .catalogEntryId(request.catalogEntryId())
                .market(product.market())
                .tradeType(product.tradeType())
                .price(observation.observedPrice())
                .observedAt(observation.observedAt())
                .integratedAt(request.changedAt())
                .validUntil(observation.validUntil())
                .build();
    }

    public ApprovalResponse toApprovalResponse(final ApprovalRequest request, final IntegrationApprovalStatus status,
                                               final boolean cancellation, final List<String> failures) {
        return ApprovalResponse.builder()
                .flowId(request.flowId())
                .sagaId(request.sagaId())
                .integrationId(request.integrationId())
                .status(status)
                .cancellation(cancellation)
                .failures(failures)
                .build();
    }

    public ProfitResponse toProfitResponse(final ProfitCalculationRequest request, final ProfitCalculationStatus status,
                                           final Optional<Money> profit, final List<String> failures) {
        return ProfitResponse.builder()
                .flowId(request.flowId())
                .sagaId(request.sagaId())
                .profitId(request.profitId())
                .memberId(request.memberId())
                .status(status)
                .profit(profit)
                .failures(failures)
                .build();
    }
}
