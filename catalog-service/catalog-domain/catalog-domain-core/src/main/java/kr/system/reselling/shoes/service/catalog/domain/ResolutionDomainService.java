package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.event.ResolutionBindingDecidedEvent;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;

import java.util.List;

public interface ResolutionDomainService {

    @NonNull ResolutionBindingDecidedEvent decideBinding(
            @NonNull Resolution resolution,
            @NonNull ResolutionBinding binding,
            @NonNull ResolutionStatus status);

    @NonNull List<ResolutionGroup> rebuildGroups(
            @NonNull List<ResolutionGroup> existingGroups,
            @NonNull List<Resolution> currentResolutions);
}
