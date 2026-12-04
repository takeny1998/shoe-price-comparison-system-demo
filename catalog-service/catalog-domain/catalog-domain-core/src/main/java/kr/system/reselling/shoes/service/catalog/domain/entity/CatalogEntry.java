package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogEntryDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Getter
@SuperBuilder
public class CatalogEntry extends AggregateRoot<CatalogEntryId> {

    private CatalogEntryVariant variant;

    @Builder.Default
    private @NonNull List<CatalogBinding> bindings = new ArrayList<>();

    public static @NonNull Optional<CatalogEntry> registrationTarget(final @NonNull List<CatalogEntry> matchedEntries) {
        if (matchedEntries.size() > 1) {
            throw new CatalogEntryDomainException(
                    "CatalogEntry 등록 대상이 여러 기존 CatalogEntry와 충돌합니다.");
        }
        return matchedEntries.stream().findFirst();
    }

    public @NonNull List<CatalogBinding> getBindings() {
        return List.copyOf(bindings);
    }

    public void initialize() {
        if (getId() != null) {
            throw new CatalogDomainException(
                    "이미 초기화된 CatalogEntry입니다.");
        }

        setId(new CatalogEntryId(UUID.randomUUID()));

        for (final CatalogBinding binding : bindings) {
            if (binding.getId() == null) {
                binding.initialize();
            }
        }
    }

    public void initializeIfNot() {
        if (getId() != null) {
            return;
        }

        initialize();
    }

    public @NonNull List<CatalogBinding> upsertBindings(final @NonNull List<CatalogBinding> candidates) {
        final List<CatalogBinding> added = new ArrayList<>();
        for (final CatalogBinding candidate : candidates) {
            if (containsBindingText(candidate.getBindingText())) {
                continue;
            }

            candidate.initializeIfNot();
            bindings.add(candidate);
            added.add(candidate);
        }
        return List.copyOf(added);
    }

    public void addBindings(final @NonNull List<CatalogBinding> added) {
        for (final CatalogBinding binding : added) {
            if (binding.getId() == null) {
                binding.initialize();
            }

            if (!bindings.contains(binding)) {
                bindings.add(binding);
            }
        }
    }

    public void removeBindings(final @NonNull List<CatalogBinding> removed) {
        bindings.removeAll(removed);
    }

    public void validateBindingTransferTo(final @NonNull CatalogEntry target) {
        if (!Objects.equals(variant.getClass(), target.variant.getClass())) {
            throw new CatalogDomainException(
                    "CatalogBinding transfer는 동일 CatalogEntry variant에서만 가능합니다.");
        }

        if (!Objects.equals(variant, target.variant)) {
            throw new CatalogDomainException(
                    "Article CatalogBinding transfer는 동일 Brand에서만 가능합니다.");
        }
    }

    private boolean containsBindingText(final @NonNull BindingText bindingText) {
        for (final CatalogBinding existing : bindings) {
            if (Objects.equals(existing.getBindingText(), bindingText)) {
                return true;
            }
        }

        return false;
    }
}
