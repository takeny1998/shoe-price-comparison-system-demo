package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ResolutionBindingTest {

    @Test
    void matchingShellInitializationSetsCanonicalIdentityAndOwner() {
        final ResolutionId resolutionId = new ResolutionId(UUID.randomUUID());
        final CatalogBindingId bindingId = new CatalogBindingId(UUID.randomUUID());
        final CatalogEntryId ownerId = entryId();
        final ResolutionBinding binding = ResolutionBinding.builder()
                .bindingText(new BindingText("DUNK"))
                .build();

        binding.initialize(resolutionId, bindingId, ownerId);

        assertThat(binding.getId()).isEqualTo(new ResolutionBindingId(resolutionId, bindingId));
        assertThat(binding.getCatalogBindingId()).isEqualTo(bindingId);
        assertThat(binding.getCatalogEntryId()).isEqualTo(ownerId);
        assertThat(binding.getStatus()).isEqualTo(ResolutionStatus.PENDING);
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }
}
