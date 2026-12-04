package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.mapper.ResolutionDataMapper;
import kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.CatalogResolutionMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.CatalogEntryRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@RequiredArgsConstructor
public class CatalogResolutionMessageListenerImpl implements CatalogResolutionMessageListener {

    private final ResolutionRepository resolutionRepository;
    private final CatalogEntryRepository catalogEntryRepository;
    private final ProductOutboxHelper productOutboxHelper;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ResolutionDataMapper resolutionDataMapper;

    @Override
    @Transactional
    public void onResolutionCreated(final @NonNull ResolutionCreatedRequest request) {
        final Resolution shell = resolutionDataMapper.toShellWithoutId(request);
        final Resolution found = resolutionRepository.load(shell);
        if (!found.initializeIfAbsent(new ResolutionId(request.resolutionId()))) {
            return;
        }

        final List<CatalogEntry> candidates = catalogEntryRepository.findAllMatched(List.of(found));
        found.upsertBindings(candidates);
        resolutionRepository.saveAll(List.of(found));
        productOutboxHelper.saveAll(List.of(productOutboxHelper.toPayload(found)));

        if (!found.getAddedBindingIds().isEmpty()) {
            applicationEventPublisher.publishEvent(
                    ResolutionGroupMessageListener.ResolutionBindingsAdded.builder()
                            .resolution(found)
                            .bindingIds(found.getAddedBindingIds())
                            .build());
        }
    }

}
