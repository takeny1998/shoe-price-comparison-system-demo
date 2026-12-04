package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProfitCalculationId;

import java.util.Optional;

public interface ProfitCalculationRepository {

    void save(ProfitCalculation calculation);

    Optional<ProfitCalculation> findById(ProfitCalculationId id);
}
