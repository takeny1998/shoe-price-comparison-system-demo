package demo.collection.dataaccess.mapper;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CollectionDataAccessMapperTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Product product = Product.builder().id(new ProductId(UUID.randomUUID()))
            .marketId(new ProductMarketId("구매", "상품")).tradeType(TradeType.BUYING).build();
    private final Collection collection = Collection.builder().id(new CollectionId(UUID.randomUUID()))
            .productId(product.productId()).price(new Money(BigDecimal.TEN))
            .collectedAt(now.minusSeconds(30)).validUntil(now.plusSeconds(60)).build();

    @Test
    void restoresUnidentifiedAndIdentifiedObservations() {
        collection.initialize(now);
        var mapper = new CollectionDataAccessMapper();
        assertNull(mapper.toDomain(mapper.toEntity(collection)).itemId());
        var item = new ItemId(UUID.randomUUID());
        collection.updateItem(new ItemId(UUID.randomUUID()));
        collection.updateItem(item);
        var restored = mapper.toDomain(mapper.toEntity(collection));
        assertEquals(item, restored.itemId());
        assertEquals(2, restored.revision());
        assertEquals(collection.id(), restored.id());
        assertEquals(product.productId(), restored.productId());
        assertEquals(collection.price(), restored.price());
        assertEquals(collection.collectedAt(), restored.collectedAt());
        assertEquals(collection.validUntil(), restored.validUntil());
        assertEquals(now, restored.createdAt());
    }
}
