package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.pagination.PageQuery;
import kr.system.reselling.shoes.domain.pagination.PageResult;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ResolutionFindResult;

import java.util.List;
import java.util.Optional;

public interface ResolutionRepository {

    @NonNull Optional<Resolution> findById(@NonNull ResolutionId resolutionId);

    @NonNull List<Resolution> findAllByIds(@NonNull List<ResolutionId> resolutionIds);

    @NonNull List<Resolution> findAllForGroupRebuild();

    @NonNull Resolution load(@NonNull Resolution shell);

    @NonNull List<Resolution> findAllByCatalogBindingIds(@NonNull List<CatalogBindingId> catalogBindingIds);

    @NonNull List<Resolution> findAllMatched(
            @NonNull CatalogEntryVariant variant,
            @NonNull List<CatalogBinding> bindings);

    void saveAll(@NonNull List<Resolution> resolutions);

    @NonNull PageResult<ResolutionFindResult> findPendingResolutions(
            @Nullable String type,
            @NonNull PageQuery pageQuery);

}
