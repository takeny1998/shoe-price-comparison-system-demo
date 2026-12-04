package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.mapper.ProfitDataMapper;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.handler.query.ProfitQueryHandler;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository.ProfitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Service
@Validated
@RequiredArgsConstructor
public class ProfitApplicationService implements ProfitQueryHandler {

    private final ProfitDataMapper profitDataMapper;

    private final ProfitRepository profitRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProfitFindResult> find(final @NonNull ProfitQuery query) {
        return profitRepository
                .findAll(profitDataMapper.toSearchCriteria(query)).stream()
                .map(profitDataMapper::toProfitResult)
                .toList();
    }
}
