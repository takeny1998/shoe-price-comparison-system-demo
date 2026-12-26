package demo.market.application.ports.output.repository;

import demo.market.domain.entity.Comparison;

public interface ComparisonRepository {
    void save(Comparison comparison);
}
