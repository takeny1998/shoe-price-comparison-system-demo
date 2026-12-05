package demo.catalog.application.ports.input;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;
import demo.common.domain.CatalogEntryId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public interface CatalogApplicationService {
    RegisterResult registerEntry(RegisterCommand command);

    TransferResult transferBindings(TransferCommand command);

    Optional<CatalogEntryResult> findEntry(CatalogEntryId id);

    Optional<CatalogEntryResult> findBindingOwner(BindingText text);

    record RegisterCommand(List<BindingText> bindings) {
        public RegisterCommand {
            bindings = List.copyOf(bindings);
        }
    }

    record TransferCommand(CatalogEntryId sourceId, CatalogEntryId targetId) {
        public TransferCommand {
            Objects.requireNonNull(sourceId);
            Objects.requireNonNull(targetId);
            if (sourceId.equals(targetId)) {
                throw new IllegalArgumentException("이전 출발지와 대상은 서로 달라야 합니다.");
            }
        }
    }

    record BindingResult(CatalogBindingId id, BindingText text) {}

    record CatalogEntryResult(CatalogEntryId id, List<BindingResult> bindings) {
        public CatalogEntryResult {
            bindings = List.copyOf(bindings);
        }
    }

    record RegisterResult(CatalogEntryResult entry, List<CatalogBindingId> added) {
        public RegisterResult {
            added = List.copyOf(added);
        }
    }

    record TransferResult(CatalogEntryId sourceId, CatalogEntryId targetId, List<CatalogBindingId> moved) {
        public TransferResult {
            moved = List.copyOf(moved);
        }
    }
}
