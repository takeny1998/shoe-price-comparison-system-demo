package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener.ResolutionBindingsUpdated;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ResolutionGroupMessageListenerImpl
        implements ResolutionGroupMessageListener {

    private final ResolutionGroupRepository resolutionGroupRepository;
    private final ResolutionRepository resolutionRepository;
    private final ResolutionDomainService resolutionDomainService;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void addBindings(
            final @NonNull ResolutionBindingsAdded event) {
        recompose(event.resolution());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateBindings(
            final @NonNull ResolutionBindingsUpdated event) {
        recompose(event.resolution());
    }

    private void recompose(final @NonNull Resolution changedResolution) {
        final List<ResolutionGroup> existingGroups =
                resolutionGroupRepository.load(changedResolution);
        final Set<ResolutionId> affectedResolutionIds = new LinkedHashSet<>();
        affectedResolutionIds.add(changedResolution.getId());
        for (final ResolutionGroup group : existingGroups) {
            for (final ResolutionBinding binding : group.getBindings()) {
                affectedResolutionIds.add(binding.getId().getValue().resolutionId());
            }
        }
        final List<ResolutionId> sortedIds = affectedResolutionIds.stream()
                .sorted(Comparator.comparing(ResolutionId::getValue))
                .toList();
        final List<Resolution> currentResolutions = resolutionRepository.findAllByIds(sortedIds);
        final List<ResolutionGroup> rebuiltGroups = resolutionDomainService.rebuildGroups(
                existingGroups,
                currentResolutions);
        resolutionGroupRepository.replaceGroups(
                existingGroups.stream().map(ResolutionGroup::getId).toList(),
                rebuiltGroups);
    }
}
