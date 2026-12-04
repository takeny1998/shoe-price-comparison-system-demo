package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ProductOutboxRepository;
import kr.system.reselling.shoes.service.catalog.domain.mapper.ResolutionDataMapper;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResolutionApplicationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final ResolutionRepository resolutionRepository =
            mock(ResolutionRepository.class);
    private final ApplicationEventPublisher applicationEventPublisher =
            mock(ApplicationEventPublisher.class);

    @Test
    void loadsAndSavesOneResolutionThenPublishesUpdatedEvent() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final var objectMapper = JsonMapper.builder().findAndAddModules().build();
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final ResolutionApplicationServiceImpl actualService = new ResolutionApplicationServiceImpl(
                resolutionRepository, new ResolutionDomainServiceImpl(clock), applicationEventPublisher,
                new ProductOutboxHelper(outboxRepository, objectMapper, clock), new ResolutionDataMapper());
        final UUID id = UUID.randomUUID();
        final Resolution resolution = Resolution.builder()
                .id(new ResolutionId(id))
                .resolutionText(new BindingText("NIKE DUNK"))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
        final ResolutionBinding binding = relation(id);
        resolution.addBindings(List.of(binding));
        when(resolutionRepository.findById(new ResolutionId(id)))
                .thenReturn(Optional.of(resolution));
        final BindingDecisionResult result = actualService.decideBinding(
                new CatalogApplicationService.BindingDecisionCommand(
                        id,
                        binding.getCatalogBindingId().getValue(),
                        ResolutionStatus.UNRESOLVED));

        assertThat(result.changedResolutionIds()).containsExactly(id);
        verify(resolutionRepository).saveAll(List.of(resolution));
        @SuppressWarnings("unchecked")
        final var savedMessages = ArgumentCaptor.forClass((Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(outboxRepository).saveAll(savedMessages.capture());
        assertThat(savedMessages.getValue()).singleElement().satisfies(message -> {
            final ResolutionEventPayload payload =
                    objectMapper.readValue(message.getPayload(), ResolutionEventPayload.class);
            assertThat(payload.resolutionId()).isEqualTo(id);
            assertThat(payload.status()).isEqualTo(ResolutionStatus.UNRESOLVED);
            assertThat(payload.articleCatalogEntryId()).isNull();
            assertThat(payload.unresolvedCount()).isEqualTo(1);
        });
        final ArgumentCaptor<ResolutionGroupMessageListener.ResolutionBindingsUpdated>
                eventCaptor = ArgumentCaptor.forClass(
                        ResolutionGroupMessageListener.ResolutionBindingsUpdated.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().resolution().getId()).isEqualTo(resolution.getId());
        assertThat(resolution.getUpdatedBindingIds()).containsExactly(binding.getId());
    }

    @Test
    void returnsResolutionIdForSuccessfulDecisionEvenWhenOutcomeIsStable() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final ResolutionApplicationServiceImpl actualService = new ResolutionApplicationServiceImpl(
                resolutionRepository, new ResolutionDomainServiceImpl(clock), applicationEventPublisher,
                new ProductOutboxHelper(outboxRepository, JsonMapper.builder().findAndAddModules().build(), clock),
                new ResolutionDataMapper());
        final UUID id = UUID.randomUUID();
        final ResolutionBinding binding = relation(id);
        final Resolution resolution = Resolution.builder()
                .id(new ResolutionId(id))
                .resolutionText(new BindingText("NIKE DUNK"))
                .status(ResolutionStatus.RESOLVED)
                .variant(new ResolutionVariant.Article(
                        BrandCode.NIKE,
                        binding.getCatalogEntryId()))
                .bindings(List.of(binding))
                .build();
        when(resolutionRepository.findById(new ResolutionId(id)))
                .thenReturn(Optional.of(resolution));
        final BindingDecisionResult result = actualService.decideBinding(
                new CatalogApplicationService.BindingDecisionCommand(
                        id,
                        binding.getCatalogBindingId().getValue(),
                        ResolutionStatus.RESOLVED));

        assertThat(result.changedResolutionIds()).containsExactly(id);
        verify(resolutionRepository).saveAll(List.of(resolution));
        verifyNoInteractions(outboxRepository);
        verify(applicationEventPublisher).publishEvent(any(
                ResolutionGroupMessageListener.ResolutionBindingsUpdated.class));
    }

    @Test
    void removingOneSizeTargetPublishesTheCompleteRemainingTargetSnapshot() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final var objectMapper = JsonMapper.builder().findAndAddModules().build();
        final ProductOutboxHelper actualOutboxHelper = new ProductOutboxHelper(
                outboxRepository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));
        final ResolutionApplicationServiceImpl actualService = new ResolutionApplicationServiceImpl(
                resolutionRepository, new ResolutionDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC)),
                applicationEventPublisher,
                actualOutboxHelper, new ResolutionDataMapper());
        final UUID resolutionUuid = fixtureId(1);
        final UUID retainedTarget = fixtureId(11);
        final UUID removedTarget = fixtureId(12);
        final ResolutionBinding retainedBinding = ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(fixtureId(101)))
                .catalogEntryId(new CatalogEntryId(retainedTarget))
                .bindingText(new BindingText("270"))
                .build();
        retainedBinding.initialize(new ResolutionId(resolutionUuid));
        retainedBinding.updateStatus(ResolutionStatus.RESOLVED);
        final ResolutionBinding removedBinding = ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(fixtureId(102)))
                .catalogEntryId(new CatalogEntryId(removedTarget))
                .bindingText(new BindingText("US 9"))
                .build();
        removedBinding.initialize(new ResolutionId(resolutionUuid));
        removedBinding.updateStatus(ResolutionStatus.RESOLVED);
        final Resolution resolution = Resolution.builder()
                .id(new ResolutionId(resolutionUuid))
                .resolutionText(new BindingText("US 9"))
                .status(ResolutionStatus.RESOLVED)
                .variant(new ResolutionVariant.Size(List.of(
                        new CatalogEntryId(retainedTarget), new CatalogEntryId(removedTarget))))
                .bindings(List.of(retainedBinding, removedBinding))
                .build();
        when(resolutionRepository.findById(new ResolutionId(resolutionUuid)))
                .thenReturn(Optional.of(resolution));
        final BindingDecisionResult result = actualService.decideBinding(
                new CatalogApplicationService.BindingDecisionCommand(
                        resolutionUuid,
                        removedBinding.getCatalogBindingId().getValue(),
                        ResolutionStatus.UNRESOLVED));

        assertThat(result.changedResolutionIds()).containsExactly(resolutionUuid);
        @SuppressWarnings("unchecked")
        final var savedMessages = ArgumentCaptor.forClass((Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(outboxRepository).saveAll(savedMessages.capture());
        assertThat(savedMessages.getValue()).singleElement().satisfies(message -> {
            final ResolutionEventPayload payload =
                    objectMapper.readValue(message.getPayload(), ResolutionEventPayload.class);
            assertThat(payload.resolutionId()).isEqualTo(resolutionUuid);
            assertThat(payload.sizeCatalogEntryIds()).containsExactly(retainedTarget);
        });
    }

    @Test
    void outboxFailureEscapesBeforePublishingTheLocalGroupEvent() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final ResolutionApplicationServiceImpl actualService = new ResolutionApplicationServiceImpl(
                resolutionRepository, new ResolutionDomainServiceImpl(clock), applicationEventPublisher,
                new ProductOutboxHelper(outboxRepository, JsonMapper.builder().findAndAddModules().build(), clock),
                new ResolutionDataMapper());
        final UUID id = UUID.randomUUID();
        final ResolutionBinding binding = relation(id);
        final Resolution resolution = Resolution.builder()
                .id(new ResolutionId(id))
                .resolutionText(new BindingText("NIKE DUNK"))
                .status(ResolutionStatus.RESOLVED)
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, binding.getCatalogEntryId()))
                .bindings(List.of(binding))
                .build();
        when(resolutionRepository.findById(new ResolutionId(id)))
                .thenReturn(Optional.of(resolution));
        final IllegalStateException failure = new IllegalStateException("outbox insert failed");
        doThrow(failure).when(outboxRepository).saveAll(anyList());

        assertThatThrownBy(() -> actualService.decideBinding(
                new CatalogApplicationService.BindingDecisionCommand(
                        id,
                        binding.getCatalogBindingId().getValue(),
                        ResolutionStatus.UNRESOLVED)))
                .isSameAs(failure);

        verify(resolutionRepository).saveAll(List.of(resolution));
        verify(outboxRepository).saveAll(anyList());
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    private static ResolutionBinding relation(final UUID resolutionId) {
        final ResolutionBinding binding = ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(UUID.randomUUID()))
                .catalogEntryId(new CatalogEntryId(UUID.randomUUID()))
                .bindingText(new BindingText("DUNK"))
                .build();
        binding.initialize(new ResolutionId(resolutionId));
        binding.updateStatus(ResolutionStatus.RESOLVED);
        return binding;
    }

    private static UUID fixtureId(final long suffix) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(suffix));
    }
}
