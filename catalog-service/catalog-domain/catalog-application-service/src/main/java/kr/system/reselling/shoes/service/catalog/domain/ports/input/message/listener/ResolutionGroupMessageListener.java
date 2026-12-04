package kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import lombok.Builder;

import java.util.List;

public interface ResolutionGroupMessageListener {

    void addBindings(@NonNull ResolutionBindingsAdded event);

    void updateBindings(@NonNull ResolutionBindingsUpdated event);

    @Builder
    record ResolutionBindingsAdded(
            @NonNull Resolution resolution,
            @NonNull List<ResolutionBindingId> bindingIds
    ) { }

    @Builder
    record ResolutionBindingsUpdated(
            @NonNull Resolution resolution
    ) { }
}
