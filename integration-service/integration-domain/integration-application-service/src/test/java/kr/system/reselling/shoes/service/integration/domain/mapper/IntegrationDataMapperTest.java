package kr.system.reselling.shoes.service.integration.domain.mapper;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationApprovedEvent;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventLine;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationDataMapperTest {

    private final IntegrationDataMapper mapper = new IntegrationDataMapper();

    @Test
    void fansOutPluralSizeIdsIntoIntegrationLineShellsWithoutInitializingThem() {
        final UUID articleId = UUID.randomUUID();
        final UUID firstSizeId = UUID.randomUUID();
        final UUID secondSizeId = UUID.randomUUID();
        final UUID observationId = UUID.randomUUID();
        final UUID flowId = UUID.randomUUID();
        final Instant observedAt = Instant.parse("2026-08-29T11:00:00Z");
        final IntegrationMessageListener.CreationRequest request = request(
                observationId,
                flowId,
                List.of(IntegrationMessageListener.CreationRequest.Line.builder()
                        .articleId(articleId)
                        .sizeIds(List.of(firstSizeId, secondSizeId))
                        .sellingPrice(null)
                        .buyingPrice(new BigDecimal("80"))
                        .build(),
                        IntegrationMessageListener.CreationRequest.Line.builder()
                        .articleId(articleId)
                        .sizeIds(List.of(firstSizeId))
                        .sellingPrice(null)
                        .buyingPrice(new BigDecimal("70"))
                        .build()));

        final Integration integration = mapper.toIntegration(request);

        assertThat(integration.getTrackingId()).isEqualTo(new TrackingId(flowId));
        assertThat(integration.getRevision()).isEqualTo(6L);
        assertThat(integration.getObservationId()).isEqualTo(new ObservationId(observationId));
        assertThat(integration.getLines()).hasSize(3);
        assertThat(integration.getLines()).extracting(IntegrationLine::getArticleVariant)
                .containsExactly(
                        new ArticleVariant(articleId, firstSizeId),
                        new ArticleVariant(articleId, secondSizeId),
                        new ArticleVariant(articleId, firstSizeId));
        assertThat(integration.getLines()).allSatisfy(line -> {
            assertThat(line.getId()).isNull();
            assertThat(line.getMaxSellingPrice()).isNull();
        });
        assertThat(integration.getLines().get(0).getMinBuyingPrice().getAmount()).isEqualByComparingTo("80");
        assertThat(integration.getLines().get(1).getMinBuyingPrice().getAmount()).isEqualByComparingTo("80");
        assertThat(integration.getLines().get(2).getMinBuyingPrice().getAmount()).isEqualByComparingTo("70");
    }

    @Test
    void approvalPayloadSeparatesIntegrationAttemptAndEventTimes() {
        final Instant observedAt = Instant.parse("2026-08-29T11:00:00Z");
        final Instant integrationCreatedAt = Instant.parse("2026-09-01T10:00:00Z");
        final Instant eventCreatedAt = Instant.parse("2026-09-01T10:00:10Z");
        final Integration integration = Integration.builder()
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .trackingId(new TrackingId(UUID.randomUUID()))
                .id(new IntegrationId(UUID.randomUUID()))
                .observationId(new ObservationId(UUID.randomUUID()))
                .revision(6L)
                .tradeType(TradeType.SELLING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .status(IntegrationStatus.PENDING)
                .createdAt(integrationCreatedAt)
                .lines(List.of())
                .build();

        final var payload = mapper.toApprovalEventPayload(integration, eventCreatedAt);

        assertThat(payload.integrationId()).isEqualTo(integration.getId().getValue());
        assertThat(payload.observationId()).isEqualTo(integration.getObservationId().getValue());
        assertThat(payload.revision()).isEqualTo(6L);
        assertThat(payload.integratedAt()).isEqualTo(integrationCreatedAt);
        assertThat(payload.createdAt()).isEqualTo(eventCreatedAt);
    }

    @Test
    void contributionPayloadMapsIntegrationTimesAndLines() {
        final Instant observedAt = Instant.parse("2026-08-27T01:00:00Z");
        final Instant createdAt = observedAt.plusSeconds(30);
        final Instant eventCreatedAt = observedAt.plusSeconds(60);
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final ProductMarketId marketId = new ProductMarketId("KREAM", "P-1");
        final Integration integration = Integration.builder()
                .trackingId(new TrackingId(UUID.randomUUID()))
                .id(new IntegrationId(UUID.randomUUID()))
                .observationId(observationId)
                .revision(5L)
                .marketId(marketId)
                .tradeType(TradeType.BUYING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .status(IntegrationStatus.APPROVED)
                .createdAt(createdAt)
                .lines(List.of())
                .build();

        final IntegrationContributionEventPayload payload = mapper.toContributionEventPayload(
                IntegrationApprovedEvent.builder()
                        .integration(integration)
                        .createdAt(eventCreatedAt)
                        .build());

        assertThat(payload.observationId()).isEqualTo(observationId.getValue());
        assertThat(payload.revision()).isEqualTo(5L);
        assertThat(payload.marketCode()).isEqualTo("KREAM");
        assertThat(payload.marketProductCode()).isEqualTo("P-1");
        assertThat(payload.observedAt()).isEqualTo(observedAt);
        assertThat(payload.integratedAt()).isEqualTo(createdAt);
        assertThat(payload.integrationStatus()).isEqualTo(IntegrationStatus.APPROVED.name());
        assertThat(payload.createdAt()).isEqualTo(eventCreatedAt);
        assertThat(payload.lines()).isEmpty();

        final UUID articleId = UUID.randomUUID();
        final UUID sizeId = UUID.randomUUID();
        integration.bindLines(List.of(IntegrationLine.builder()
                .articleVariant(new ArticleVariant(articleId, sizeId))
                .minBuyingPrice(new Money(new BigDecimal("100000")))
                .build()));
        final var withLine = mapper.toContributionEventPayload(IntegrationApprovedEvent.builder()
                .integration(integration)
                .createdAt(eventCreatedAt)
                .build());
        assertThat(withLine.lines()).containsExactly(
                new IntegrationContributionEventLine(articleId, sizeId, null, new BigDecimal("100000")));
    }

    private static IntegrationMessageListener.CreationRequest request(
            final UUID observationId,
            final UUID flowId,
            final List<IntegrationMessageListener.CreationRequest.Line> lines) {
        final Instant observedAt = Instant.parse("2026-08-29T11:00:00Z");
        return IntegrationMessageListener.CreationRequest.builder()
                .flowId(flowId)
                .observationId(observationId)
                .revision(6L)
                .marketCode("KREAM")
                .marketProductCode("P-1")
                .tradeType(TradeType.BUYING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .lines(lines)
                .build();
    }
}
