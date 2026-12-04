package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroupVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener.ResolutionGroupMessageListener;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResolutionGroupMessageListenerImplTest {

    private final ResolutionGroupRepository groupRepository = mock(ResolutionGroupRepository.class);
    private final ResolutionRepository resolutionRepository = mock(ResolutionRepository.class);
    private final ResolutionDomainService domainService = mock(ResolutionDomainService.class);
    private final ResolutionGroupMessageListenerImpl service =
            new ResolutionGroupMessageListenerImpl(
                    groupRepository,
                    resolutionRepository,
                    domainService);

    @Test
    void addedEventRebuildsAffectedResolutionGroups() {
        final Resolution changed = resolution(1);
        final ResolutionBinding changedBinding = relation(1, 11);
        final ResolutionBinding connectedBinding = relation(2, 12);
        final ResolutionGroup existing = group(changedBinding, connectedBinding);
        final ResolutionGroup rebuilt = group(changedBinding, connectedBinding);
        final List<Resolution> currentResolutions = List.of(resolution(1), resolution(2));
        final ResolutionGroupMessageListener.ResolutionBindingsAdded event =
                new ResolutionGroupMessageListener.ResolutionBindingsAdded(
                        changed,
                        List.of(changedBinding.getId()));
        when(groupRepository.load(changed)).thenReturn(List.of(existing));
        when(resolutionRepository.findAllByIds(List.of(id(1), id(2))))
                .thenReturn(currentResolutions);
        when(domainService.rebuildGroups(List.of(existing), currentResolutions))
                .thenReturn(List.of(rebuilt));

        service.addBindings(event);

        verify(groupRepository).load(changed);
        verify(resolutionRepository).findAllByIds(List.of(id(1), id(2)));
        verify(domainService).rebuildGroups(List.of(existing), currentResolutions);
        verify(groupRepository).replaceGroups(List.of(existing.getId()), List.of(rebuilt));
    }

    @Test
    void updatedEventReplacesExistingGroupsWhenRebuildIsEmpty() {
        final Resolution changed = resolution(1);
        final ResolutionGroup existing = group();
        final List<Resolution> currentResolutions = List.of(changed);
        final ResolutionGroupMessageListener.ResolutionBindingsUpdated event =
                ResolutionGroupMessageListener.ResolutionBindingsUpdated.builder()
                        .resolution(changed)
                        .build();
        when(groupRepository.load(changed)).thenReturn(List.of(existing));
        when(resolutionRepository.findAllByIds(List.of(id(1))))
                .thenReturn(currentResolutions);
        when(domainService.rebuildGroups(List.of(existing), currentResolutions))
                .thenReturn(List.of());

        service.updateBindings(event);

        verify(groupRepository).load(changed);
        verify(resolutionRepository).findAllByIds(List.of(id(1)));
        verify(domainService).rebuildGroups(List.of(existing), currentResolutions);
        verify(groupRepository).replaceGroups(List.of(existing.getId()), List.of());
    }

    private static Resolution resolution(final long id) {
        return Resolution.builder()
                .id(new ResolutionId(uuid(id)))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
    }

    private static ResolutionBinding relation(final long resolutionId, final long bindingId) {
        final CatalogBindingId catalogBindingId = new CatalogBindingId(uuid(bindingId));
        return ResolutionBinding.builder()
                .id(new ResolutionBindingId(id(resolutionId), catalogBindingId))
                .catalogBindingId(catalogBindingId)
                .catalogEntryId(new CatalogEntryId(uuid(bindingId + 100)))
                .bindingText(new BindingText("BINDING" + bindingId))
                .status(ResolutionStatus.PENDING)
                .build();
    }

    private static ResolutionGroup group(final ResolutionBinding... bindings) {
        final ResolutionGroup group = ResolutionGroup.builder()
                .variant(new ResolutionGroupVariant.Article(BrandCode.NIKE))
                .build();
        group.initialize();
        group.addBindings(List.of(bindings));
        return group;
    }

    private static ResolutionId id(final long value) {
        return new ResolutionId(uuid(value));
    }

    private static UUID uuid(final long value) {
        return new UUID(0, value);
    }
}
