package kr.system.reselling.shoes.service.catalog.domain;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.mapper.CatalogEntryDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.CatalogEntryRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ProductOutboxRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadataRepository;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogApplicationServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private final CatalogEntryRepository catalogEntryRepository =
            mock(CatalogEntryRepository.class);
    private final ResolutionRepository resolutionRepository =
            mock(ResolutionRepository.class);
    private final CatalogDomainService catalogDomainService =
            mock(CatalogDomainService.class);
    private final ApplicationEventPublisher applicationEventPublisher =
            mock(ApplicationEventPublisher.class);
    private final ArticleBindingMetadataRepository metadataRepository =
            mock(ArticleBindingMetadataRepository.class);
    private final ProductOutboxHelper resolutionStateOutboxHelper =
            mock(ProductOutboxHelper.class);
    private final CatalogApplicationServiceImpl service =
            new CatalogApplicationServiceImpl(
                    catalogEntryRepository,
                    resolutionRepository,
                    catalogDomainService,
                    new CatalogEntryDataMapper(),
                    applicationEventPublisher,
                    metadataRepository,
                    resolutionStateOutboxHelper,
                    mock(ResolutionApplicationServiceImpl.class),
                    mock(ResolutionGroupApplicationServiceImpl.class));

    @Test
    void registerNewTargetReturnsBindingsAndSavesResolvedOutbox() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final var objectMapper = JsonMapper.builder().findAndAddModules().build();
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final CatalogApplicationServiceImpl actualService = new CatalogApplicationServiceImpl(
                catalogEntryRepository, resolutionRepository, new CatalogDomainServiceImpl(clock),
                new CatalogEntryDataMapper(), applicationEventPublisher, metadataRepository,
                new ProductOutboxHelper(outboxRepository, objectMapper, clock),
                mock(ResolutionApplicationServiceImpl.class), mock(ResolutionGroupApplicationServiceImpl.class));
        final CatalogEntryVariant variant = new CatalogEntryVariant.Article(BrandCode.NIKE);
        final Resolution resolution = resolution("NIKE DUNK LOW");
        final List<Resolution> resolutions = List.of(resolution);
        when(catalogEntryRepository.findByBindings(eq(variant), anyList()))
                .thenReturn(List.of());
        when(resolutionRepository.findAllMatched(eq(variant), anyList()))
                .thenReturn(resolutions);
        final CatalogApplicationService.RegisterResult result =
                actualService.registerEntry(new CatalogApplicationService.RegisterCommand(
                        CatalogApplicationService.RegisterCommand.Variant.ARTICLE,
                        BrandCode.NIKE,
                        List.of("DUNK LOW")));

        final ArgumentCaptor<List<CatalogBinding>> bindingsCaptor =
                ArgumentCaptor.captor();
        final ArgumentCaptor<CatalogEntry> targetCaptor =
                ArgumentCaptor.forClass(CatalogEntry.class);
        final ArgumentCaptor<ResolutionGroupMessageListener.ResolutionBindingsAdded> eventCaptor =
                ArgumentCaptor.forClass(ResolutionGroupMessageListener.ResolutionBindingsAdded.class);
        verify(catalogEntryRepository)
                .findByBindings(eq(variant), bindingsCaptor.capture());
        verify(resolutionRepository)
                .findAllMatched(eq(variant), eq(bindingsCaptor.getValue()));
        verify(catalogEntryRepository).save(targetCaptor.capture());
        verify(resolutionRepository).saveAll(resolutions);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());

        assertThat(bindingsCaptor.getValue())
                .extracting(CatalogBinding::getBindingText)
                .containsExactly(new BindingText("DUNK LOW"));
        assertThat(targetCaptor.getValue().getId()).isNotNull();
        assertThat(targetCaptor.getValue().getBindings())
                .extracting(CatalogBinding::getId)
                .containsExactly(bindingsCaptor.getValue().getFirst().getId());
        assertThat(result.catalogEntryId())
                .isEqualTo(targetCaptor.getValue().getId().getValue());
        assertThat(result.bindings()).containsExactly(new ArticleCatalogBindingResult(
                bindingsCaptor.getValue().getFirst().getId().getValue(),
                targetCaptor.getValue().getId().getValue(),
                "ARTICLE",
                BrandCode.NIKE,
                "DUNK LOW"));
        assertThat(result.addedBindingIds())
                .containsExactly(bindingsCaptor.getValue().getFirst().getId().getValue());
        assertThat(resolution.getAddedBindingIds())
                .containsExactly(resolution.getBindings().getFirst().getId());
        assertThat(eventCaptor.getValue().resolution().getId()).isEqualTo(resolution.getId());
        assertThat(eventCaptor.getValue().bindingIds())
                .containsExactlyElementsOf(resolution.getAddedBindingIds());
        @SuppressWarnings("unchecked")
        final var savedMessages = ArgumentCaptor.forClass((Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(outboxRepository).saveAll(savedMessages.capture());
        assertThat(savedMessages.getValue()).singleElement().satisfies(message -> {
            final ResolutionEventPayload payload =
                    objectMapper.readValue(message.getPayload(), ResolutionEventPayload.class);
            assertThat(payload.resolutionId()).isEqualTo(resolution.getId().getValue());
            assertThat(payload.articleCatalogEntryId()).isEqualTo(targetCaptor.getValue().getId().getValue());
            assertThat(payload.status()).isEqualTo(ResolutionStatus.RESOLVED);
            assertThat(payload.candidateCount()).isEqualTo(1);
        });
    }

    @Test
    void registerExistingTargetReturnsOnlyTheNewBinding() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final CatalogApplicationServiceImpl actualService = new CatalogApplicationServiceImpl(
                catalogEntryRepository, resolutionRepository, new CatalogDomainServiceImpl(clock),
                new CatalogEntryDataMapper(), applicationEventPublisher, metadataRepository,
                new ProductOutboxHelper(outboxRepository, JsonMapper.builder().findAndAddModules().build(), clock),
                mock(ResolutionApplicationServiceImpl.class), mock(ResolutionGroupApplicationServiceImpl.class));
        final CatalogEntryVariant variant = new CatalogEntryVariant.Article(BrandCode.NIKE);
        final CatalogEntry existingOwner = existingOwner("A-1");
        when(catalogEntryRepository.findByBindings(eq(variant), anyList()))
                .thenReturn(List.of(existingOwner));
        when(resolutionRepository.findAllMatched(eq(variant), anyList()))
                .thenReturn(List.of());
        final CatalogApplicationService.RegisterResult result = actualService.registerEntry(
                new CatalogApplicationService.RegisterCommand(
                CatalogApplicationService.RegisterCommand.Variant.ARTICLE,
                BrandCode.NIKE,
                List.of("A-1", "DUNK")));

        final ArgumentCaptor<List<CatalogBinding>> bindingsCaptor =
                ArgumentCaptor.captor();
        verify(catalogEntryRepository).findByBindings(eq(variant), bindingsCaptor.capture());
        verify(resolutionRepository).findAllMatched(eq(variant), eq(bindingsCaptor.getValue()));
        assertThat(bindingsCaptor.getValue())
                .extracting(CatalogBinding::getBindingText)
                .containsExactly(new BindingText("A-1"), new BindingText("DUNK"));
        assertThat(result.catalogEntryId()).isEqualTo(existingOwner.getId().getValue());
        assertThat(result.bindings())
                .extracting(CatalogApplicationService.CatalogBindingResult::binding)
                .containsExactly("A-1", "DUNK");
        assertThat(result.addedBindingIds())
                .containsExactly(bindingsCaptor.getValue().get(1).getId().getValue());
        verify(catalogEntryRepository).save(existingOwner);
        verifyNoInteractions(outboxRepository, applicationEventPublisher);
    }

    @Test
    void registerExistingOnlyStillQueriesFullBindingsAndPublishesNoAddedEvent() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final CatalogApplicationServiceImpl actualService = new CatalogApplicationServiceImpl(
                catalogEntryRepository, resolutionRepository, new CatalogDomainServiceImpl(clock),
                new CatalogEntryDataMapper(), applicationEventPublisher, metadataRepository,
                new ProductOutboxHelper(outboxRepository, JsonMapper.builder().findAndAddModules().build(), clock),
                mock(ResolutionApplicationServiceImpl.class), mock(ResolutionGroupApplicationServiceImpl.class));
        final CatalogEntryVariant variant = new CatalogEntryVariant.Article(BrandCode.NIKE);
        final CatalogEntry existingOwner = existingOwner("A-1");
        final CatalogBinding existingBinding = existingOwner.getBindings().getFirst();
        final Resolution resolution = resolution("NIKE A-1");
        resolution.addBindings(List.of(relation(
                resolution.getId(),
                existingBinding,
                existingOwner.getId())));
        final List<Resolution> resolutions = List.of(resolution);
        when(catalogEntryRepository.findByBindings(eq(variant), anyList()))
                .thenReturn(List.of(existingOwner));
        when(resolutionRepository.findAllMatched(eq(variant), anyList()))
                .thenReturn(resolutions);
        final CatalogApplicationService.RegisterResult result = actualService.registerEntry(
                new CatalogApplicationService.RegisterCommand(
                        CatalogApplicationService.RegisterCommand.Variant.ARTICLE,
                        BrandCode.NIKE,
                        List.of("A-1")));

        final ArgumentCaptor<List<CatalogBinding>> bindingsCaptor =
                ArgumentCaptor.captor();
        verify(catalogEntryRepository).findByBindings(eq(variant), bindingsCaptor.capture());
        verify(resolutionRepository).findAllMatched(eq(variant), eq(bindingsCaptor.getValue()));
        assertThat(bindingsCaptor.getValue())
                .extracting(CatalogBinding::getBindingText)
                .containsExactly(new BindingText("A-1"));
        assertThat(result.catalogEntryId()).isEqualTo(existingOwner.getId().getValue());
        assertThat(result.addedBindingIds()).isEmpty();
        assertThat(resolution.getAddedBindingIds()).isEmpty();
        verify(resolutionRepository).saveAll(resolutions);
        verifyNoInteractions(outboxRepository);
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    @Test
    void validatesRegistrationAndTransferBusinessCommandsAtTheInputPort() {
        final var duplicateBindings = new CatalogApplicationService.RegisterCommand(
                CatalogApplicationService.RegisterCommand.Variant.ARTICLE,
                BrandCode.NIKE,
                List.of("A-1", "A-1"));
        final var articleWithoutBrand = new CatalogApplicationService.RegisterCommand(
                CatalogApplicationService.RegisterCommand.Variant.ARTICLE,
                null,
                List.of("A-1"));
        final var sizeWithBrand = new CatalogApplicationService.RegisterCommand(
                CatalogApplicationService.RegisterCommand.Variant.SIZE,
                BrandCode.NIKE,
                List.of("270"));
        assertThat(validator.validate(duplicateBindings))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("uniqueBindings");
        assertThat(validator.validate(articleWithoutBrand))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("validBrandCode");
        assertThat(validator.validate(sizeWithBrand))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("validBrandCode");
    }

    @Test
    void transferRejectsIdenticalIdsAtTheValidatedInputBoundary() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(MethodValidationPostProcessor.class);
            context.registerBean(CatalogApplicationServiceImpl.class, () -> service);
            context.refresh();

            final UUID id = UUID.randomUUID();
            final CatalogApplicationService inputPort = context.getBean(CatalogApplicationService.class);
            assertThatThrownBy(() -> inputPort.transferBindings(
                    new CatalogApplicationService.TransferBindingsCommand(id, id)))
                    .isInstanceOf(ConstraintViolationException.class)
                    .satisfies(exception -> assertThat(((ConstraintViolationException) exception).getConstraintViolations())
                            .anySatisfy(violation -> assertThat(violation.getPropertyPath().toString())
                                    .endsWith("distinctIds")));
            assertThatThrownBy(() -> inputPort.transferBindings(null))
                    .isInstanceOf(ConstraintViolationException.class);
            assertThatThrownBy(() -> inputPort.transferBindings(
                    new CatalogApplicationService.TransferBindingsCommand(null, null)
                            .toBuilder()
                            .sourceCatalogEntryId(id)
                            .build()))
                    .isInstanceOf(ConstraintViolationException.class)
                    .satisfies(exception -> assertThat(((ConstraintViolationException) exception).getConstraintViolations())
                            .anySatisfy(violation -> assertThat(violation.getPropertyPath().toString())
                                    .endsWith("catalogEntryId")));
            verify(catalogEntryRepository, never()).findById(any());
        }
    }

    @Test
    void transferMovesResolvedBindingAndSavesUpdatedOutbox() {
        final ProductOutboxRepository outboxRepository = mock(ProductOutboxRepository.class);
        final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        final var objectMapper = JsonMapper.builder().findAndAddModules().build();
        final CatalogApplicationServiceImpl actualService = new CatalogApplicationServiceImpl(
                catalogEntryRepository, resolutionRepository, new CatalogDomainServiceImpl(clock),
                new CatalogEntryDataMapper(), applicationEventPublisher, metadataRepository,
                new ProductOutboxHelper(outboxRepository, objectMapper, clock),
                mock(ResolutionApplicationServiceImpl.class), mock(ResolutionGroupApplicationServiceImpl.class));
        final CatalogBindingId catalogBindingId =
                new CatalogBindingId(UUID.randomUUID());
        final CatalogEntry source = existingOwner(catalogBindingId, "DUNK LOW");
        final CatalogEntry target = existingOwner("DUNK HIGH");
        final Resolution resolution = resolution("NIKE DUNK LOW");
        resolution.addBindings(List.of(relation(
                resolution.getId(),
                source.getBindings().getFirst(),
                source.getId())));
        assertThat(resolution.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        when(catalogEntryRepository.findById(source.getId()))
                .thenReturn(Optional.of(source));
        when(catalogEntryRepository.findById(target.getId()))
                .thenReturn(Optional.of(target));
        when(resolutionRepository.findAllByCatalogBindingIds(
                List.of(catalogBindingId)))
                .thenReturn(List.of(resolution));
        final var result = actualService.transferBindings(
                new CatalogApplicationService.TransferBindingsCommand(
                        source.getId().getValue(),
                        target.getId().getValue()));

        assertThat(result.changedResolutionIds())
                .containsExactly(resolution.getId().getValue());
        verify(resolutionRepository)
                .findAllByCatalogBindingIds(List.of(catalogBindingId));
        verify(catalogEntryRepository).saveAll(List.of(source, target));
        verify(resolutionRepository).saveAll(List.of(resolution));
        @SuppressWarnings("unchecked")
        final var savedMessages = ArgumentCaptor.forClass((Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(outboxRepository).saveAll(savedMessages.capture());
        assertThat(savedMessages.getValue()).singleElement().satisfies(message -> {
            final ResolutionEventPayload payload =
                    objectMapper.readValue(message.getPayload(), ResolutionEventPayload.class);
            assertThat(payload.resolutionId()).isEqualTo(resolution.getId().getValue());
            assertThat(payload.articleCatalogEntryId()).isEqualTo(target.getId().getValue());
            assertThat(payload.status()).isEqualTo(ResolutionStatus.RESOLVED);
        });
        final ArgumentCaptor<ResolutionGroupMessageListener.ResolutionBindingsUpdated>
                eventCaptor = ArgumentCaptor.forClass(
                        ResolutionGroupMessageListener.ResolutionBindingsUpdated.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().resolution().getId()).isEqualTo(resolution.getId());
        assertThat(source.getBindings()).isEmpty();
        assertThat(target.getBindings()).extracting(CatalogBinding::getId).contains(catalogBindingId);
        assertThat(resolution.getBindings().getFirst().getCatalogEntryId()).isEqualTo(target.getId());
        assertThat(resolution.getUpdatedBindingIds())
                .containsExactly(resolution.getBindings().getFirst().getId());
    }

    private static CatalogEntry existingOwner(final String... bindingTexts) {
        final List<CatalogBinding> bindings = new ArrayList<>();
        for (final String text : bindingTexts) {
            bindings.add(CatalogBinding.builder()
                    .bindingText(new BindingText(text))
                    .build());
        }
        final CatalogEntry entry = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Article(BrandCode.NIKE))
                .bindings(bindings)
                .build();
        entry.initialize();
        return entry;
    }

    private static CatalogEntry existingOwner(
            final CatalogBindingId bindingId,
            final String bindingText) {
        return CatalogEntry.builder()
                .id(new CatalogEntryId(UUID.randomUUID()))
                .variant(new CatalogEntryVariant.Article(BrandCode.NIKE))
                .bindings(new ArrayList<>(List.of(CatalogBinding.builder()
                        .id(bindingId)
                        .bindingText(new BindingText(bindingText))
                        .build())))
                .build();
    }

    private static Resolution resolution(final String text) {
        final Resolution resolution = Resolution.builder()
                .resolutionText(new BindingText(text))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
        resolution.initializeWithId(new ResolutionId(UUID.randomUUID()));
        return resolution;
    }

    private static ResolutionBinding relation(final ResolutionId resolutionId) {
        final ResolutionBinding binding = ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(UUID.randomUUID()))
                .catalogEntryId(new CatalogEntryId(UUID.randomUUID()))
                .bindingText(new BindingText("DUNK"))
                .build();
        binding.initialize(resolutionId);
        binding.updateStatus(ResolutionStatus.PENDING);
        return binding;
    }

    private static ResolutionBinding relation(
            final ResolutionId resolutionId,
            final CatalogBinding catalogBinding,
            final CatalogEntryId ownerId) {
        final ResolutionBinding binding = ResolutionBinding.builder()
                .catalogBindingId(catalogBinding.getId())
                .catalogEntryId(ownerId)
                .bindingText(catalogBinding.getBindingText())
                .build();
        binding.initialize(resolutionId);
        binding.updateStatus(ResolutionStatus.PENDING);
        return binding;
    }
}
