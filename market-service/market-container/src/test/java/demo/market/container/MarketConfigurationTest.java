package demo.market.container;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.exception.InvalidPricePeriodException;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxScheduler;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.market.application.ports.input.handler.query.ItemQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.market.application.ports.input.handler.query.UpdateQueryHandler;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.application.ports.input.message.listener.MarketMessageListener.CancellationRequest;
import demo.market.application.ports.input.message.listener.MarketMessageListener.ConfirmRequest;
import demo.market.application.ports.input.message.listener.MarketMessageListener.UpdateRequest;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.dataaccess.entity.ProfitEntity;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.dataaccess.repository.ComparisonJpaRepository;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Profit;
import demo.market.domain.entity.Update;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.ComparisonStatus;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import javax.sql.DataSource;

class MarketConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private MarketMessageListener listener;
    private UpdateRepository updates;
    private ComparisonOutboxScheduler comparisons;
    private JdbcTemplate sql;

    @BeforeEach
    void startMarket() {
        context.registerBean(Clock.class, () -> Clock.fixed(now, ZoneOffset.UTC));
        context.registerBean(MessageBus.class, () -> new MemoryMessageBus());
        context.registerBean(ValidatorFactory.class, () -> Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory());
        context.registerBean(Validator.class, () -> context.getBean(ValidatorFactory.class).getValidator());
        context.register(MarketConfiguration.class);
        context.refresh();
        listener = context.getBean(MarketMessageListener.class);
        updates = context.getBean(UpdateRepository.class);
        comparisons = context.getBean(ComparisonOutboxScheduler.class);
        sql = new JdbcTemplate(context.getBean(DataSource.class));
    }

    @AfterEach
    void closeMarket() {
        context.close();
    }

    @Test
    void rejectsMissingKeysAndInvalidMarketPricesAtTheInputPorts() {
        assertThrows(ConstraintViolationException.class, () -> listener.createUpdate(null));
        UpdateQueryHandler status = context.getBean(UpdateQueryHandler.class);
        assertThrows(ConstraintViolationException.class, () -> status.findStatus(null));
        assertThrows(ConstraintViolationException.class, () -> status.findStatus(new ReplacementId(null)));
        ProductId product = new ProductId(UUID.randomUUID());
        ItemId key = new ItemId(UUID.randomUUID());
        ItemQueryHandler items = context.getBean(ItemQueryHandler.class);
        assertThrows(ConstraintViolationException.class, () -> items.findActivePrice(null, key));
        assertThrows(ConstraintViolationException.class, () -> items.findActivePrice(product, null));
        UpdateRequest first = purchase(product, key, 1);
        UpdateRequest invalid =
                MarketMessageListener.UpdateRequest.builder()
                        .flowId(first.flowId())
                        .sagaId(first.sagaId())
                        .replacementId(first.replacementId())
                        .productId(product)
                        .revision(1)
                        .marketCode(" ")
                        .itemId(key)
                        .tradeType(TradeType.BUYING)
                        .price(BigDecimal.ZERO)
                        .collectedAt(now)
                        .validUntil(now.plusSeconds(60))
                        .build();
        ConstraintViolationException error =
                assertThrows(
                        ConstraintViolationException.class, () -> listener.createUpdate(invalid));
        assertEquals(2, error.getConstraintViolations().size());
    }

    @Test
    void rejectsInvalidUpdateRevisionAndPeriodBeforeWriting() {
        assertAll(
                () ->
                        assertThrows(
                                ConstraintViolationException.class,
                                () -> listener.createUpdate(updateRequest(0, now.plusSeconds(60)))),
                () ->
                        assertThrows(
                                ConstraintViolationException.class,
                                () ->
                                        listener.createUpdate(
                                                updateRequest(-1, now.plusSeconds(60)))),
                () ->
                        assertThrows(
                                InvalidPricePeriodException.class,
                                () -> listener.createUpdate(updateRequest(1, now))),
                () ->
                        assertThrows(
                                InvalidPricePeriodException.class,
                                () -> listener.createUpdate(updateRequest(1, now.minusSeconds(1)))),
                () ->
                        assertEquals(
                                0,
                                sql.queryForObject(
                                        "select count(*) from market_item", Integer.class)),
                () ->
                        assertEquals(
                                0,
                                sql.queryForObject(
                                        "select count(*) from market_update", Integer.class)),
                () ->
                        assertEquals(
                                0,
                                sql.queryForObject(
                                        "select count(*) from replacement_outbox", Integer.class)));
    }

    @Test
    void rollsBackPriceAndUpdateWhenTheResponseCannotBeRecordedThenAcceptsRetryOnce() {
        UpdateQueryHandler status = context.getBean(UpdateQueryHandler.class);
        UpdateRequest first = purchase(new ProductId(UUID.randomUUID()), new ItemId(UUID.randomUUID()), 1);
        sql.execute("alter table replacement_outbox add constraint stop_response check (1 = 0)");
        assertThrows(DataIntegrityViolationException.class, () -> listener.createUpdate(first));
        assertTrue(status.findStatus(first.replacementId()).isEmpty());
        assertEquals(0, sql.queryForObject("select count(*) from market_update", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from market_item", Integer.class));
        sql.execute("alter table replacement_outbox drop constraint stop_response");
        listener.createUpdate(first);
        listener.createUpdate(first);
        assertEquals(UpdateStatus.COMPLETED, status.findStatus(first.replacementId()).orElseThrow());
        assertEquals(1, sql.queryForObject("select count(*) from market_update", Integer.class));
        assertEquals(
                1, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
    }

    @Test
    void readsOnlyTheActiveSizeOfTheRequestedProductAndPreservesCorrectionHistory() {
        ProductId product = new ProductId(UUID.randomUUID());
        ItemId key = new ItemId(UUID.randomUUID());
        UpdateRequest first = purchase(product, key, 1);
        listener.createUpdate(first);
        Update previous = updates
                .findByReplacementId(first.replacementId())
                .orElseThrow();
        UpdateRequest second = purchase(product, new ItemId(UUID.randomUUID()), 2);
        listener.createUpdate(second);
        Update saved = updates
                .findByReplacementId(second.replacementId())
                .orElseThrow();
        ItemQueryHandler items = context.getBean(ItemQueryHandler.class);
        assertTrue(items.findActivePrice(product, key).isEmpty());
        assertTrue(items.findActivePrice(new ProductId(UUID.randomUUID()), second.itemId()).isEmpty());
        assertEquals(new Money(second.price()), items.findActivePrice(product, second.itemId()).orElseThrow());
        assertEquals(1, saved.histories().size());
        ItemHistory history = saved.histories().getFirst();
        assertEquals(previous.updateId(), history.previousUpdateId());
        assertEquals(key, history.itemId());
        assertEquals(history.id(), updates.getById(saved.updateId()).histories().getFirst().id());
        assertThrows(MarketNotFoundException.class, () ->
                updates.getStatusesByIds(List.of(previous.updateId(), new UpdateId(UUID.randomUUID()))));
    }

    @Test
    void missingCancellationTargetLeavesNoResponse() {
        CancellationRequest missing =
                MarketMessageListener.CancellationRequest.builder()
                        .flowId(UUID.randomUUID())
                        .sagaId(UUID.randomUUID())
                        .replacementId(new ReplacementId(UUID.randomUUID()))
                        .build();
        assertThrows(MarketNotFoundException.class, () -> listener.cancelUpdate(missing));
        assertEquals(
                0, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
    }

    @Test
    void repeatedCancellationRequeuesTheStoredReplyWithoutCancellingTheNextPrice() {
        ProductId product = new ProductId(UUID.randomUUID());
        ItemId item = new ItemId(UUID.randomUUID());
        UpdateRequest first = purchase(product, item, 1);
        listener.createUpdate(first);
        CancellationRequest cancel =
                MarketMessageListener.CancellationRequest.builder()
                        .flowId(first.flowId())
                        .sagaId(UUID.randomUUID())
                        .replacementId(first.replacementId())
                        .build();
        listener.cancelUpdate(cancel);
        String reply =
                "select message_id, flow_id, created_at, type, cast(payload as varchar),"
                    + " outbox_status from replacement_outbox where saga_id = ?";
        Map<String, Object> original = sql.queryForMap(reply, cancel.sagaId());
        assertEquals(
                1,
                sql.update(
                        "update replacement_outbox set outbox_status = 'COMPLETED' where saga_id ="
                            + " ?",
                        cancel.sagaId()));
        listener.createUpdate(purchase(product, item, 2));
        listener.cancelUpdate(cancel);

        assertEquals(original, sql.queryForMap(reply, cancel.sagaId()));
        assertEquals(
                2L,
                sql.queryForObject("select revision from market_item where active", Long.class));
    }

    @Test
    void restoresTheInactiveSizeFromItsOwnHistoryWhenTheLatestCorrectionIsCancelled() {
        ProductId product = new ProductId(UUID.randomUUID());
        ItemId size260 = new ItemId(UUID.randomUUID());
        ItemId size265 = new ItemId(UUID.randomUUID());
        ItemId size270 = new ItemId(UUID.randomUUID());
        listener.createUpdate(purchase(product, size260, 1));
        listener.createUpdate(purchase(product, size265, 2));
        listener.createUpdate(purchase(product, size270, 3));

        // 260은 두 번째 변경부터 비활성이고, 현재 활성 가격은 세 번째 변경의 270이다.
        String snapshot =
                """
                select item_id, update_id, revision, active, price, collected_at, valid_until
                from market_item where product_id = ? order by item_id
                """;
        List<Map<String, Object>> before = sql.queryForList(snapshot, product.value());
        assertEquals(3, before.size());
        assertEquals(
                2L,
                sql.queryForObject(
                        "select revision from market_item where item_id = ? and not active",
                        Long.class,
                        size260.value()));
        UpdateRequest correction = purchase(product, size260, 4);
        listener.createUpdate(correction);
        assertEquals(List.of(size260.value()), sql.queryForList(
                "select item_id from market_item where active", UUID.class));

        listener.cancelUpdate(
                MarketMessageListener.CancellationRequest.builder()
                        .flowId(correction.flowId())
                        .sagaId(UUID.randomUUID())
                        .replacementId(correction.replacementId())
                        .build());

        assertEquals(List.of(size270.value()), sql.queryForList(
                "select item_id from market_item where active", UUID.class));
        assertEquals(before, sql.queryForList(snapshot, product.value()));
    }

    @Test
    void restoringAPurchaseDoesNotExtendItsValidity() {
        ItemQueryHandler active = context.getBean(ItemQueryHandler.class);
        ProductId buyer = new ProductId(UUID.randomUUID());
        ItemId item = new ItemId(UUID.randomUUID());
        UpdateRequest first =
                MarketMessageListener.UpdateRequest.builder()
                        .flowId(UUID.randomUUID())
                        .sagaId(UUID.randomUUID())
                        .replacementId(new ReplacementId(UUID.randomUUID()))
                        .productId(buyer)
                        .revision(1)
                        .marketCode("A")
                        .itemId(item)
                        .tradeType(TradeType.BUYING)
                        .price(BigDecimal.valueOf(100_000))
                        .collectedAt(now.minusSeconds(30))
                        .validUntil(now)
                        .build();
        confirmAndCompare(first);
        UpdateRequest next = price(buyer, item, TradeType.BUYING, 120_000, 20);
        listener.createUpdate(next);
        assertEquals(new Money(next.price()), active.findActivePrice(buyer, item).orElseThrow());

        listener.cancelUpdate(
                MarketMessageListener.CancellationRequest.builder()
                        .flowId(next.flowId())
                        .sagaId(UUID.randomUUID())
                        .replacementId(next.replacementId())
                        .build());

        assertEquals(new Money(first.price()), active.findActivePrice(buyer, item).orElseThrow());
        UpdateRequest sale = price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 5);
        confirmAndCompare(sale);
        ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        assertTrue(profits.find(new ProfitQueryHandler.ProfitQuery(item)).isEmpty());
        assertEquals(
                2,
                sql.queryForObject(
                        "select count(*) from comparison_outbox where outbox_status = 'COMPLETED'",
                        Integer.class));
    }

    @Test
    void confirmsOnlyWhenTheComparisonRequestIsStoredAndIgnoresDuplicateConfirmation() {
        ConfirmRequest confirm = prepareSizeCorrection();
        Update saved = updates
                .findByReplacementId(confirm.replacementId())
                .orElseThrow();
        sql.execute("alter table comparison_outbox add constraint stop_confirm check (1 = 0)");
        assertThrows(DataIntegrityViolationException.class, () -> listener.confirmUpdate(confirm));
        assertNull(updates.getById(saved.updateId()).confirmedAt());
        assertEquals(
                0, sql.queryForObject("select count(*) from comparison_outbox", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
        sql.execute("alter table comparison_outbox drop constraint stop_confirm");
        listener.confirmUpdate(confirm);
        listener.confirmUpdate(confirm);
        Update confirmed = updates.getById(saved.updateId());
        assertEquals(now, confirmed.confirmedAt());
        assertEquals(saved.histories().getFirst().id(), confirmed.histories().getFirst().id());
        assertEquals(
                "STARTED",
                sql.queryForObject("select outbox_status from comparison_outbox", String.class));
    }

    @Test
    void recordsFailureWithoutUndoingConfirmationOrReopeningTheFailedComparison() {
        ConfirmRequest confirm = prepareSizeCorrection();
        Update saved = updates
                .findByReplacementId(confirm.replacementId())
                .orElseThrow();
        listener.confirmUpdate(confirm);
        sql.execute(
                "alter table comparison_outbox add constraint stop_complete check (outbox_status <>"
                    + " 'COMPLETED')");
        comparisons.processOutboxMessage();
        assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
        assertEquals(
                "FAILED",
                sql.queryForObject("select outbox_status from comparison_outbox", String.class));
        assertEquals(now, updates.getById(saved.updateId()).confirmedAt());
        sql.execute("alter table comparison_outbox drop constraint stop_complete");
        listener.confirmUpdate(confirm);
        comparisons.processOutboxMessage();
        assertEquals(
                "FAILED",
                sql.queryForObject("select outbox_status from comparison_outbox", String.class));
        assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
    }

    @Test
    void completesComparisonWithoutProfitWhenOnlyThePurchaseHasArrived() {
        UpdateRequest buy =
                MarketMessageListener.UpdateRequest.builder()
                        .flowId(UUID.randomUUID())
                        .sagaId(UUID.randomUUID())
                        .replacementId(new ReplacementId(UUID.randomUUID()))
                        .productId(new ProductId(UUID.randomUUID()))
                        .revision(1)
                        .marketCode("A")
                        .itemId(new ItemId(UUID.randomUUID()))
                        .tradeType(TradeType.BUYING)
                        .price(BigDecimal.TEN)
                        .collectedAt(now)
                        .validUntil(now.plusSeconds(60))
                        .build();
        listener.createUpdate(buy);
        listener.confirmUpdate(
                MarketMessageListener.ConfirmRequest.builder()
                        .flowId(buy.flowId())
                        .sagaId(buy.sagaId())
                        .replacementId(buy.replacementId())
                        .build());
        Update update = updates
                .findByReplacementId(buy.replacementId())
                .orElseThrow();
        assertEquals(now, update.confirmedAt());
        assertEquals(
                "STARTED",
                sql.queryForObject("select outbox_status from comparison_outbox", String.class));
        assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));

        comparisons.processOutboxMessage();

        assertEquals(
                "COMPLETED",
                sql.queryForObject(
                        "select outbox_status from comparison_outbox where update_id = ?",
                        String.class,
                        update.updateId().value()));
        assertEquals(
                List.of("COMPLETED"),
                sql.queryForList(
                        "select status from comparison where update_id = ?",
                        String.class,
                        update.updateId().value()));
        assertEquals(0, sql.queryForObject("select count(*) from profit", Integer.class));
    }

    @Test
    void isolatesFailedProfitWriteFromEarlierAndLaterComparisons() {
        ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        ItemId item = new ItemId(UUID.randomUUID());
        ProfitQuery history = new ProfitQueryHandler.ProfitQuery(item);
        ProductId buyer = new ProductId(UUID.randomUUID());
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 30));
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item,
                TradeType.SELLING, 150_000, 5));
        List<ProfitFindResult> original = profits.find(history);
        assertEquals(1, original.size());
        assertEquals(new Money(BigDecimal.valueOf(50_000)), original.getFirst().amount());

        sql.execute("alter table profit add constraint stop_new_profit check (amount <> 30000)");
        UpdateRequest next = price(buyer, item, TradeType.BUYING, 120_000, 2);
        confirmAndCompare(next);

        Update confirmed = updates
                .findByReplacementId(next.replacementId())
                .orElseThrow();
        assertEquals(now, confirmed.confirmedAt());
        ItemQueryHandler items = context.getBean(ItemQueryHandler.class);
        assertEquals(new Money(next.price()), items.findActivePrice(buyer, item).orElseThrow());
        assertEquals(original, profits.find(history));
        assertEquals(0, sql.queryForObject("select count(*) from comparison where update_id = ?",
                Integer.class, confirmed.updateId().value()));

        sql.execute("alter table profit drop constraint stop_new_profit");
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 130_000, 1));

        assertEquals(
                "FAILED",
                sql.queryForObject(
                        "select outbox_status from comparison_outbox where update_id = ?",
                        String.class,
                        confirmed.updateId().value()));
        List<ProfitFindResult> retained = profits.find(history);
        assertTrue(retained.contains(original.getFirst()));
        assertEquals(List.of(20_000, 50_000), retained.stream()
                .map(result -> result.amount().amount().intValueExact()).sorted()
                .toList());
    }

    @Test
    void reusesTheSameSaleWhenOnlyThePurchasePriceChanges() {
        ItemId item = new ItemId(UUID.randomUUID());
        ProductId buyer = new ProductId(UUID.randomUUID());
        ProductId seller = new ProductId(UUID.randomUUID());
        UpdateRequest first = price(buyer, item, TradeType.BUYING, 100_000, 30);
        UpdateRequest sale = price(seller, item, TradeType.SELLING, 150_000, 5);
        UpdateRequest second = price(buyer, item, TradeType.BUYING, 120_000, 1);
        for (UpdateRequest request : List.of(first, sale, second)) {
            confirmAndCompare(request);
        }

        UUID firstId = updates
                .findByReplacementId(first.replacementId())
                .orElseThrow().updateId().value();
        UUID secondId = updates
                .findByReplacementId(second.replacementId())
                .orElseThrow().updateId().value();
        UUID saleId = updates
                .findByReplacementId(sale.replacementId())
                .orElseThrow().updateId().value();
        assertNotEquals(firstId, secondId);
        assertEquals(List.of(firstId, secondId), sql.queryForList(
                "select buying_update_id from profit order by buying_price", UUID.class));
        assertEquals(
                List.of(saleId, saleId),
                sql.queryForList("select selling_update_id from profit", UUID.class));
        assertEquals(List.of(50_000, 30_000), sql.queryForList(
                "select amount from profit order by buying_price", Integer.class));
    }

    @Test
    void recordsANewObservationAtTheSamePriceButNotARepeatedConfirmation() {
        ItemId item = new ItemId(UUID.randomUUID());
        ProductId buyer = new ProductId(UUID.randomUUID());
        ProductId seller = new ProductId(UUID.randomUUID());
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 30));
        confirmAndCompare(price(seller, item, TradeType.SELLING, 150_000, 5));
        assertEquals(List.of(50_000), sql.queryForList("select amount from profit", Integer.class));

        ConfirmRequest confirmation = confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 1));
        List<UUID> recorded = sql.queryForList("select id from profit order by id", UUID.class);
        assertEquals(
                List.of(50_000, 50_000),
                sql.queryForList("select amount from profit", Integer.class));
        assertEquals(
                2,
                sql.queryForObject(
                        "select count(distinct buying_update_id) from profit", Integer.class));

        listener.confirmUpdate(confirmation);
        comparisons.processOutboxMessage();
        assertEquals(recorded, sql.queryForList("select id from profit order by id", UUID.class));
    }

    @Test
    void confirmedSaleComparesAnActivePurchaseBeforeItsConfirmation() {
        ItemId item = new ItemId(UUID.randomUUID());
        UpdateRequest purchase = price(new ProductId(UUID.randomUUID()), item, TradeType.BUYING, 100_000, 30);
        UpdateRequest sale = price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 5);
        listener.createUpdate(purchase);
        assertEquals(
                0, sql.queryForObject("select count(*) from comparison_outbox", Integer.class));

        confirmAndCompare(sale);

        Update buying = updates
                .findByReplacementId(purchase.replacementId())
                .orElseThrow();
        Update selling = updates
                .findByReplacementId(sale.replacementId())
                .orElseThrow();
        assertNull(buying.confirmedAt());
        assertNotNull(selling.confirmedAt());
        assertEquals(
                List.of(50_000),
                sql.queryForList(
                        """
                        select p.amount from profit p join comparison c on c.id = p.comparison_id
                        where c.update_id = ? and p.buying_update_id = ? and p.selling_update_id = ?
                        """,
                        Integer.class,
                        selling.updateId().value(),
                        buying.updateId().value(),
                        selling.updateId().value()));
    }

    @Test
    void comparesBothSizesAfterCorrectionButUsesOnlyTheActivePurchase() {
        ProductId buyer = new ProductId(UUID.randomUUID());
        ItemId size260 = new ItemId(UUID.randomUUID());
        ItemId size265 = new ItemId(UUID.randomUUID());
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), size260,
                TradeType.SELLING, 15, 5));
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), size265,
                TradeType.SELLING, 20, 5));
        listener.createUpdate(purchase(buyer, size260, 1));
        UpdateRequest correction = purchase(buyer, size265, 2);
        confirmAndCompare(correction);

        Update update = updates
                .findByReplacementId(correction.replacementId())
                .orElseThrow();
        UUID comparison = sql.queryForObject("select id from comparison where update_id = ?",
                UUID.class, update.updateId().value());
        List<UUID> targets =
                sql.queryForList(
                        "select item_id from comparison_item where comparison_id = ?",
                        UUID.class,
                        comparison);
        assertEquals(2, targets.size());
        assertTrue(targets.containsAll(List.of(size260.value(), size265.value())));
        assertEquals(List.of(size265.value()), sql.queryForList(
                "select item_id from profit where comparison_id = ?", UUID.class, comparison));
    }

    @Test
    void isolatesSizeHistoriesAfterCorrection() {
        ProfitQueryHandler query = context.getBean(ProfitQueryHandler.class);
        ProductId buyer = new ProductId(UUID.randomUUID());
        ItemId size260 = new ItemId(UUID.randomUUID());
        ItemId size265 = new ItemId(UUID.randomUUID());
        ProfitQuery history260 = new ProfitQueryHandler.ProfitQuery(size260);
        ProfitQuery history265 = new ProfitQueryHandler.ProfitQuery(size265);
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), size260,
                TradeType.SELLING, 15, 5));
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), size265,
                TradeType.SELLING, 20, 5));
        confirmAndCompare(purchase(buyer, size260, 1));
        List<ProfitFindResult> original = query.find(history260);
        assertEquals(1, original.size());
        assertEquals(new Money(BigDecimal.valueOf(5)), original.getFirst().amount());
        assertTrue(query.find(history265).isEmpty());

        confirmAndCompare(purchase(buyer, size265, 2));

        List<ProfitFindResult> retained = query.find(history260);
        assertEquals(1, retained.size(), "260의 기존 차액만 남아야 한다");
        assertEquals(original, retained);
        List<ProfitFindResult> corrected = query.find(history265);
        assertEquals(1, corrected.size());
        assertEquals(size265, corrected.getFirst().itemId());
        assertEquals(new Money(BigDecimal.TEN), corrected.getFirst().amount());
        assertNotEquals(original.getFirst().id(), corrected.getFirst().id());
    }

    @Test
    void readsOnlyTheRequestedItemAndKeepsOriginalPriceSources() {
        ItemId target = new ItemId(UUID.randomUUID());
        ItemId other = new ItemId(UUID.randomUUID());
        UUID buying = UUID.randomUUID();
        UUID selling = UUID.randomUUID();
        ProfitEntity profit =
                ProfitEntity.builder()
                        .id(UUID.randomUUID())
                        .itemId(target.value())
                        .buyingUpdateId(buying)
                        .sellingUpdateId(selling)
                        .buyingMarketCode("A")
                        .sellingMarketCode("B")
                        .buyingPrice(BigDecimal.TEN)
                        .sellingPrice(BigDecimal.valueOf(34))
                        .amount(BigDecimal.valueOf(24))
                        .build();
        ComparisonEntity comparison = ComparisonEntity.builder().id(UUID.randomUUID()).updateId(selling)
                .itemIds(List.of(target.value(), other.value())).createdAt(now).status(ComparisonStatus.COMPLETED)
                .profits(List.of(profit)).failureMessages(List.of()).build();
        ComparisonJpaRepository repository = context.getBean(ComparisonJpaRepository.class);
        repository.save(comparison);
        Comparison restored = context.getBean(ComparisonDataAccessMapper.class)
                .toDomain(repository
                .findById(comparison.id())
                .orElseThrow());
        Profit storedProfit = restored.profits().getFirst();
        assertEquals(new UpdateId(buying), storedProfit.buyingUpdateId());
        assertEquals(new UpdateId(selling), storedProfit.sellingUpdateId());
        ProfitQueryHandler query = context.getBean(ProfitQueryHandler.class);
        assertTrue(query.find(new ProfitQueryHandler.ProfitQuery(other)).isEmpty());
        ProfitFindResult expected =
                ProfitQueryHandler.ProfitFindResult.builder()
                        .id(new ProfitId(profit.id()))
                        .buyingUpdateId(new UpdateId(profit.buyingUpdateId()))
                        .sellingUpdateId(new UpdateId(profit.sellingUpdateId()))
                        .itemId(target)
                        .buyingMarketCode("A")
                        .sellingMarketCode("B")
                        .buyingPrice(new Money(BigDecimal.TEN))
                        .sellingPrice(new Money(BigDecimal.valueOf(34)))
                        .amount(new Money(BigDecimal.valueOf(24)))
                        .createdAt(now)
                        .build();
        assertEquals(List.of(expected), query.find(new ProfitQueryHandler.ProfitQuery(target)));
    }

    @Test
    void readsOneOrSeveralSpreadsInOneStatementWithoutLoadingEntities() {
        ItemId item = new ItemId(UUID.randomUUID());
        ProductId buyer = new ProductId(UUID.randomUUID());
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 30));
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 20));

        ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        ProfitQuery query = new ProfitQueryHandler.ProfitQuery(item);
        Statistics statistics = context.getBean(EntityManagerFactory.class)
                .unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        assertEquals(1, profits.find(query).size());
        assertEquals(1, statistics.getPrepareStatementCount());
        assertEquals(0, statistics.getEntityLoadCount());

        confirmAndCompare(price(buyer, item, TradeType.BUYING, 120_000, 10));
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 130_000, 1));
        statistics.clear();
        List<ProfitFindResult> history = profits.find(query);
        assertEquals(List.of(20_000, 30_000, 50_000), history.stream()
                .map(row -> row.amount().amount().intValueExact()).sorted()
                .toList());
        assertEquals(1, statistics.getPrepareStatementCount());
        assertEquals(0, statistics.getEntityLoadCount());
    }

    private MarketMessageListener.UpdateRequest purchase(ProductId product, ItemId item, long revision) {
        return MarketMessageListener.UpdateRequest.builder()
                .flowId(UUID.randomUUID())
                .sagaId(UUID.randomUUID())
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .productId(product)
                .revision(revision)
                .marketCode("A")
                .itemId(item)
                .tradeType(TradeType.BUYING)
                .price(BigDecimal.TEN)
                .collectedAt(now)
                .validUntil(now.plusSeconds(60))
                .build();
    }

    private MarketMessageListener.UpdateRequest updateRequest(long revision, Instant validUntil) {
        return MarketMessageListener.UpdateRequest.builder()
                .flowId(UUID.randomUUID())
                .sagaId(UUID.randomUUID())
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .productId(new ProductId(UUID.randomUUID()))
                .revision(revision)
                .marketCode("A")
                .itemId(new ItemId(UUID.randomUUID()))
                .tradeType(TradeType.BUYING)
                .price(BigDecimal.TEN)
                .collectedAt(now)
                .validUntil(validUntil)
                .build();
    }

    private MarketMessageListener.UpdateRequest price(ProductId product, ItemId item, TradeType side,
                                                       int won, long ageSeconds) {
        return MarketMessageListener.UpdateRequest.builder()
                .flowId(UUID.randomUUID())
                .sagaId(UUID.randomUUID())
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .productId(product)
                .revision(1)
                .marketCode(side == TradeType.BUYING ? "A" : "B")
                .itemId(item)
                .tradeType(side)
                .price(BigDecimal.valueOf(won))
                .collectedAt(now.minusSeconds(ageSeconds))
                .validUntil(now.plusSeconds(60))
                .build();
    }

    private MarketMessageListener.ConfirmRequest prepareSizeCorrection() {
        ProductId product = new ProductId(UUID.randomUUID());
        listener.createUpdate(purchase(product, new ItemId(UUID.randomUUID()), 1));
        UpdateRequest correction = purchase(product, new ItemId(UUID.randomUUID()), 2);
        listener.createUpdate(correction);
        return MarketMessageListener.ConfirmRequest.builder()
                .flowId(correction.flowId())
                .sagaId(correction.sagaId())
                .replacementId(correction.replacementId())
                .build();
    }

    private MarketMessageListener.ConfirmRequest confirmAndCompare(MarketMessageListener.UpdateRequest request) {
        listener.createUpdate(request);
        ConfirmRequest confirmation =
                MarketMessageListener.ConfirmRequest.builder()
                        .flowId(request.flowId())
                        .sagaId(request.sagaId())
                        .replacementId(request.replacementId())
                        .build();
        listener.confirmUpdate(confirmation);
        comparisons.processOutboxMessage();
        return confirmation;
    }

    @Test
    void INV_1_같은_요청이라도_기간이_잘못되면_기존_응답을_재발행하지_않는다() {
        UpdateRequest first = updateRequest(1, now.plusSeconds(60));
        listener.createUpdate(first);
        sql.update("update replacement_outbox set outbox_status = 'COMPLETED'");
        UpdateRequest invalid = UpdateRequest.builder()
                .flowId(first.flowId()).sagaId(first.sagaId()).replacementId(first.replacementId())
                .productId(first.productId()).revision(first.revision()).marketCode(first.marketCode())
                .itemId(first.itemId()).tradeType(first.tradeType()).price(first.price())
                .collectedAt(now).validUntil(now).build();

        assertThrows(InvalidPricePeriodException.class, () -> listener.createUpdate(invalid));
        assertEquals(1, sql.queryForObject("select count(*) from market_update", Integer.class));
        assertEquals(List.of("COMPLETED"),
                sql.queryForList("select outbox_status from replacement_outbox", String.class));
    }

    @Test
    void cancelledNewCollectionRestoresPriceButOnlyANewerCollectionCanCompare() {
        ProductId buyer = new ProductId(UUID.randomUUID());
        ItemId item = new ItemId(UUID.randomUUID());
        confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 30));
        UpdateRequest increase = price(buyer, item, TradeType.BUYING, 160_000, 20);
        listener.createUpdate(increase);
        listener.cancelUpdate(MarketMessageListener.CancellationRequest.builder()
                .flowId(increase.flowId()).sagaId(UUID.randomUUID())
                .replacementId(increase.replacementId()).build());

        assertEquals(new Money(BigDecimal.valueOf(100_000)), context.getBean(ItemQueryHandler.class)
                .findActivePrice(buyer, item).orElseThrow());
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 10));
        ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        ProfitQueryHandler.ProfitQuery query = new ProfitQueryHandler.ProfitQuery(item);
        assertTrue(profits.find(query).isEmpty());

        confirmAndCompare(price(buyer, item, TradeType.BUYING, 100_000, 5));
        assertEquals(List.of(new Money(BigDecimal.valueOf(50_000))),
                profits.find(query).stream().map(row -> row.amount()).toList());
    }

    @Test
    void cancelledIdentificationCorrectionKeepsOriginalPriceEligibleWithinSameCollection() {
        ProductId buyer = new ProductId(UUID.randomUUID());
        ItemId original = new ItemId(UUID.randomUUID());
        confirmAndCompare(purchase(buyer, original, 1));
        UpdateRequest correction = purchase(buyer, new ItemId(UUID.randomUUID()), 2);
        listener.createUpdate(correction);
        listener.cancelUpdate(MarketMessageListener.CancellationRequest.builder()
                .flowId(correction.flowId()).sagaId(UUID.randomUUID())
                .replacementId(correction.replacementId()).build());

        confirmAndCompare(price(new ProductId(UUID.randomUUID()), original, TradeType.SELLING, 15, 5));
        assertEquals(List.of(new Money(BigDecimal.valueOf(5))), context.getBean(ProfitQueryHandler.class)
                .find(new ProfitQueryHandler.ProfitQuery(original)).stream().map(row -> row.amount()).toList());
    }

    @Test
    void storesProfitsOnlyWithTheirMessagesAndPublishesEachOnce() {
        ItemId item = new ItemId(UUID.randomUUID());
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item, TradeType.BUYING, 100_000, 5));
        sql.execute("alter table notification_outbox add constraint stop_notification check (1 = 0)");
        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 5));
        ProfitQuery query = new ProfitQuery(item);
        ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        assertTrue(profits.find(query).isEmpty());
        sql.execute("alter table notification_outbox drop constraint stop_notification");

        confirmAndCompare(price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 160_000, 5));
        List<List<Object>> expected = profits.find(query).stream()
                .map(row -> List.<Object>of(row.id().value(), row.buyingPrice().amount().longValueExact(),
                        row.sellingPrice().amount().longValueExact()))
                .toList();
        assertEquals(2, expected.size());

        NotificationOutboxScheduler notifications = context.getBean(NotificationOutboxScheduler.class);
        MessageBus bus = context.getBean(MessageBus.class);
        notifications.processOutboxMessage();
        List<List<Object>> published = Stream.of(bus.poll().orElseThrow(), bus.poll().orElseThrow())
                .map(message -> assertInstanceOf(ProfitFound.class, message.payload()))
                .map(row -> List.<Object>of(row.profitId(), row.buyingPrice().longValueExact(),
                        row.sellingPrice().longValueExact()))
                .toList();
        assertEquals(Set.copyOf(expected), Set.copyOf(published));

        notifications.processOutboxMessage();
        assertTrue(bus.poll().isEmpty());
    }
}
