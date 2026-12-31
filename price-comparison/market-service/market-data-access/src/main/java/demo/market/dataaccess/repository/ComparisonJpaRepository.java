package demo.market.dataaccess.repository;

import demo.market.dataaccess.entity.ComparisonEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComparisonJpaRepository extends JpaRepository<ComparisonEntity, UUID> {
    @Query("""
            select p.id as id, p.itemId as itemId,
                   p.buyingUpdateId as buyingUpdateId, p.sellingUpdateId as sellingUpdateId,
                   p.buyingMarketCode as buyingMarketCode, p.sellingMarketCode as sellingMarketCode,
                   p.buyingPrice as buyingPrice, p.sellingPrice as sellingPrice,
                   p.amount as amount, c.createdAt as createdAt
            from ProfitEntity p join p.comparison c
            where p.itemId = :itemId and :itemId member of c.itemIds
            """)
    List<ProfitRow> findProfitsByItemId(@Param("itemId") UUID itemId);

    interface ProfitRow {
        UUID getId();
        UUID getItemId();
        UUID getBuyingUpdateId();
        UUID getSellingUpdateId();
        String getBuyingMarketCode();
        String getSellingMarketCode();
        BigDecimal getBuyingPrice();
        BigDecimal getSellingPrice();
        BigDecimal getAmount();
        Instant getCreatedAt();
    }

    @Query("""
            select p.id as id, p.buyingPrice as buyingPrice, p.sellingPrice as sellingPrice
            from ProfitEntity p where p.published = false
            order by p.comparison.createdAt, p.id
            """)
    List<UnpublishedPrice> findUnpublished();

    interface UnpublishedPrice {
        UUID getId();
        BigDecimal getBuyingPrice();
        BigDecimal getSellingPrice();
    }

    @org.springframework.data.jpa.repository.Modifying
    @Query("update ProfitEntity p set p.published = true where p.id = :id and p.published = false")
    void markPublished(@Param("id") UUID id);
}
