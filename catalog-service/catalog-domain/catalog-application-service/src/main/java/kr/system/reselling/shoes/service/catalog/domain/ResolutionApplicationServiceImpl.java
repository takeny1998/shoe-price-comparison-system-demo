package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.event.ResolutionBindingDecidedEvent;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import kr.system.reselling.shoes.service.catalog.domain.mapper.ResolutionDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.*;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionCommand;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionQueryType;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionBindingDetailFindResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Validated
@RequiredArgsConstructor
public class ResolutionApplicationServiceImpl {

    private final ResolutionRepository resolutionRepository;
    private final ResolutionDomainService resolutionDomainService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ProductOutboxHelper productOutboxHelper;
    private final ResolutionDataMapper resolutionDataMapper;

    @Transactional(readOnly = true)
    public @NonNull PageResult<? extends ResolutionFindResult> findResolutions(
            final @Nullable ResolutionQueryType type,
            final @NonNull PageQuery pageQuery) {
        final String queryType = type == null || type == ResolutionQueryType.ALL
                ? null
                : type.name();
        return resolutionRepository.findPendingResolutions(queryType, pageQuery);
    }

    @Transactional(readOnly = true)
    public @NonNull ResolutionBindingDetailFindResult findResolutionBindings(
            final @NonNull UUID resolutionId) {
        final Resolution resolution = resolutionRepository
                .findById(new ResolutionId(resolutionId))
                .orElseThrow(() -> new CatalogNotFoundException(
                        "Resolution not found: " + resolutionId));
        return resolutionDataMapper.toBindingDetail(resolution, resolutionId);
    }

    @Transactional
    public @NonNull BindingDecisionResult decideBinding(final @NonNull BindingDecisionCommand command) {
        final Resolution resolution = resolutionRepository.findById(
                        new ResolutionId(command.resolutionId()))
                .orElseThrow(() -> new CatalogNotFoundException(
                        "Resolution not found: " + command.resolutionId()));
        final ResolutionBindingId bindingId = new ResolutionBindingId(
                resolution.getId(),
                new CatalogBindingId(command.catalogBindingId()));
        final ResolutionBinding binding = resolution.findBindingOrThrow(bindingId);
        final List<Resolution> resolutions = List.of(resolution);
        final Map<ResolutionId, ResolutionEventPayload> before = Map.of(
                resolution.getId(), productOutboxHelper.toPayload(resolution));

        final ResolutionBindingDecidedEvent event = resolutionDomainService.decideBinding(
                resolution,
                binding,
                command.status());

        resolutionRepository.saveAll(resolutions);
        productOutboxHelper.saveChanged(resolutions, before);
        if (!resolution.getUpdatedBindingIds().isEmpty()) {
            applicationEventPublisher.publishEvent(
                    ResolutionGroupMessageListener.ResolutionBindingsUpdated
                            .builder()
                            .resolution(event.getResolution())
                            .build());
        }
        return new BindingDecisionResult(List.of(command.resolutionId()));
    }
}
