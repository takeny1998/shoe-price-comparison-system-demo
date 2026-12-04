package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogEntryTest {

    @Test
    void initializeIfNotInitializesNewEntryAndPreservesExistingIdentity() {
        final CatalogEntry newEntry = entry(binding("NEW"));
        newEntry.initializeIfNot();

        assertThat(newEntry.getId()).isNotNull();
        assertThat(newEntry.getBindings().getFirst().getId()).isNotNull();

        final CatalogEntry existingEntry = entry(binding("EXISTING"));
        existingEntry.initializeIfNot();
        final CatalogEntryId existingId = existingEntry.getId();

        existingEntry.initializeIfNot();

        assertThat(existingEntry.getId()).isEqualTo(existingId);
    }

    @Test
    void upsertBindingsSkipsDuplicateTextAndInitializesOnlyNewCandidate() {
        final CatalogBinding existing = binding("DD1391");
        final CatalogEntry entry = entry(existing);
        entry.initialize();
        final CatalogBindingId existingId = existing.getId();
        final CatalogBinding duplicate = binding("DD1391");
        final CatalogBinding added = binding("DUNK");

        entry.upsertBindings(List.of(duplicate, added));

        assertThat(entry.getBindings()).containsExactly(existing, added);
        assertThat(existing.getId()).isEqualTo(existingId);
        assertThat(duplicate.getId()).isNull();
        assertThat(added.getId()).isNotNull();
        assertThat(entry.getBindings().getFirst()).isSameAs(existing);
    }

    @Test
    void validateBindingTransferToRejectsArticleWithDifferentBrand() {
        final CatalogEntry source = entry(new CatalogEntryVariant.Article(BrandCode.NIKE));
        final CatalogEntry target = entry(new CatalogEntryVariant.Article(BrandCode.ADIDAS));
        source.initialize();
        target.initialize();

        assertThatThrownBy(() -> source.validateBindingTransferTo(target))
                .isInstanceOf(CatalogDomainException.class)
                .hasMessage("Article CatalogBinding transfer는 동일 Brand에서만 가능합니다.");
    }

    @Test
    void validateBindingTransferToRejectsArticleToSize() {
        final CatalogEntry source = entry(new CatalogEntryVariant.Article(BrandCode.NIKE));
        final CatalogEntry target = entry(new CatalogEntryVariant.Size());
        source.initialize();
        target.initialize();

        assertThatThrownBy(() -> source.validateBindingTransferTo(target))
                .isInstanceOf(CatalogDomainException.class)
                .hasMessage("CatalogBinding transfer는 동일 CatalogEntry variant에서만 가능합니다.");
    }

    @Test
    void validateBindingTransferToAllowsSizeToSize() {
        final CatalogEntry source = entry(new CatalogEntryVariant.Size());
        final CatalogEntry target = entry(new CatalogEntryVariant.Size());
        source.initialize();
        target.initialize();

        source.validateBindingTransferTo(target);
    }

    private static CatalogEntry entry(final CatalogBinding... bindings) {
        return entry(new CatalogEntryVariant.Article(BrandCode.NIKE), bindings);
    }

    private static CatalogEntry entry(
            final CatalogEntryVariant variant,
            final CatalogBinding... bindings) {
        return CatalogEntry.builder()
                .variant(variant)
                .bindings(new ArrayList<>(List.of(bindings)))
                .build();
    }

    private static CatalogBinding binding(final String value) {
        return CatalogBinding.builder()
                .bindingText(new BindingText(value))
                .build();
    }
}
