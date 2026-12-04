package kr.system.reselling.shoes.service.integration.domain;

import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.ports.input.service.IntegrationApplicationService;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

class IntegrationCreateHelperTest {

    @Test
    void rejectsMissingAndNonPositivePricesBeforeDomainExecution() {
        final IntegrationRepository repository = mock(IntegrationRepository.class);
        final IntegrationDomainService domainService = mock(IntegrationDomainService.class);
        final IntegrationDataMapper mapper = mock(IntegrationDataMapper.class);
        final IntegrationContributionOutboxHelper outbox = mock(IntegrationContributionOutboxHelper.class);
        final IntegrationCreateHelper helper = new IntegrationCreateHelper(repository, domainService, mapper, outbox);
        final IntegrationMessageListener.CreationRequest request = request();
        final ArticleVariant variant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        final Integration missing = Integration.builder()
                .marketId(new ProductMarketId(request.marketCode(), request.marketProductCode()))
                .observationId(new ObservationId(request.observationId()))
                .observedAt(request.observedAt())
                .trackingId(new TrackingId(request.flowId()))
                .tradeType(request.tradeType())
                .validUntil(request.validUntil())
                .lines(List.of(
                        IntegrationLine.builder().articleVariant(variant).build()))
                .build();
        final Integration selling = Integration.builder()
                .marketId(new ProductMarketId(request.marketCode(), request.marketProductCode()))
                .observationId(new ObservationId(request.observationId()))
                .observedAt(request.observedAt())
                .trackingId(new TrackingId(request.flowId()))
                .tradeType(request.tradeType())
                .validUntil(request.validUntil())
                .lines(List.of(
                        IntegrationLine.builder().articleVariant(variant)
                                .maxSellingPrice(new Money(BigDecimal.ZERO)).build()))
                .build();
        final Integration buying = Integration.builder()
                .marketId(new ProductMarketId(request.marketCode(), request.marketProductCode()))
                .observationId(new ObservationId(request.observationId()))
                .observedAt(request.observedAt())
                .trackingId(new TrackingId(request.flowId()))
                .tradeType(request.tradeType())
                .validUntil(request.validUntil())
                .lines(List.of(
                        IntegrationLine.builder().articleVariant(variant)
                                .minBuyingPrice(new Money(BigDecimal.ZERO)).build()))
                .build();
        when(mapper.toIntegration(request)).thenReturn(missing, selling, buying);

        assertThatThrownBy(() -> helper.createIntegration(request))
                .isInstanceOf(IntegrationDomainException.class).hasMessageContaining("판매가 혹은 구매가");
        assertThatThrownBy(() -> helper.createIntegration(request))
                .isInstanceOf(IntegrationDomainException.class).hasMessageContaining("0보다 커야");
        assertThatThrownBy(() -> helper.createIntegration(request))
                .isInstanceOf(IntegrationDomainException.class).hasMessageContaining("0보다 커야");
        final UUID trackingId = UUID.randomUUID();
        final IntegrationApplicationService.CreateCommand command = IntegrationApplicationService.CreateCommand.builder()
                .observationId(request.observationId())
                .revision(request.revision())
                .marketCode(request.marketCode())
                .marketProductCode(request.marketProductCode())
                .tradeType(request.tradeType())
                .observedAt(request.observedAt())
                .validUntil(request.validUntil())
                .lines(List.of()).build();
        when(mapper.toIntegration(command, new TrackingId(trackingId))).thenReturn(missing);
        assertThatThrownBy(() -> helper.createIntegration(command, trackingId))
                .isInstanceOf(IntegrationDomainException.class).hasMessageContaining("판매가 혹은 구매가");
        verifyNoInteractions(domainService, repository, outbox);
    }

    @Test
    void restCreateCarriesRevisionAndUsesTheSameContributionOutboxFlow() {
        final IntegrationRepository integrationRepository = mock(IntegrationRepository.class);
        final Instant now = Instant.parse("2026-09-01T01:00:00Z");
        final IntegrationDomainService integrationDomainService =
                new IntegrationDomainServiceImpl(Clock.fixed(now, ZoneOffset.UTC));
        final IntegrationDataMapper mapper = new IntegrationDataMapper();
        final IntegrationContributionOutboxHelper outboxHelper =
                mock(IntegrationContributionOutboxHelper.class);
        final IntegrationCreateHelper helper = new IntegrationCreateHelper(
                integrationRepository,
                integrationDomainService,
                mapper,
                outboxHelper);
        final UUID trackingId = UUID.randomUUID();
        final UUID articleId = UUID.randomUUID();
        final UUID sizeId = UUID.randomUUID();
        final IntegrationApplicationService.CreateCommand command =
                IntegrationApplicationService.CreateCommand.builder()
                        .observationId(UUID.randomUUID())
                        .revision(9L)
                        .marketCode("POIZON")
                        .marketProductCode("P-2")
                        .tradeType(TradeType.SELLING)
                        .observedAt(Instant.parse("2026-09-01T00:00:00Z"))
                        .validUntil(Instant.parse("2026-09-02T00:00:00Z"))
                        .lines(List.of(IntegrationApplicationService.CreateCommand.Line.builder()
                                .articleId(articleId)
                                .sizeIds(List.of(sizeId))
                                .sellingPrice(new BigDecimal("120"))
                                .buyingPrice(null)
                                .build()))
                        .build();
        final IntegrationCreatedEvent event = helper.createIntegration(command, trackingId);

        final ArgumentCaptor<Integration> saved = ArgumentCaptor.forClass(Integration.class);
        verify(integrationRepository).save(saved.capture());
        assertThat(saved.getValue().getTrackingId().getValue()).isEqualTo(trackingId);
        assertThat(saved.getValue().getObservationId().getValue()).isEqualTo(command.observationId());
        assertThat(saved.getValue().getRevision()).isEqualTo(9L);
        assertThat(saved.getValue().getMarketId().marketCode()).isEqualTo("POIZON");
        assertThat(saved.getValue().getMarketId().marketProductCode()).isEqualTo("P-2");
        assertThat(saved.getValue().getLines()).singleElement().satisfies(line -> {
            assertThat(line.getArticleVariant()).isEqualTo(new ArticleVariant(articleId, sizeId));
            assertThat(line.getMaxSellingPrice().getAmount()).isEqualByComparingTo("120");
            assertThat(line.getMinBuyingPrice()).isNull();
        });
        assertThat(event.getIntegration().getId()).isEqualTo(saved.getValue().getId());
        final ArgumentCaptor<IntegrationContributionEventPayload> payload =
                ArgumentCaptor.forClass(IntegrationContributionEventPayload.class);
        verify(outboxHelper).saveContributionOutboxMessage(
                payload.capture(),
                eq(IntegrationStatus.PENDING),
                eq(SagaStatus.STARTED),
                eq(OutboxStatus.STARTED),
                org.mockito.ArgumentMatchers.any(UUID.class));
        assertThat(payload.getValue().integrationId()).isEqualTo(saved.getValue().getId().getValue());
        assertThat(payload.getValue().observationId()).isEqualTo(command.observationId());
        assertThat(payload.getValue().revision()).isEqualTo(9L);
        assertThat(payload.getValue().lines()).singleElement().satisfies(line -> {
            assertThat(line.articleId()).isEqualTo(articleId);
            assertThat(line.sizeId()).isEqualTo(sizeId);
            assertThat(line.sellingPrice()).isEqualByComparingTo("120");
            assertThat(line.buyingPrice()).isNull();
        });
    }

    private static IntegrationMessageListener.CreationRequest request() {
        return IntegrationMessageListener.CreationRequest.builder()
                .flowId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .revision(4L)
                .marketCode("KREAM")
                .marketProductCode("P-1")
                .tradeType(TradeType.BUYING)
                .observedAt(Instant.parse("2026-09-01T00:00:00Z"))
                .validUntil(Instant.parse("2026-09-02T00:00:00Z"))
                .lines(List.of())
                .build();
    }
}
