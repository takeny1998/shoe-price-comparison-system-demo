package kr.system.reselling.shoes.service.integration.domain.mapper;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationEvent;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventLine;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.IntegrationApprovalEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationEventPayload;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.ports.input.service.IntegrationApplicationService;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class IntegrationDataMapper {

    public @NonNull Integration toIntegration(
            final IntegrationMessageListener.@NonNull CreationRequest request) {
        return Integration.builder()
                .trackingId(new TrackingId(request.flowId()))
                .observationId(new ObservationId(request.observationId()))
                .revision(request.revision())
                .marketId(new ProductMarketId(
                        request.marketCode(),
                        request.marketProductCode()))
                .tradeType(request.tradeType())
                .validUntil(request.validUntil())
                .observedAt(request.observedAt())
                .lines(request.lines().stream()
                        .flatMap(line -> line.sizeIds().stream()
                                .map(sizeId -> toIntegrationLineShell(
                                        line.articleId(),
                                        line.sellingPrice(),
                                        line.buyingPrice(),
                                        sizeId)))
                        .toList())
                .build();
    }

    public @NonNull Integration toIntegration(
            final IntegrationApplicationService.@NonNull CreateCommand command,
            final @NonNull TrackingId trackingId) {
        return Integration.builder()
                .trackingId(trackingId)
                .observationId(new ObservationId(command.observationId()))
                .revision(command.revision())
                .marketId(new ProductMarketId(
                        command.marketCode(),
                        command.marketProductCode()))
                .tradeType(command.tradeType())
                .validUntil(command.validUntil())
                .observedAt(command.observedAt())
                .lines(command.lines().stream()
                        .flatMap(line -> line.sizeIds().stream()
                                .map(sizeId -> toIntegrationLineShell(
                                        line.articleId(),
                                        line.sellingPrice(),
                                        line.buyingPrice(),
                                        sizeId)))
                        .toList())
                .build();
    }

    private static @NonNull IntegrationLine toIntegrationLineShell(
            final @NonNull UUID articleId,
            final @Nullable BigDecimal sellingPrice,
            final @Nullable BigDecimal buyingPrice,
            final @NonNull UUID sizeId) {
        return IntegrationLine.builder()
                .articleVariant(new ArticleVariant(articleId, sizeId))
                .maxSellingPrice(sellingPrice == null
                        ? null
                        : new Money(sellingPrice))
                .minBuyingPrice(buyingPrice == null
                        ? null
                        : new Money(buyingPrice))
                .build();
    }

    public IntegrationApplicationService.IntegrationFindResult toFindResult(final @NonNull Integration integration) {
        return new IntegrationApplicationService.IntegrationFindResult(
                integration.getId().getValue(),
                integration.getObservationId().getValue(),
                integration.getStatus(),
                integration.getValidUntil(),
                integration.getObservedAt(),
                integration.getCreatedAt(),
                integration.getLines().stream().map(IntegrationDataMapper::toFindLine).toList()
        );
    }

    public IntegrationApplicationService.CreateResult toCreateResult(
            final @NonNull IntegrationCreatedEvent createdEvent) {
        final Integration integration = createdEvent.getIntegration();
        return new IntegrationApplicationService.CreateResult(
                integration.getId().getValue(),
                integration.getTrackingId().getValue(),
                integration.getStatus(),
                createdEvent.getCreatedAt());
    }

    public @NonNull IntegrationContributionEventPayload toContributionEventPayload(final @NonNull IntegrationEvent integrationEvent) {
        final Integration integration = integrationEvent.getIntegration();
        return IntegrationContributionEventPayload.builder()
                .integrationId(integration.getId().getValue())
                .observationId(integration.getObservationId().getValue())
                .revision(integration.getRevision())
                .marketCode(integration.getMarketId().marketCode())
                .marketProductCode(integration.getMarketId().marketProductCode())
                .observedAt(integration.getObservedAt())
                .integratedAt(integration.getCreatedAt())
                .validUntil(integration.getValidUntil())
                .integrationStatus(integration.getStatus().name())
                .lines(toContributionEventLines(integration))
                .createdAt(integrationEvent.getCreatedAt())
                .build();
    }

    public @NonNull IntegrationApprovalEventPayload toApprovalEventPayload(
            final @NonNull Integration integration,
            final @NonNull Instant createdAt) {
        return IntegrationApprovalEventPayload.builder()
                .integrationId(integration.getId().getValue())
                .observationId(integration.getObservationId().getValue())
                .revision(integration.getRevision())
                .productIntegrationStatus(integration.getStatus().name())
                .integratedAt(integration.getCreatedAt())
                .createdAt(createdAt)
                .build();
    }

    public @NonNull ObservationEventPayload toObservationEventPayload(
            final @NonNull IntegrationCreatedEvent createdEvent) {
        final Integration integration = createdEvent.getIntegration();
        return ObservationEventPayload.builder()
                .integrationId(integration.getId().getValue())
                .integrationStatus(integration.getStatus().name())
                .createdAt(createdEvent.getCreatedAt())
                .build();
    }

    private static IntegrationApplicationService.IntegrationFindResult.Line toFindLine(final @NonNull IntegrationLine line) {
        return new IntegrationApplicationService.IntegrationFindResult.Line(
                line.getId().getValue(),
                line.getArticleVariant().articleId(),
                line.getArticleVariant().sizeId(),
                Money.getNullableAmount(line.getMaxSellingPrice()),
                Money.getNullableAmount(line.getMinBuyingPrice()));
    }

    private static @NonNull List<IntegrationContributionEventLine> toContributionEventLines(final @NonNull Integration integration) {
        return integration.getLines().stream()
                .map(line -> IntegrationContributionEventLine.builder()
                        .articleId(line.getArticleVariant().articleId())
                        .sizeId(line.getArticleVariant().sizeId())
                        .sellingPrice(Money.getNullableAmount(line.getMaxSellingPrice()))
                        .buyingPrice(Money.getNullableAmount(line.getMinBuyingPrice()))
                        .build())
                .toList();
    }
}
