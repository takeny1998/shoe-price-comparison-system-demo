package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResolutionGroupRepository {

    @NonNull List<ResolutionGroup> load(@NonNull Resolution shell);

    List<ResolutionGroup> findAllForGroupRebuild();

    void replaceGroups(
            @NonNull List<ResolutionGroupId> originalIds,
            @NonNull List<ResolutionGroup> rebuiltGroups);

    void saveAll(@NonNull List<ResolutionGroup> groups);

    void deleteAll(@NonNull List<ResolutionGroupId> groupIds);

    @NonNull PageResult<ResolutionGroupSummaryRow> findResolutionGroups(
            @Nullable String type,
            @Nullable ResolutionGroupStatus status,
            @NonNull PageQuery pageQuery);

    @NonNull Optional<ResolutionGroupDetailRow> findResolutionGroup(@NonNull UUID resolutionGroupId);

    record ResolutionGroupSummaryRow(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @Nullable BrandCode brandCode,
            @NonNull ResolutionGroupStatus status) {
    }

    record ResolutionGroupDetailRow(
            @NonNull UUID resolutionGroupId,
            @NonNull String type,
            @Nullable BrandCode brandCode,
            @NonNull ResolutionGroupStatus status,
            @NonNull List<ResolutionGroupBindingRow> bindings) {
        public ResolutionGroupDetailRow {
            bindings = List.copyOf(bindings);
        }
    }

    record ResolutionGroupBindingRow(
            @NonNull UUID resolutionId,
            @NonNull UUID catalogBindingId,
            @NonNull UUID catalogEntryId,
            @NonNull String binding,
            @Nullable String resolutionText,
            @NonNull ResolutionStatus status) {
    }
}
