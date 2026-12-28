package demo.collection.domain;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.event.CollectionItemUnchangedEvent;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.collection.domain.event.ReplacementApprovalFailedEvent;
import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CollectionDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Product product = Product.builder().id(new ProductId(UUID.randomUUID()))
            .marketId(new ProductMarketId("구매", "상품")).tradeType(TradeType.BUYING).build();
    private final Collection collection = Collection.builder().id(new CollectionId(UUID.randomUUID()))
            .productId(product.productId()).price(new Money(BigDecimal.TEN))
            .collectedAt(now.minusSeconds(30)).validUntil(now.plusSeconds(60)).build();
    private final CollectionDomainServiceImpl service = new CollectionDomainServiceImpl(clock);

    @Test
    void reidentificationPreservesObservation() {
        service.createCollection(product, collection);
        var first = new ItemId(UUID.randomUUID());
        var second = new ItemId(UUID.randomUUID());
        service.updateItem(product, collection, first);
        assertInstanceOf(CollectionItemUnchangedEvent.class, service.updateItem(product, collection, first));
        assertEquals(1, collection.revision());
        var event = assertInstanceOf(CollectionItemUpdatedEvent.class, service.updateItem(product, collection, second));
        assertEquals(second, event.itemId());
        assertEquals(2, collection.revision());
        assertEquals(now.minusSeconds(30), collection.collectedAt());
        assertEquals(new Money(BigDecimal.TEN), collection.price());
    }

    @Test
    void rejectsStaleIdentificationAndReportsBothApprovalMismatches() {
        service.createCollection(product, collection);
        product.updateCollection(new CollectionId(UUID.randomUUID()), now);
        assertThrows(CollectionDomainException.class,
                () -> service.updateItem(product, collection, new ItemId(UUID.randomUUID())));
        var result = service.approveReplacement(product, collection, new ReplacementId(UUID.randomUUID()), 1);
        assertInstanceOf(ReplacementApprovalFailedEvent.class, result);
        assertEquals(List.of("요청한 수집이 현재 수집이 아닙니다.", "수집 식별 순서가 일치하지 않습니다."), result.failureMessages());
        assertEquals(ReplacementApprovalStatus.FAILED, result.approval().status());
    }

    @Test
    void rejectsOlderCollectionBeforeUpdatingProduct() {
        var current = new CollectionId(UUID.randomUUID());
        product.updateCollection(current, now);
        assertThrows(CollectionDomainException.class, () -> service.createCollection(product, collection));
        assertEquals(current, product.collectionId());
    }

    @Test
    void refusesAnotherProductsCollectionBeforeChangingTheCurrentReference() {
        var other = Product.builder().id(new ProductId(UUID.randomUUID()))
                .marketId(new ProductMarketId("구매", "다른 상품")).tradeType(TradeType.BUYING).build();
        assertThrows(CollectionDomainException.class, () -> service.createCollection(other, collection));
        assertNull(other.collectionId());
        assertNull(other.collectedAt());
    }

    @Test
    void rejectsEachStaleApprovalConditionIndependently() {
        service.createCollection(product, collection);
        service.updateItem(product, collection, new ItemId(UUID.randomUUID()));
        var wrongRevision = service.approveReplacement(product, collection, new ReplacementId(UUID.randomUUID()), 2);
        assertEquals(List.of("수집 식별 순서가 일치하지 않습니다."), wrongRevision.failureMessages());
        product.updateCollection(new CollectionId(UUID.randomUUID()), now);
        var wrongCollection = service.approveReplacement(product, collection, new ReplacementId(UUID.randomUUID()), 1);
        assertEquals(List.of("요청한 수집이 현재 수집이 아닙니다."), wrongCollection.failureMessages());
    }
}
