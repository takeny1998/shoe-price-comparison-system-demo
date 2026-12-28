package demo.market.container;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxScheduler;
import demo.market.application.ports.input.handler.query.ItemQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.input.handler.query.UpdateQueryHandler;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.dataaccess.entity.ProfitEntity;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.dataaccess.repository.ComparisonJpaRepository;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.ComparisonStatus;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class MarketConfigurationTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    private AnnotationConfigApplicationContext marketContext() {
        var context = new AnnotationConfigApplicationContext();
        context.registerBean(Clock.class, () -> clock);
        context.registerBean(MessageBus.class, () -> new MemoryMessageBus());
        context.registerBean(ValidatorFactory.class, () -> Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory());
        context.registerBean(Validator.class, () -> context.getBean(ValidatorFactory.class).getValidator());
        context.register(MarketConfiguration.class);
        context.refresh();
        return context;
    }

    @Test
    void readsOnlyTheRequestedItemAndKeepsOriginalPriceSources() {
        try (var context = marketContext()) {
            var target = new ItemId(UUID.randomUUID());
            var other = new ItemId(UUID.randomUUID());
            var buying = UUID.randomUUID();
            var selling = UUID.randomUUID();
            var profit = ProfitEntity.builder().id(UUID.randomUUID()).itemId(target.value())
                    .buyingUpdateId(buying).sellingUpdateId(selling).buyingMarketCode("A").sellingMarketCode("B")
                    .buyingPrice(BigDecimal.TEN).sellingPrice(BigDecimal.valueOf(34)).amount(BigDecimal.valueOf(24))
                    .build();
            var comparison = ComparisonEntity.builder().id(UUID.randomUUID()).updateId(selling)
                    .itemIds(List.of(target.value(), other.value())).createdAt(now).status(ComparisonStatus.COMPLETED)
                    .profits(List.of(profit)).failureMessages(List.of()).build();
            var repository = context.getBean(ComparisonJpaRepository.class);
            repository.save(comparison);
            var restored = context.getBean(ComparisonDataAccessMapper.class)
                    .toDomain(repository.findById(comparison.id()).orElseThrow());
            var storedProfit = restored.profits().getFirst();
            assertEquals(new UpdateId(buying), storedProfit.buyingUpdateId());
            assertEquals(new UpdateId(selling), storedProfit.sellingUpdateId());
            var query = context.getBean(ProfitQueryHandler.class);
            assertTrue(query.find(new ProfitQueryHandler.ProfitQuery(other)).isEmpty());
            var expected = new ProfitQueryHandler.ProfitFindResult(new ProfitId(profit.id()), target, "A", "B",
                    new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(34)), new Money(BigDecimal.valueOf(24)), now);
            assertEquals(List.of(expected), query.find(new ProfitQueryHandler.ProfitQuery(target)));
        }
    }

    private MarketMessageListener.UpdateRequest purchase(ProductId product, ItemId item, long revision) {
        return new MarketMessageListener.UpdateRequest(UUID.randomUUID(), UUID.randomUUID(),
                new ReplacementId(UUID.randomUUID()), product, revision, "A", item, TradeType.BUYING,
                new Money(BigDecimal.TEN), now, now.plusSeconds(60));
    }

    @Test
    void rejectsMissingKeysAndInvalidMarketPricesAtTheInputPorts() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            assertThrows(ConstraintViolationException.class, () -> listener.createUpdate(null));
            var status = context.getBean(UpdateQueryHandler.class);
            assertThrows(ConstraintViolationException.class, () -> status.findStatus(null));
            var product = new ProductId(UUID.randomUUID());
            var key = new ItemId(UUID.randomUUID());
            var items = context.getBean(ItemQueryHandler.class);
            assertThrows(ConstraintViolationException.class, () -> items.findActivePrice(null, key));
            assertThrows(ConstraintViolationException.class, () -> items.findActivePrice(product, null));
            var first = purchase(product, key, 1);
            var invalid = new MarketMessageListener.UpdateRequest(first.flowId(), first.sagaId(),
                    first.replacementId(), product, 1, " ", key, TradeType.BUYING,
                    new Money(BigDecimal.ZERO), now, now.plusSeconds(60));
            var error = assertThrows(ConstraintViolationException.class, () -> listener.createUpdate(invalid));
            assertEquals(2, error.getConstraintViolations().size());
        }
    }

    @Test
    void rollsBackPriceAndUpdateWhenTheResponseCannotBeRecordedThenAcceptsRetryOnce() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var status = context.getBean(UpdateQueryHandler.class);
            var first = purchase(new ProductId(UUID.randomUUID()), new ItemId(UUID.randomUUID()), 1);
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
            assertEquals(1, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void readsOnlyTheActiveSizeOfTheRequestedProductAndPreservesCorrectionHistory() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var product = new ProductId(UUID.randomUUID());
            var key = new ItemId(UUID.randomUUID());
            var first = purchase(product, key, 1);
            listener.createUpdate(first);
            var repo = context.getBean(UpdateRepository.class);
            var previous = repo.findByReplacementId(first.replacementId()).orElseThrow();
            var second = purchase(product, new ItemId(UUID.randomUUID()), 2);
            listener.createUpdate(second);
            var saved = repo.findByReplacementId(second.replacementId()).orElseThrow();
            var items = context.getBean(ItemQueryHandler.class);
            assertTrue(items.findActivePrice(product, key).isEmpty());
            assertTrue(items.findActivePrice(new ProductId(UUID.randomUUID()), second.itemId()).isEmpty());
            assertEquals(second.price(), items.findActivePrice(product, second.itemId()).orElseThrow());
            assertEquals(1, saved.histories().size());
            var history = saved.histories().getFirst();
            assertEquals(previous.updateId(), history.previousUpdateId());
            assertEquals(key, history.itemId());
            assertEquals(history.id(), repo.getById(saved.updateId()).histories().getFirst().id());
            assertThrows(MarketNotFoundException.class, () ->
                    repo.getStatusesByIds(List.of(previous.updateId(), new UpdateId(UUID.randomUUID()))));
        }
    }

    private MarketMessageListener.ConfirmRequest prepareSizeCorrection(MarketMessageListener listener) {
        var product = new ProductId(UUID.randomUUID());
        listener.createUpdate(purchase(product, new ItemId(UUID.randomUUID()), 1));
        var correction = purchase(product, new ItemId(UUID.randomUUID()), 2);
        listener.createUpdate(correction);
        return new MarketMessageListener.ConfirmRequest(correction.flowId(), correction.sagaId(),
                correction.replacementId());
    }

    @Test
    void confirmsOnlyWhenTheComparisonRequestIsStoredAndIgnoresDuplicateConfirmation() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var confirm = prepareSizeCorrection(listener);
            var repo = context.getBean(UpdateRepository.class);
            var saved = repo.findByReplacementId(confirm.replacementId()).orElseThrow();
            sql.execute("alter table comparison_outbox add constraint stop_confirm check (1 = 0)");
            assertThrows(DataIntegrityViolationException.class, () -> listener.confirmUpdate(confirm));
            assertNull(repo.getById(saved.updateId()).confirmedAt());
            assertEquals(0, sql.queryForObject("select count(*) from comparison_outbox", Integer.class));
            assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
            sql.execute("alter table comparison_outbox drop constraint stop_confirm");
            listener.confirmUpdate(confirm);
            listener.confirmUpdate(confirm);
            var confirmed = repo.getById(saved.updateId());
            assertEquals(now, confirmed.confirmedAt());
            assertEquals(saved.histories().getFirst().id(), confirmed.histories().getFirst().id());
            assertEquals("STARTED", sql.queryForObject("select outbox_status from comparison_outbox", String.class));
        }
    }

    @Test
    void recordsFailureWithoutUndoingConfirmationOrReopeningTheFailedComparison() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var confirm = prepareSizeCorrection(listener);
            var repo = context.getBean(UpdateRepository.class);
            var saved = repo.findByReplacementId(confirm.replacementId()).orElseThrow();
            listener.confirmUpdate(confirm);
            sql.execute("alter table comparison_outbox add constraint stop_complete check (outbox_status <> 'COMPLETED')");
            var executor = context.getBean(ComparisonOutboxScheduler.class);
            executor.processOutboxMessage();
            assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
            assertEquals("FAILED", sql.queryForObject("select outbox_status from comparison_outbox", String.class));
            assertEquals(now, repo.getById(saved.updateId()).confirmedAt());
            sql.execute("alter table comparison_outbox drop constraint stop_complete");
            listener.confirmUpdate(confirm);
            executor.processOutboxMessage();
            assertEquals("FAILED", sql.queryForObject("select outbox_status from comparison_outbox", String.class));
            assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));
        }
    }

    @Test
    void completesComparisonWithoutProfitWhenOnlyThePurchaseHasArrived() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var buy = new MarketMessageListener.UpdateRequest(UUID.randomUUID(), UUID.randomUUID(),
                    new ReplacementId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), 1, "A",
                    new ItemId(UUID.randomUUID()), TradeType.BUYING, new Money(BigDecimal.TEN),
                    now, now.plusSeconds(60));
            listener.createUpdate(buy);
            listener.confirmUpdate(new MarketMessageListener.ConfirmRequest(
                    buy.flowId(), buy.sagaId(), buy.replacementId()));
            var update = context.getBean(UpdateRepository.class).findByReplacementId(buy.replacementId()).orElseThrow();
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            assertEquals(now, update.confirmedAt());
            assertEquals("STARTED", sql.queryForObject("select outbox_status from comparison_outbox", String.class));
            assertEquals(0, sql.queryForObject("select count(*) from comparison", Integer.class));

            context.getBean(ComparisonOutboxScheduler.class).processOutboxMessage();

            assertEquals("COMPLETED", sql.queryForObject(
                    "select outbox_status from comparison_outbox where update_id = ?", String.class, update.updateId().value()));
            assertEquals(List.of("COMPLETED"), sql.queryForList(
                    "select status from comparison where update_id = ?", String.class, update.updateId().value()));
            assertEquals(0, sql.queryForObject("select count(*) from profit", Integer.class));
        }
    }

    private MarketMessageListener.UpdateRequest updateRequest(long revision, Instant validUntil) {
        return new MarketMessageListener.UpdateRequest(UUID.randomUUID(), UUID.randomUUID(),
                new ReplacementId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), revision,
                "A", new ItemId(UUID.randomUUID()), TradeType.BUYING,
                new Money(BigDecimal.TEN), now, validUntil);
    }

    @Test
    void rejectsInvalidUpdateRevisionAndPeriodBeforeWriting() {
        try (var context = marketContext()) {
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var listener = context.getBean(MarketMessageListener.class);
            assertAll(
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createUpdate(updateRequest(0, now.plusSeconds(60)))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createUpdate(updateRequest(-1, now.plusSeconds(60)))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createUpdate(updateRequest(1, now))),
                    () -> assertThrows(ConstraintViolationException.class,
                            () -> listener.createUpdate(updateRequest(1, now.minusSeconds(1)))),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from market_item", Integer.class)),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from market_update", Integer.class)),
                    () -> assertEquals(0, sql.queryForObject("select count(*) from replacement_outbox", Integer.class)));
        }
    }

    @Test
    void reusesTheSameSaleWhenOnlyThePurchasePriceChanges() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var updates = context.getBean(UpdateRepository.class);
            var item = new ItemId(UUID.randomUUID());
            var buyer = new ProductId(UUID.randomUUID());
            var seller = new ProductId(UUID.randomUUID());
            var first = price(buyer, item, TradeType.BUYING, 100_000, 30);
            var sale = price(seller, item, TradeType.SELLING, 150_000, 5);
            var second = price(buyer, item, TradeType.BUYING, 120_000, 1);
            for (var request : List.of(first, sale, second)) {
                confirmAndCompare(listener, comparisons, request);
            }

            var firstId = updates.findByReplacementId(first.replacementId()).orElseThrow().updateId().value();
            var secondId = updates.findByReplacementId(second.replacementId()).orElseThrow().updateId().value();
            var saleId = updates.findByReplacementId(sale.replacementId()).orElseThrow().updateId().value();
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            assertNotEquals(firstId, secondId);
            assertEquals(List.of(firstId, secondId), sql.queryForList(
                    "select buying_update_id from profit order by buying_price", UUID.class));
            assertEquals(List.of(saleId, saleId), sql.queryForList("select selling_update_id from profit", UUID.class));
            assertEquals(List.of(50_000, 30_000), sql.queryForList(
                    "select amount from profit order by buying_price", Integer.class));
        }
    }

    @Test
    void recordsANewObservationAtTheSamePriceButNotARepeatedConfirmation() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var item = new ItemId(UUID.randomUUID());
            var buyer = new ProductId(UUID.randomUUID());
            var seller = new ProductId(UUID.randomUUID());
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            confirmAndCompare(listener, comparisons, price(buyer, item, TradeType.BUYING, 100_000, 30));
            confirmAndCompare(listener, comparisons, price(seller, item, TradeType.SELLING, 150_000, 5));
            assertEquals(List.of(50_000), sql.queryForList("select amount from profit", Integer.class));

            var confirmation = confirmAndCompare(listener, comparisons,
                    price(buyer, item, TradeType.BUYING, 100_000, 1));
            var recorded = sql.queryForList("select id from profit order by id", UUID.class);
            assertEquals(List.of(50_000, 50_000), sql.queryForList("select amount from profit", Integer.class));
            assertEquals(2, sql.queryForObject("select count(distinct buying_update_id) from profit", Integer.class));

            listener.confirmUpdate(confirmation);
            comparisons.processOutboxMessage();
            assertEquals(recorded, sql.queryForList("select id from profit order by id", UUID.class));
        }
    }

    @Test
    void comparesBothSizesAfterCorrectionButUsesOnlyTheActivePurchase() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var buyer = new ProductId(UUID.randomUUID());
            var size260 = new ItemId(UUID.randomUUID());
            var size265 = new ItemId(UUID.randomUUID());
            confirmAndCompare(listener, comparisons, price(new ProductId(UUID.randomUUID()), size260,
                    TradeType.SELLING, 15, 5));
            confirmAndCompare(listener, comparisons, price(new ProductId(UUID.randomUUID()), size265,
                    TradeType.SELLING, 20, 5));
            listener.createUpdate(purchase(buyer, size260, 1));
            var correction = purchase(buyer, size265, 2);
            confirmAndCompare(listener, comparisons, correction);

            var update = context.getBean(UpdateRepository.class)
                    .findByReplacementId(correction.replacementId()).orElseThrow();
            var comparison = sql.queryForObject("select id from comparison where update_id = ?",
                    UUID.class, update.updateId().value());
            var targets = sql.queryForList("select item_id from comparison_item where comparison_id = ?",
                    UUID.class, comparison);
            assertEquals(2, targets.size());
            assertTrue(targets.containsAll(List.of(size260.value(), size265.value())));
            assertEquals(List.of(size265.value()), sql.queryForList(
                    "select item_id from profit where comparison_id = ?", UUID.class, comparison));
        }
    }

    @Test
    void confirmedSaleComparesAnActivePurchaseBeforeItsConfirmation() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var updates = context.getBean(UpdateRepository.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var item = new ItemId(UUID.randomUUID());
            var purchase = price(new ProductId(UUID.randomUUID()), item, TradeType.BUYING, 100_000, 30);
            var sale = price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 5);
            listener.createUpdate(purchase);
            assertEquals(0, sql.queryForObject("select count(*) from comparison_outbox", Integer.class));

            confirmAndCompare(listener, comparisons, sale);

            var buying = updates.findByReplacementId(purchase.replacementId()).orElseThrow();
            var selling = updates.findByReplacementId(sale.replacementId()).orElseThrow();
            assertNull(buying.confirmedAt());
            assertNotNull(selling.confirmedAt());
            assertEquals(List.of(50_000), sql.queryForList("""
                    select p.amount from profit p join comparison c on c.id = p.comparison_id
                    where c.update_id = ? and p.buying_update_id = ? and p.selling_update_id = ?
                    """, Integer.class, selling.updateId().value(), buying.updateId().value(), selling.updateId().value()));
        }
    }

    @Test
    void restoresTheInactiveSizeFromItsOwnHistoryWhenTheLatestCorrectionIsCancelled() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var product = new ProductId(UUID.randomUUID());
            var size260 = new ItemId(UUID.randomUUID());
            var size265 = new ItemId(UUID.randomUUID());
            var size270 = new ItemId(UUID.randomUUID());
            listener.createUpdate(purchase(product, size260, 1));
            listener.createUpdate(purchase(product, size265, 2));
            listener.createUpdate(purchase(product, size270, 3));

            // 260은 두 번째 변경부터 비활성이고, 현재 활성 가격은 세 번째 변경의 270이다.
            var snapshot = """
                    select item_id, update_id, revision, active, price, collected_at, valid_until
                    from market_item where product_id = ? order by item_id
                    """;
            var before = sql.queryForList(snapshot, product.value());
            assertEquals(3, before.size());
            assertEquals(2L, sql.queryForObject("select revision from market_item where item_id = ? and not active",
                    Long.class, size260.value()));
            var correction = purchase(product, size260, 4);
            listener.createUpdate(correction);
            assertEquals(List.of(size260.value()), sql.queryForList(
                    "select item_id from market_item where active", UUID.class));

            listener.cancelUpdate(new MarketMessageListener.CancellationRequest(
                    correction.flowId(), UUID.randomUUID(), correction.replacementId()));

            assertEquals(List.of(size270.value()), sql.queryForList(
                    "select item_id from market_item where active", UUID.class));
            assertEquals(before, sql.queryForList(snapshot, product.value()));
        }
    }

    private MarketMessageListener.ConfirmRequest confirmAndCompare(MarketMessageListener listener,
                                                                  ComparisonOutboxScheduler comparisons,
                                                                  MarketMessageListener.UpdateRequest request) {
        listener.createUpdate(request);
        var confirmation = new MarketMessageListener.ConfirmRequest(
                request.flowId(), request.sagaId(), request.replacementId());
        listener.confirmUpdate(confirmation);
        comparisons.processOutboxMessage();
        return confirmation;
    }

    private MarketMessageListener.UpdateRequest price(ProductId product, ItemId item, TradeType side,
                                                       int won, long ageSeconds) {
        return new MarketMessageListener.UpdateRequest(UUID.randomUUID(), UUID.randomUUID(),
                new ReplacementId(UUID.randomUUID()), product, 1, side == TradeType.BUYING ? "A" : "B", item,
                side, new Money(BigDecimal.valueOf(won)), now.minusSeconds(ageSeconds), now.plusSeconds(60));
    }

    @Test
    void missingCancellationTargetLeavesNoResponse() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var missing = new MarketMessageListener.CancellationRequest(
                    UUID.randomUUID(), UUID.randomUUID(), new ReplacementId(UUID.randomUUID()));
            assertThrows(MarketNotFoundException.class, () -> listener.cancelUpdate(missing));
            assertEquals(0, sql.queryForObject("select count(*) from replacement_outbox", Integer.class));
        }
    }

    @Test
    void repeatedCancellationRequeuesTheStoredReplyWithoutCancellingTheNextPrice() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var product = new ProductId(UUID.randomUUID());
            var item = new ItemId(UUID.randomUUID());
            var first = purchase(product, item, 1);
            listener.createUpdate(first);
            var cancel = new MarketMessageListener.CancellationRequest(
                    first.flowId(), UUID.randomUUID(), first.replacementId());
            listener.cancelUpdate(cancel);
            String reply = "select message_id, flow_id, created_at, type, cast(payload as varchar), outbox_status "
                    + "from replacement_outbox where saga_id = ?";
            var original = sql.queryForMap(reply, cancel.sagaId());
            assertEquals(1, sql.update("update replacement_outbox set outbox_status = 'COMPLETED' where saga_id = ?",
                    cancel.sagaId()));
            listener.createUpdate(purchase(product, item, 2));
            listener.cancelUpdate(cancel);

            assertEquals(original, sql.queryForMap(reply, cancel.sagaId()));
            assertEquals(2L, sql.queryForObject("select revision from market_item where active", Long.class));
        }
    }

    @Test
    void isolatesSizeHistoriesAfterCorrection() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var query = context.getBean(ProfitQueryHandler.class);
            var buyer = new ProductId(UUID.randomUUID());
            var size260 = new ItemId(UUID.randomUUID());
            var size265 = new ItemId(UUID.randomUUID());
            var history260 = new ProfitQueryHandler.ProfitQuery(size260);
            var history265 = new ProfitQueryHandler.ProfitQuery(size265);
            confirmAndCompare(listener, comparisons, price(new ProductId(UUID.randomUUID()), size260,
                    TradeType.SELLING, 15, 5));
            confirmAndCompare(listener, comparisons, price(new ProductId(UUID.randomUUID()), size265,
                    TradeType.SELLING, 20, 5));
            confirmAndCompare(listener, comparisons, purchase(buyer, size260, 1));
            var original = query.find(history260);
            assertEquals(1, original.size());
            assertEquals(new Money(BigDecimal.valueOf(5)), original.getFirst().amount());
            assertTrue(query.find(history265).isEmpty());

            confirmAndCompare(listener, comparisons, purchase(buyer, size265, 2));

            var retained = query.find(history260);
            assertEquals(1, retained.size(), "260의 기존 차액만 남아야 한다");
            assertEquals(original, retained);
            var corrected = query.find(history265);
            assertEquals(1, corrected.size());
            assertEquals(size265, corrected.getFirst().itemId());
            assertEquals(new Money(BigDecimal.TEN), corrected.getFirst().amount());
            assertNotEquals(original.getFirst().id(), corrected.getFirst().id());
        }
    }

    @Test
    void isolatesFailedProfitWriteFromEarlierAndLaterComparisons() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var profits = context.getBean(ProfitQueryHandler.class);
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            var item = new ItemId(UUID.randomUUID());
            var history = new ProfitQueryHandler.ProfitQuery(item);
            var buyer = new ProductId(UUID.randomUUID());
            confirmAndCompare(listener, comparisons, price(buyer, item, TradeType.BUYING, 100_000, 30));
            confirmAndCompare(listener, comparisons, price(new ProductId(UUID.randomUUID()), item,
                    TradeType.SELLING, 150_000, 5));
            var original = profits.find(history);
            assertEquals(1, original.size());
            assertEquals(new Money(BigDecimal.valueOf(50_000)), original.getFirst().amount());

            sql.execute("alter table profit add constraint stop_new_profit check (amount <> 30000)");
            var next = price(buyer, item, TradeType.BUYING, 120_000, 2);
            confirmAndCompare(listener, comparisons, next);

            var confirmed = context.getBean(UpdateRepository.class)
                    .findByReplacementId(next.replacementId()).orElseThrow();
            assertEquals(now, confirmed.confirmedAt());
            var items = context.getBean(ItemQueryHandler.class);
            assertEquals(next.price(), items.findActivePrice(buyer, item).orElseThrow());
            assertEquals(original, profits.find(history));
            assertEquals(0, sql.queryForObject("select count(*) from comparison where update_id = ?",
                    Integer.class, confirmed.updateId().value()));

            sql.execute("alter table profit drop constraint stop_new_profit");
            confirmAndCompare(listener, comparisons, price(buyer, item, TradeType.BUYING, 130_000, 1));

            assertEquals("FAILED", sql.queryForObject("select outbox_status from comparison_outbox where update_id = ?",
                    String.class, confirmed.updateId().value()));
            var retained = profits.find(history);
            assertTrue(retained.contains(original.getFirst()));
            assertEquals(List.of(20_000, 50_000), retained.stream()
                    .map(result -> result.amount().amount().intValueExact()).sorted().toList());
        }
    }

    @Test
    void restoringAPurchaseDoesNotExtendItsValidity() {
        try (var context = marketContext()) {
            var listener = context.getBean(MarketMessageListener.class);
            var comparisons = context.getBean(ComparisonOutboxScheduler.class);
            var active = context.getBean(ItemQueryHandler.class);
            var buyer = new ProductId(UUID.randomUUID());
            var item = new ItemId(UUID.randomUUID());
            var first = new MarketMessageListener.UpdateRequest(UUID.randomUUID(), UUID.randomUUID(),
                    new ReplacementId(UUID.randomUUID()), buyer, 1, "A", item, TradeType.BUYING,
                    new Money(BigDecimal.valueOf(100_000)), now.minusSeconds(30), now);
            confirmAndCompare(listener, comparisons, first);
            var next = price(buyer, item, TradeType.BUYING, 120_000, 20);
            listener.createUpdate(next);
            assertEquals(next.price(), active.findActivePrice(buyer, item).orElseThrow());

            listener.cancelUpdate(new MarketMessageListener.CancellationRequest(
                    next.flowId(), UUID.randomUUID(), next.replacementId()));

            assertEquals(first.price(), active.findActivePrice(buyer, item).orElseThrow());
            var sale = price(new ProductId(UUID.randomUUID()), item, TradeType.SELLING, 150_000, 5);
            confirmAndCompare(listener, comparisons, sale);
            var profits = context.getBean(ProfitQueryHandler.class);
            assertTrue(profits.find(new ProfitQueryHandler.ProfitQuery(item)).isEmpty());
            var sql = new JdbcTemplate(context.getBean(DataSource.class));
            assertEquals(2, sql.queryForObject("select count(*) from comparison_outbox where outbox_status = 'COMPLETED'",
                    Integer.class));
        }
    }
}
