package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.mapper.ResolutionDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.CatalogResolutionMessageListener.ResolutionCreatedRequest;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.CatalogEntryRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ProductOutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class CatalogResolutionMessageListenerImplTest {

    private static final Instant NOW = Instant.parse("2026-10-14T02:03:04Z");

    private final ResolutionRepository resolutionRepository = mock(ResolutionRepository.class);
    private final CatalogEntryRepository catalogEntryRepository = mock(CatalogEntryRepository.class);
    private final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final ProductOutboxHelper outboxHelper = new ProductOutboxHelper(
            outboxRepository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final CatalogResolutionMessageListenerImpl listener = new CatalogResolutionMessageListenerImpl(
            resolutionRepository,
            catalogEntryRepository,
            outboxHelper,
            eventPublisher,
            new ResolutionDataMapper());

    @Test
    void createsArticleUsingProductResolutionIdAndPublishesInitialPendingState() {
        final ResolutionCreatedRequest request = request("ARTICLE", BrandCode.NIKE, "Air Max");
        stubLoadAsNew();
        when(catalogEntryRepository.findAllMatched(anyList())).thenReturn(List.of());

        listener.onResolutionCreated(request);

        final Resolution saved = captureSavedResolution();
        assertThat(saved.getId().getValue()).isEqualTo(request.resolutionId());
        assertThat(saved.getVariant()).isInstanceOf(ResolutionVariant.Article.class);
        assertThat(saved.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        final ResolutionEventPayload state = captureStatePayload();
        assertThat(state.resolutionId()).isEqualTo(request.resolutionId());
        assertThat(state.resolutionType()).isEqualTo("ARTICLE");
        assertThat(state.brandCode()).isEqualTo(BrandCode.NIKE);
        assertThat(state.status()).isEqualTo(ResolutionStatus.PENDING);
        assertThat(state.candidateCount()).isZero();
        assertThat(state.pendingCount()).isZero();
        assertThat(state.changedAt()).isEqualTo(NOW);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void createsSizeUsingProductResolutionId() {
        final ResolutionCreatedRequest request = request("SIZE", null, "US 9");
        stubLoadAsNew();
        when(catalogEntryRepository.findAllMatched(anyList())).thenReturn(List.of());

        listener.onResolutionCreated(request);

        final Resolution saved = captureSavedResolution();
        assertThat(saved.getId().getValue()).isEqualTo(request.resolutionId());
        assertThat(saved.getVariant()).isInstanceOf(ResolutionVariant.Size.class);
        assertThat(saved.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        final ResolutionEventPayload state = captureStatePayload();
        assertThat(state.resolutionId()).isEqualTo(request.resolutionId());
        assertThat(state.resolutionType()).isEqualTo("SIZE");
        assertThat(state.brandCode()).isNull();
        assertThat(state.status()).isEqualTo(ResolutionStatus.PENDING);
        assertThat(state.sizeCatalogEntryIds()).isEmpty();
    }

    @Test
    void sameLogicalKeyAndIdIsAnIdempotentNoOp() {
        final ResolutionCreatedRequest request = request("ARTICLE", BrandCode.NIKE, "Air Max");
        final Resolution existing = resolution(request);
        when(resolutionRepository.load(any())).thenReturn(existing);

        listener.onResolutionCreated(request);

        verify(resolutionRepository, never()).saveAll(anyList());
        verifyNoInteractions(catalogEntryRepository, outboxRepository, eventPublisher);
    }

    @Test
    void rejectsDifferentIdForAnExistingLogicalKey() {
        final ResolutionCreatedRequest request = request("ARTICLE", BrandCode.NIKE, "Air Max");
        final Resolution existing = resolution(request);
        when(resolutionRepository.load(any())).thenReturn(existing);

        assertThatThrownBy(() -> listener.onResolutionCreated(new ResolutionCreatedRequest(
                request.eventId(), fixtureId(2), request.resolutionType(), request.resolutionText(),
                request.brandCode(), request.createdAt())))
                .isInstanceOf(CatalogDomainException.class)
                .hasMessage("동일 논리 키의 ResolutionId가 일치하지 않습니다.");

        verify(resolutionRepository, never()).saveAll(anyList());
        verifyNoInteractions(catalogEntryRepository, outboxRepository, eventPublisher);
    }

    @Test
    void candidateIsJudgedAndCurrentResolvedStateIsPublished() {
        final ResolutionCreatedRequest request = request("ARTICLE", BrandCode.NIKE, "Nike Air Max");
        stubLoadAsNew();
        when(catalogEntryRepository.findAllMatched(anyList())).thenReturn(List.of(articleCandidate("Air Max")));

        listener.onResolutionCreated(request);

        final Resolution saved = captureSavedResolution();
        assertThat(saved.getBindings()).hasSize(1);
        assertThat(saved.getBindings().getFirst().getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(saved.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        final ResolutionEventPayload payload = captureStatePayload();
        assertThat(payload.resolutionId()).isEqualTo(request.resolutionId());
        assertThat(payload.status()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(payload.articleCatalogEntryId()).isEqualTo(saved.getBindings().getFirst().getCatalogEntryId().getValue());
        assertThat(payload.candidateCount()).isEqualTo(1);
        assertThat(payload.resolvedCount()).isEqualTo(1);
        verify(eventPublisher).publishEvent(any(ResolutionGroupMessageListener.ResolutionBindingsAdded.class));
    }

    @Test
    void outboxFailureEscapesAfterResolutionSaveBeforeGroupEvent() {
        final ProductOutboxHelper failingOutbox = mock(ProductOutboxHelper.class);
        final CatalogResolutionMessageListenerImpl failingListener = new CatalogResolutionMessageListenerImpl(
                resolutionRepository, catalogEntryRepository, failingOutbox,
                eventPublisher, new ResolutionDataMapper());
        final ResolutionCreatedRequest request = request("SIZE", null, "US 9");
        stubLoadAsNew();
        when(catalogEntryRepository.findAllMatched(anyList())).thenReturn(List.of());
        final IllegalStateException failure = new IllegalStateException("outbox insert failed");
        when(failingOutbox.toPayload(any(Resolution.class))).thenReturn(mock(ResolutionEventPayload.class));
        doThrow(failure).when(failingOutbox).saveAll(anyList());

        assertThatThrownBy(() -> failingListener.onResolutionCreated(request)).isSameAs(failure);

        verify(resolutionRepository).saveAll(anyList());
        verifyNoInteractions(eventPublisher);
    }

    private ResolutionEventPayload captureStatePayload() {
        @SuppressWarnings("unchecked")
        final ArgumentCaptor<List<ProductOutboxMessage>> captor = ArgumentCaptor.forClass(
                (Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(outboxRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        return objectMapper.readValue(captor.getValue().getFirst().getPayload(), ResolutionEventPayload.class);
    }

    private void stubLoadAsNew() {
        when(resolutionRepository.load(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Resolution captureSavedResolution() {
        @SuppressWarnings("unchecked")
        final ArgumentCaptor<List<Resolution>> captor = ArgumentCaptor.forClass(
                (Class<List<Resolution>>) (Class<?>) List.class);
        verify(resolutionRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        return captor.getValue().getFirst();
    }

    private static ResolutionCreatedRequest request(
            final String type,
            final BrandCode brandCode,
            final String text) {
        return new ResolutionCreatedRequest(
                fixtureId(90),
                fixtureId("ARTICLE".equals(type) ? 1 : 3),
                type,
                new BindingText(text),
                brandCode,
                NOW);
    }

    private static UUID fixtureId(final long suffix) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(suffix));
    }

    private static Resolution resolution(final ResolutionCreatedRequest request) {
        final ResolutionVariant variant = "ARTICLE".equals(request.resolutionType())
                ? new ResolutionVariant.Article(request.brandCode(), null)
                : new ResolutionVariant.Size(List.of());
        final Resolution resolution = Resolution.builder()
                .resolutionText(request.resolutionText())
                .variant(variant)
                .build();
        resolution.initializeWithId(new kr.system.reselling.shoes.domain.valueobject.ResolutionId(request.resolutionId()));
        return resolution;
    }

    private static CatalogEntry articleCandidate(final String bindingText) {
        final CatalogBinding binding = CatalogBinding.builder()
                .bindingText(new BindingText(bindingText))
                .build();
        final CatalogEntry entry = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Article(BrandCode.NIKE))
                .bindings(List.of(binding))
                .build();
        entry.initialize();
        return entry;
    }
}
