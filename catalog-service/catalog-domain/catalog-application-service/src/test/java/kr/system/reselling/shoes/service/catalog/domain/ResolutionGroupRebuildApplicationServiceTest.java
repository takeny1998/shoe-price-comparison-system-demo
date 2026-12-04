package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResolutionGroupRebuildApplicationServiceTest {

    private final ResolutionRepository resolutionRepository = mock(ResolutionRepository.class);
    private final ResolutionGroupRepository groupRepository = mock(ResolutionGroupRepository.class);
    private final ResolutionDomainService domainService = mock(ResolutionDomainService.class);
    private final ResolutionGroupRebuildApplicationService service =
            new ResolutionGroupRebuildApplicationService(
                    resolutionRepository,
                    groupRepository,
                    domainService);

    @Test
    void rebuildAllPassesLoadedResolutionsAndGroupsToReplacement() {
        final List<Resolution> resolutions = List.of(mock(Resolution.class));
        final ResolutionGroup existingGroup = mock(ResolutionGroup.class);
        final ResolutionGroupId existingId = new ResolutionGroupId(UUID.randomUUID());
        final List<ResolutionGroup> existingGroups = List.of(existingGroup);
        final List<ResolutionGroup> rebuiltGroups = List.of(mock(ResolutionGroup.class));
        when(existingGroup.getId()).thenReturn(existingId);
        when(resolutionRepository.findAllForGroupRebuild()).thenReturn(resolutions);
        when(groupRepository.findAllForGroupRebuild()).thenReturn(existingGroups);
        when(domainService.rebuildGroups(existingGroups, resolutions)).thenReturn(rebuiltGroups);

        service.rebuildAll();

        verify(resolutionRepository).findAllForGroupRebuild();
        verify(groupRepository).findAllForGroupRebuild();
        verify(domainService).rebuildGroups(existingGroups, resolutions);
        verify(groupRepository).replaceGroups(List.of(existingId), rebuiltGroups);
    }
}
