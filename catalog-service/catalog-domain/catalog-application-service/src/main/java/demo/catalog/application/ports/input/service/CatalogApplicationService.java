package demo.catalog.application.ports.input.service;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.UUID;
import jakarta.validation.constraints.AssertTrue;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

public interface CatalogApplicationService {
    RegisterResult registerEntry(RegisterCommand command);

    CatalogBindingTransferResult transferBindings(TransferBindingsCommand command);

    void interpretObservation(InterpretationCommand command);

    Optional<CatalogEntryResult> findEntry(CatalogEntryId id);

    Optional<CatalogEntryResult> findBindingOwner(BindingText text);

    record RegisterCommand(List<BindingText> bindings) {
        public RegisterCommand {
            bindings = List.copyOf(bindings);
        }
        @AssertTrue(message = "같은 요청에 바인딩을 중복 등록할 수 없습니다.")
        public boolean isBindingListUnique() {
            return new HashSet<>(bindings).size() == bindings.size();
        }
    }

    record TransferBindingsCommand(CatalogEntryId sourceId, CatalogEntryId targetId) {
        @AssertTrue(message = "이전 출발지와 대상은 서로 달라야 합니다.")
        public boolean isEntryPairDistinct() {
            return !sourceId.equals(targetId);
        }
    }

    record InterpretationCommand(UUID flowId, ProductId productId, ObservationId observationId,
                                 BindingText binding, Instant changedAt) {}

    sealed interface CatalogBindingResult permits ArticleCatalogBindingResult {
        CatalogBindingId id();

        BindingText text();
    }

    record ArticleCatalogBindingResult(CatalogBindingId id, BindingText text) implements CatalogBindingResult {}

    record CatalogEntryResult(CatalogEntryId id, List<CatalogBindingResult> bindings) {
        public CatalogEntryResult {
            bindings = List.copyOf(bindings);
        }
    }

    record RegisterResult(CatalogEntryResult entry, List<CatalogBindingId> added) {
        public RegisterResult {
            added = List.copyOf(added);
        }
    }

    record CatalogBindingTransferResult(CatalogEntryId sourceId, CatalogEntryId targetId, List<CatalogBindingId> moved) {
        public CatalogBindingTransferResult {
            moved = List.copyOf(moved);
        }
    }
}
