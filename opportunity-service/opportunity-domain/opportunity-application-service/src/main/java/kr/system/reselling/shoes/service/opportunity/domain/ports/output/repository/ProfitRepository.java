package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface ProfitRepository {

    List<Profit> findAll(@NonNull SearchCriteria criteria);

    void saveAll(@NonNull List<Profit> profits);

    record SearchCriteria(
            @Nullable BigDecimal minProfit,
            @Nullable BigDecimal maxProfit,
            @Nullable Instant createdAfter
    ) {
        @Builder
        public SearchCriteria { }
    }
}
