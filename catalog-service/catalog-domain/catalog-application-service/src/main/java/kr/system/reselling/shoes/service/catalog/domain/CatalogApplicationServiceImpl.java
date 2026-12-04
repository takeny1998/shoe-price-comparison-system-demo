package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogBindingsTransferredEvent;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogEntryRegisteredEvent;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import kr.system.reselling.shoes.service.catalog.domain.mapper.CatalogEntryDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.CatalogEntryRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadataRepository;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Validated
@RequiredArgsConstructor
public class CatalogApplicationServiceImpl
        implements CatalogApplicationService {

    private final CatalogEntryRepository catalogEntryRepository;
    private final ResolutionRepository resolutionRepository;
    private final CatalogDomainService catalogDomainService;
    private final CatalogEntryDataMapper catalogEntryDataMapper;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ArticleBindingMetadataRepository metadataRepository;
    private final ProductOutboxHelper productOutboxHelper;
    private final ResolutionApplicationServiceImpl resolutionService;
    private final ResolutionGroupApplicationServiceImpl resolutionGroupService;

    @Override
    @Transactional
    public RegisterResult registerEntry(final @NonNull RegisterCommand command) {
        final CatalogEntryVariant variant =
                catalogEntryDataMapper.toCatalogEntryVariant(command);
        final List<CatalogBinding> bindings =
                catalogEntryDataMapper.toCatalogBindings(command);
        final List<CatalogEntry> matchedEntries = catalogEntryRepository.findByBindings(
                variant,
                bindings);
        final CatalogEntry target = CatalogEntry.registrationTarget(matchedEntries)
                .orElseGet(() -> catalogEntryDataMapper.toCatalogEntry(variant));
        final List<Resolution> resolutions = resolutionRepository.findAllMatched(
                variant,
                bindings);
        final Map<ResolutionId, ResolutionEventPayload> before = resolutions.stream()
                .collect(Collectors.toMap(Resolution::getId, productOutboxHelper::toPayload));

        final CatalogEntryRegisteredEvent event = catalogDomainService.registerEntry(
                target,
                bindings,
                resolutions);

        catalogEntryRepository.save(event.getCatalogEntry());
        resolutionRepository.saveAll(resolutions);
        productOutboxHelper.saveChanged(resolutions, before);
        for (final Resolution resolution : resolutions) {
            if (resolution.getAddedBindingIds().isEmpty()) {
                continue;
            }

            applicationEventPublisher.publishEvent(
                    new ResolutionGroupMessageListener.ResolutionBindingsAdded(
                            resolution,
                            resolution.getAddedBindingIds()));
        }

        return catalogEntryDataMapper.toRegisterResult(
                event.getCatalogEntry(),
                event.getAddedBindings());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogBindingResult> findBindings(final @NonNull UUID catalogEntryId) {
        return catalogEntryDataMapper.toCatalogBindingResults(
                findCatalogEntry(catalogEntryId));
    }

    @Override
    @Transactional
    public CatalogBindingTransferResult transferBindings(
            final @NonNull TransferBindingsCommand command) {
        final CatalogEntry source = findCatalogEntry(command.sourceCatalogEntryId());
        final CatalogEntry target = findCatalogEntry(command.catalogEntryId());
        final List<CatalogBindingId> catalogBindingIds = new ArrayList<>();
        for (final CatalogBinding binding : source.getBindings()) {
            catalogBindingIds.add(binding.getId());
        }
        final List<Resolution> resolutions = resolutionRepository
                .findAllByCatalogBindingIds(catalogBindingIds);
        final Map<ResolutionId, ResolutionEventPayload> before = resolutions.stream()
                .collect(Collectors.toMap(Resolution::getId, productOutboxHelper::toPayload));

        final CatalogBindingsTransferredEvent event = catalogDomainService.transferBindings(
                source,
                target,
                resolutions);

        catalogEntryRepository.saveAll(List.of(source, target));
        resolutionRepository.saveAll(resolutions);
        productOutboxHelper.saveChanged(resolutions, before);
        for (final Resolution resolution : resolutions) {
            if (resolution.getUpdatedBindingIds().isEmpty()) {
                continue;
            }

            applicationEventPublisher.publishEvent(
                    ResolutionGroupMessageListener.ResolutionBindingsUpdated
                            .builder()
                            .resolution(resolution)
                            .build());
        }

        return new CatalogBindingTransferResult(event.getChangedResolutionIds().stream()
                .map(ResolutionId::getValue)
                .toList());
    }

    private CatalogEntry findCatalogEntry(final @NonNull UUID catalogEntryId) {
        return catalogEntryRepository.findById(new CatalogEntryId(catalogEntryId))
                .orElseThrow(() -> new CatalogNotFoundException(
                        "CatalogEntry not found: " + catalogEntryId));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveBindingMetadata(final @NonNull List<ArticleBindingMetadata> metadata) {
        metadataRepository.saveAll(metadata);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ArticleBindingMetadata> findBindingMetadata(final @NonNull UUID catalogBindingId) {
        return metadataRepository.findById(catalogBindingId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleBindingMetadata> findAllBindingMetadata(
            final @NonNull Set<UUID> catalogBindingIds) {
        return metadataRepository.findAllByIds(catalogBindingIds);
    }

    @Override
    public PageResult<ResolutionFindResult> findResolutions(@Nullable ResolutionQueryType type, @NonNull PageQuery pageQuery) {
        final var result = resolutionService.findResolutions(type, pageQuery);
        return new PageResult<>(List.copyOf(result.content()), result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    @Override
    public BindingDecisionResult decideBinding(@NonNull BindingDecisionCommand command) {
        return resolutionService.decideBinding(command);
    }

    @Override
    public ResolutionBindingDetailFindResult findResolutionBindings(@NonNull UUID resolutionId) {
        return resolutionService.findResolutionBindings(resolutionId);
    }

    @Override
    public PageResult<ResolutionGroupSummaryResult> findResolutionGroups(
            @Nullable ResolutionQueryType type, @Nullable ResolutionGroupStatus status, @NonNull PageQuery pageQuery) {
        final var result = resolutionGroupService.findResolutionGroups(type, status, pageQuery);
        return new PageResult<>(List.copyOf(result.content()), result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    @Override
    public ResolutionGroupDetailResult findResolutionGroup(@NonNull UUID resolutionGroupId) {
        return resolutionGroupService.findResolutionGroup(resolutionGroupId);
    }
}
