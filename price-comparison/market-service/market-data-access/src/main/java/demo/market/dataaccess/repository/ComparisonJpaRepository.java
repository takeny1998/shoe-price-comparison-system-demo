package demo.market.dataaccess.repository;

import demo.market.dataaccess.entity.ComparisonEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComparisonJpaRepository extends JpaRepository<ComparisonEntity, UUID> {
    @Query("select distinct c from ComparisonEntity c join c.itemIds itemId where itemId = :itemId")
    List<ComparisonEntity> findAllByItemId(@Param("itemId") UUID itemId);
}
