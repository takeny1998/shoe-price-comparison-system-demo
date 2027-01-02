package demo.market.dataaccess.comparison.adapter;

import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.dataaccess.comparison.mapper.ComparisonDataAccessMapper;
import demo.market.dataaccess.comparison.repository.ComparisonJpaRepository;
import demo.market.domain.entity.Comparison;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ComparisonRepositoryImpl implements ComparisonRepository {
    private final ComparisonJpaRepository repository;

    private final ComparisonDataAccessMapper mapper;

    @Override
    public void save(final Comparison comparison) {
        repository.save(mapper.toEntity(comparison));
    }
}
