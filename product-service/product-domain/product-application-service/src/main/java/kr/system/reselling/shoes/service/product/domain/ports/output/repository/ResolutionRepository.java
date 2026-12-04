package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;

import java.util.List;
import java.util.Optional;

public interface ResolutionRepository {

    @NonNull Optional<Resolution> findById(@NonNull ResolutionId resolutionId);

    @NonNull List<Resolution> findAllByIds(@NonNull List<ResolutionId> resolutionIds);

    @NonNull List<Resolution> findAllByKeys(
            @NonNull BrandCode brandCode,
            @NonNull List<BindingText> articleTexts,
            @NonNull List<BindingText> sizeTexts);

    void saveAll(@NonNull List<Resolution> resolutions);

}
