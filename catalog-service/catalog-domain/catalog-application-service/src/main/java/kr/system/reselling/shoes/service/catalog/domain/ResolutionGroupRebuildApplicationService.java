package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionGroupRepository;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ResolutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResolutionGroupRebuildApplicationService {

    private final ResolutionRepository resolutionRepository;
    private final ResolutionGroupRepository resolutionGroupRepository;
    private final ResolutionDomainService resolutionDomainService;

    @Transactional
    public void rebuildAll() {
        final List<Resolution> resolutions =
                resolutionRepository.findAllForGroupRebuild();
        final List<ResolutionGroup> existingGroups =
                resolutionGroupRepository.findAllForGroupRebuild();
        final List<ResolutionGroup> rebuiltGroups = resolutionDomainService.rebuildGroups(
                existingGroups,
                resolutions);
        resolutionGroupRepository.replaceGroups(
                existingGroups.stream()
                        .map(ResolutionGroup::getId)
                        .toList(),
                rebuiltGroups);
    }
}
