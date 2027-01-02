package demo.collection.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.entity.ReplacementApproval;
import demo.collection.domain.event.CollectionItemUnchangedEvent;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.collection.domain.event.ReplacementApprovalEvent;
import demo.collection.domain.event.ReplacementApprovalFailedEvent;
import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;
import java.util.UUID;

class CollectionDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Product product =
            Product.builder()
                    .id(new ProductId(UUID.randomUUID()))
                    .marketId(new ProductMarketId("구매", "상품"))
                    .tradeType(TradeType.BUYING)
                    .build();
    private final Collection collection =
            Collection.builder()
                    .id(new CollectionId(UUID.randomUUID()))
                    .productId(product.productId())
                    .price(new Money(BigDecimal.TEN))
                    .period(new PriceValidityPeriod(now.minusSeconds(30), now.plusSeconds(60)))
                    .build();
    private final CollectionDomainServiceImpl service = new CollectionDomainServiceImpl(clock);

    @Nested
    class UpdateItem {
        @Test
        void INV_2_재식별해도_관측값을_유지한다() {
            service.createCollection(product, collection);
            ItemId first = new ItemId(UUID.randomUUID());
            ItemId second = new ItemId(UUID.randomUUID());
            service.updateItem(product, collection, first);
            assertInstanceOf(
                    CollectionItemUnchangedEvent.class,
                    service.updateItem(product, collection, first));
            assertEquals(1, collection.revision());
            CollectionItemUpdatedEvent event =
                    assertInstanceOf(
                            CollectionItemUpdatedEvent.class,
                            service.updateItem(product, collection, second));
            assertEquals(second, event.itemId());
            assertEquals(2, collection.revision());
            assertEquals(now.minusSeconds(30), collection.period().collectedAt());
            assertEquals(new Money(BigDecimal.TEN), collection.price());
        }

        @Test
        void INV_3_식별이_바뀔_때만_차수가_늘고_현재_차수만_승인한다() {
            service.createCollection(product, collection);
            ItemId first = new ItemId(UUID.randomUUID());
            ItemId second = new ItemId(UUID.randomUUID());
            Random random = new Random(35);
            long expectedRevision = 0;
            ItemId last = null;

            for (int step = 0; step < 300; step++) {
                ItemId next = random.nextBoolean() ? first : second;
                if (!next.equals(last)) {
                    expectedRevision++;
                }
                service.updateItem(product, collection, next);
                last = next;
                boolean matches = random.nextBoolean();
                long revision = matches ? expectedRevision : expectedRevision + 1;
                ReplacementApprovalEvent event =
                        service.approveReplacement(
                                product,
                                collection,
                                new ReplacementId(UUID.randomUUID()),
                                revision);
                assertEquals(
                        matches
                                ? ReplacementApprovalStatus.APPROVED
                                : ReplacementApprovalStatus.FAILED,
                        event.approval().status());

                assertEquals(expectedRevision, collection.revision());
                assertEquals(next, collection.itemId());
                assertEquals(now.minusSeconds(30), collection.period().collectedAt());
                assertEquals(new Money(BigDecimal.TEN), collection.price());
            }
        }
    }

    @Nested
    class ApproveReplacement {
        @Test
        void PRE_3_수집과_차수_불일치를_함께_알린다() {
            service.createCollection(product, collection);
            product.updateCollection(new CollectionId(UUID.randomUUID()), now);
            assertThrows(
                    CollectionDomainException.class,
                    () -> service.updateItem(product, collection, new ItemId(UUID.randomUUID())));
            ReplacementApprovalEvent result =
                    service.approveReplacement(
                            product, collection, new ReplacementId(UUID.randomUUID()), 1);
            assertInstanceOf(ReplacementApprovalFailedEvent.class, result);
            assertEquals(
                    List.of("요청한 수집보다 새로운 결과가 있습니다.", "수집 식별 순서가 일치하지 않습니다."),
                    result.failureMessages());
            assertEquals(ReplacementApprovalStatus.FAILED, result.approval().status());
        }

        @Test
        void PRE_3_수집과_차수를_각각_대조한다() {
            service.createCollection(product, collection);
            service.updateItem(product, collection, new ItemId(UUID.randomUUID()));
            ReplacementApprovalEvent wrongRevision =
                    service.approveReplacement(
                            product, collection, new ReplacementId(UUID.randomUUID()), 2);
            assertEquals(List.of("수집 식별 순서가 일치하지 않습니다."), wrongRevision.failureMessages());
            product.updateCollection(new CollectionId(UUID.randomUUID()), now);
            ReplacementApprovalEvent wrongCollection =
                    service.approveReplacement(
                            product, collection, new ReplacementId(UUID.randomUUID()), 1);
            assertEquals(List.of("요청한 수집보다 새로운 결과가 있습니다."), wrongCollection.failureMessages());
        }
    }

    @Nested
    class CreateCollection {
        @Test
        void PRE_2_이전_수집은_현재_참조를_바꾸지_못한다() {
            CollectionId current = new CollectionId(UUID.randomUUID());
            product.updateCollection(current, now);
            assertThrows(
                    CollectionDomainException.class,
                    () -> service.createCollection(product, collection));
            assertEquals(current, product.collectionId());
        }

        @Test
        void PRE_2_다른_상품의_수집을_거절한다() {
            Product other =
                    Product.builder()
                            .id(new ProductId(UUID.randomUUID()))
                            .marketId(new ProductMarketId("구매", "다른 상품"))
                            .tradeType(TradeType.BUYING)
                            .build();
            assertThrows(
                    CollectionDomainException.class,
                    () -> service.createCollection(other, collection));
            assertNull(other.collectionId());
            assertNull(other.collectedAt());
        }

        @Test
        void PRE_2_같은_시각은_최신_수집을_바꾸지_않는다() {
            CollectionId current = new CollectionId(UUID.randomUUID());
            product.updateCollection(current, collection.period().collectedAt());

            assertThrows(
                    CollectionDomainException.class,
                    () -> service.createCollection(product, collection));
            assertEquals(current, product.collectionId());
            assertTrue(collection.validate().isEmpty());
        }
    }

    @Nested
    class CancelReplacement {
        @Test
        void PRE_3_승인된_수집과_차수만_취소한다() {
            service.createCollection(product, collection);
            service.updateItem(product, collection, new ItemId(UUID.randomUUID()));
            ReplacementId replacement = new ReplacementId(UUID.randomUUID());
            ReplacementApproval approval =
                    service.approveReplacement(product, collection, replacement, 1).approval();

            assertThrows(
                    CollectionDomainException.class,
                    () ->
                            service.cancelReplacement(
                                    approval, new CollectionId(UUID.randomUUID()), 1));
            assertThrows(
                    CollectionDomainException.class,
                    () -> service.cancelReplacement(approval, collection.id(), 2));
            assertEquals(ReplacementApprovalStatus.APPROVED, approval.status());

            assertEquals(
                    ReplacementApprovalStatus.CANCELLED,
                    service.cancelReplacement(approval, collection.id(), 1).approval().status());
        }

        @Test
        void PRE_3_실패한_승인은_취소할_수_없다() {
            service.createCollection(product, collection);
            service.updateItem(product, collection, new ItemId(UUID.randomUUID()));
            ReplacementApproval rejected =
                    service.approveReplacement(
                                    product, collection, new ReplacementId(UUID.randomUUID()), 2)
                            .approval();

            ReplacementApprovalEvent result =
                    service.cancelReplacement(rejected, collection.id(), 2);

            assertInstanceOf(ReplacementApprovalFailedEvent.class, result);
            assertEquals(ReplacementApprovalStatus.FAILED, result.approval().status());
            assertEquals(List.of("승인된 교체만 취소할 수 있습니다."), result.failureMessages());
        }
    }
}
