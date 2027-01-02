package demo;

import demo.asis.EveryMember;
import demo.asis.MembersTogether;
import demo.asis.UncheckedPrices;
import demo.asis.UnsavedDelivery;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.service.ProfitApplicationService.ProfitQuery;
import demo.notification.application.outbox.scheduler.DeliveryOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler.Evaluation;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener.Submission;
import demo.notification.application.ports.input.service.MemberApplicationService;
import demo.notification.application.ports.input.service.MemberApplicationService.Change;
import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.messaging.publisher.SimulatedDeliveryPublisher;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;

import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;

import javax.sql.DataSource;

final class Notebook implements AutoCloseable {
    record PriceChange(
            UUID collectionId,
            UUID replacementId,
            String status,
            List<String> reasons,
            @Nullable Long activePrice,
            List<Spread> history) {}

    record Spread(
            UUID id,
            UUID buyingUpdateId,
            UUID sellingUpdateId,
            long buyingWon,
            long sellingWon,
            long amountWon) {}

    record Delivery(List<Key> sent, List<String> attempts) {}

    /** 한 사이즈에 지금 저장된 두 가격과, 그 가격으로 기록한 차액. */
    record SizePrices(int size, @Nullable Long buying, @Nullable Long selling, @Nullable Long spread) {}

    private record Held(
            UUID flow, ProductId product, CollectionId collection, MessageEnvelope<?> approval) {}

    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant VALID_UNTIL = NOW.plusSeconds(60);
    private final ItemId item = new ItemId(UUID.randomUUID());
    private final ItemId correctedItem = new ItemId(UUID.randomUUID());
    private final DemoRuntime market;
    private final MessageLog messageLog = new MessageLog();
    private final ByteArrayOutputStream log = new ByteArrayOutputStream();
    private final AnnotationConfigApplicationContext members;
    private Optional<PurchaseOffer> currentOffer = Optional.empty();
    private Optional<Held> held = Optional.empty();
    private Optional<CollectionId> purchase = Optional.empty();
    private final Map<ItemId, ProductId> sellingProducts = new HashMap<>();
    private final UncheckedPrices uncheckedPrices = new UncheckedPrices();
    private final MembersTogether together;
    private final Map<String, Member> settings = new TreeMap<>();
    private Instant observedAt = NOW.minusSeconds(30);

    Notebook(boolean failFirstDelivery) {
        market = new DemoConfiguration().start(Clock.fixed(NOW, ZoneOffset.UTC));
        try {
            members =
                    DemoConfiguration.startNotification(Clock.fixed(NOW, ZoneOffset.UTC), market.bus(),
                            new SimulatedDeliveryPublisher(
                                    new PrintStream(log, true, StandardCharsets.UTF_8), failFirstDelivery));
        } catch (RuntimeException | Error failure) {
            market.close();
            throw failure;
        }
        together = new MembersTogether(members);
        settings("A", 5000, 50000, true);
        settings("B", 0, 50000, true);
    }

    PriceChange observe(TradeType side, long won, boolean delay) {
        if (side == TradeType.BUYING) {
            return buy(new PurchaseOffer(won, List.of()), delay);
        }
        return sell(item, won, delay);
    }

    PriceChange sellCorrectedSize(long won) {
        return sell(correctedItem, won, false);
    }

    private PriceChange sell(ItemId size, long won, boolean delay) {
        UUID flow = UUID.randomUUID();
        CollectionReceipt receipt = collect(flow, TradeType.SELLING, sizeCode(size), won, VALID_UNTIL);
        sellingProducts.put(size, receipt.productId());
        return identify(flow, receipt.productId(), receipt.collectionId(), size, size, delay);
    }

    private String sizeCode(ItemId size) {
        return size.equals(item) ? "001" : "002";
    }

    /** 비교하는 시각에 유효기간이 끝나는 구매가를 반영한다. */
    PriceChange buyExpired(long won) {
        UUID flow = UUID.randomUUID();
        CollectionReceipt receipt = collect(flow, TradeType.BUYING, "001", won, NOW);
        currentOffer = Optional.of(new PurchaseOffer(won, List.of()));
        purchase = Optional.of(receipt.collectionId());
        return identify(flow, receipt.productId(), receipt.collectionId(), item, item, false);
    }

    PriceChange buy(PurchaseOffer offer, boolean delay) {
        if (delay && held.isPresent()) {
            throw new IllegalStateException("보류한 승인을 먼저 재개하세요.");
        }
        UUID flow = UUID.randomUUID();
        CollectionReceipt receipt = collect(flow, TradeType.BUYING, "001", offer.screeningPriceWon(), VALID_UNTIL);
        currentOffer = Optional.of(offer);
        purchase = Optional.of(receipt.collectionId());
        return identify(flow, receipt.productId(), receipt.collectionId(), item, item, delay);
    }

    UUID collectOnly(long won) {
        CollectionReceipt receipt = collect(UUID.randomUUID(), TradeType.BUYING, "001", won, VALID_UNTIL);
        currentOffer = Optional.of(new PurchaseOffer(won, List.of()));
        return receipt.collectionId().value();
    }

    private CollectionReceipt collect(UUID flow, TradeType side, String productCode, long won, Instant validUntil) {
        CollectionId id = new CollectionId(UUID.randomUUID());
        CollectionCommand command =
                CollectionCommand.builder()
                        .flowId(flow)
                        .collectionId(id)
                        .marketCode(side == TradeType.BUYING ? "구매" : "판매")
                        .marketProductCode(productCode)
                        .tradeType(side)
                        .price(BigDecimal.valueOf(won))
                        .collectedAt(observedAt)
                        .validUntil(validUntil)
                        .build();
        CollectionReceipt receipt = market.collection().collect(command);
        observedAt = observedAt.plusNanos(1000000);
        return receipt;
    }

    PriceChange holdCorrection(UUID collectionId) {
        if (held.isPresent()) {
            throw new IllegalStateException("보류한 승인을 먼저 재개하세요.");
        }
        return correct(collectionId, true);
    }

    /** 260으로 식별한 구매가를 265로 고친다. 결과는 260의 상태다. */
    PriceChange correctSize(UUID collectionId) {
        return correct(collectionId, false);
    }

    private PriceChange correct(UUID collectionId, boolean delay) {
        CollectionId id = new CollectionId(collectionId);
        CollectionFindResult source = market.collection().findCollection(id)
                .orElseThrow(() -> new IllegalArgumentException("수집 번호를 확인하세요."));
        if (!item.equals(source.itemId())) {
            throw new IllegalArgumentException("260으로 식별된 수집만 정정할 수 있습니다.");
        }
        return identify(UUID.randomUUID(), source.productId(), id, correctedItem, item, delay);
    }

    private PriceChange identify(
            UUID flow, ProductId product, CollectionId id, ItemId target, ItemId shown, boolean delay) {
        updateItem(flow, id, target);
        if (delay) {
            held = Optional.of(new Held(flow, product, id, market.holdNext(ApprovalRequest.class)));
        } else {
            market.drainMessages();
        }
        return result(flow, product, id, shown);
    }

    private void updateItem(UUID flow, CollectionId id, ItemId target) {
        market.collection()
                .updateItem(
                        UpdateItemCommand.builder()
                                .flowId(flow)
                                .collectionId(id)
                                .itemId(target)
                                .build());
    }

    PriceChange resume() {
        Held previous = held.orElseThrow(() -> new IllegalStateException("보류 중인 승인이 없습니다."));
        market.dispatch(previous.approval());
        market.drainMessages();
        held = Optional.empty();
        return result(previous.flow(), previous.product(), previous.collection(), item);
    }

    /** 마지막 구매가의 사이즈를 다시 식별한다. 확인을 기다리는 교체가 있으면 식별만 바꾸고 기다린다. */
    void identifyPurchase(int size, boolean delay) {
        CollectionId id = purchase.orElseThrow(() -> new IllegalStateException("구매가를 먼저 수집하세요."));
        ItemId target = size == 260 ? item : correctedItem;
        if (held.isPresent()) {
            updateItem(UUID.randomUUID(), id, target);
            return;
        }
        CollectionFindResult source = market.collection().findCollection(id).orElseThrow();
        if (target.equals(source.itemId())) {
            throw new IllegalArgumentException("이미 " + size + "으로 식별했습니다.");
        }
        identify(UUID.randomUUID(), source.productId(), id, target, target, delay);
    }

    List<SizePrices> board() {
        return List.of(prices(260, item), prices(265, correctedItem));
    }

    private SizePrices prices(int size, ItemId id) {
        Long buying = purchase.flatMap(market.collection()::findCollection)
                .map(source -> activePrice(source.productId(), id))
                .orElse(null);
        ProductId sale = sellingProducts.get(id);
        Long selling = sale == null ? null : activePrice(sale, id);
        Long spread = spreads(id).stream()
                .filter(row -> Objects.equals(row.buyingWon(), buying) && Objects.equals(row.sellingWon(), selling))
                .map(Spread::amountWon)
                .findFirst()
                .orElse(null);
        return new SizePrices(size, buying, selling, spread);
    }

    private @Nullable Long activePrice(ProductId product, ItemId size) {
        return market.items()
                .findActivePrice(product, size)
                .map(value -> value.amount().longValueExact())
                .orElse(null);
    }

    private PriceChange result(UUID flow, ProductId product, CollectionId id, ItemId shown) {
        ReplacementId replacement = market.replacements().findByFlowId(flow).orElseThrow();
        ReplacementResult result = market.replacements().findById(replacement).orElseThrow();
        Long price = activePrice(product, shown);
        return new PriceChange(
                id.value(),
                replacement.value(),
                result.status().name(),
                result.failures(),
                price,
                spreads(shown));
    }

    private List<Spread> spreads(ItemId size) {
        return market.profits().find(new ProfitQuery(size)).stream()
                        .map(
                                row ->
                                        new Spread(
                                                row.id().value(),
                                                row.buyingUpdateId().value(),
                                                row.sellingUpdateId().value(),
                                                row.buyingPrice().amount().longValueExact(),
                                                row.sellingPrice().amount().longValueExact(),
                                                row.amount().amount().longValueExact()))
                        .toList();
    }

    /** 앞에서 부른 뒤로 서비스들이 주고받은 메시지. */
    List<String> messages() {
        market.takeDelivered().forEach(messageLog::record);
        return messageLog.takeLines();
    }

    List<Submission> request() {
        return market.deliverProfits().stream().map(this::submission).toList();
    }

    private Submission submission(ProfitFound profit) {
        String id = profit.profitId().toString();
        return Submission.builder()
                .opportunity(members.getBean(OpportunityRepository.class).find(id).orElseThrow())
                .requests(members.getBean(QuoteRequestOutboxRepository.class).pending().stream()
                        .filter(request -> request.opportunity().id().equals(id))
                        .toList())
                .build();
    }

    Change settings(String member, long discount, long minimum, boolean subscribed) {
        Change change =
                Change.builder()
                        .memberId(member)
                        .subscribed(subscribed)
                        .discountWon(discount)
                        .minimumProfitWon(minimum)
                        .deliveryAvailable(true)
                        .build();
        members.getBean(MemberApplicationService.class).update(change);
        settings.put(member, Member.builder().id(member).subscribed(subscribed).discountWon(discount)
                .minimumProfitWon(minimum).deliveryAvailable(true).build());
        return change;
    }

    List<Evaluation> evaluate() {
        return currentOffer.map(offer -> members.getBean(QuoteRequestOutboxScheduler.class).processPending(offer))
                .orElseGet(List::of);
    }

    /** AS-IS. 회원 전체의 설정을 먼저 읽는다. */
    int readTogether() {
        return together.read();
    }

    /** AS-IS. 먼저 읽어 둔 설정으로 계산한다. */
    List<Evaluation> evaluateTogether() {
        return together.evaluate(requireOffer());
    }

    /** AS-IS. 회원 전체를 한 트랜잭션에 저장하다가 한 회원에서 실패한다. */
    List<MemberProgress> failTogether(String member) {
        return failReservation(member, () -> {
            try {
                together.save(requireOffer());
            } catch (DataIntegrityViolationException failure) {
                System.getLogger(Notebook.class.getName()).log(
                        System.Logger.Level.WARNING, "회원 전체의 저장이 롤백됐습니다.", failure);
            }
        });
    }

    /** AS-IS. 지금 가격으로 회원을 모두 계산한다. */
    List<EveryMember.Calculation> calculateEveryMember() {
        Long selling = Optional.ofNullable(sellingProducts.get(item)).map(sale -> activePrice(sale, item))
                .orElseThrow(() -> new IllegalStateException("판매가를 먼저 수집하세요."));
        return EveryMember.calculate(requireOffer(), selling, settings.values());
    }

    /** AS-IS. 보낼 알림을 저장하지 않고 정한 횟수만큼 전송한다. */
    List<List<Key>> deliverUnsaved(int attempts) {
        UnsavedDelivery delivery = new UnsavedDelivery(new SimulatedDeliveryPublisher(
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8), true));
        delivery.calculated(members.getBean(DeliveryOutboxRepository.class).pending());
        return IntStream.range(0, attempts).mapToObj(attempt -> delivery.send()).toList();
    }

    UncheckedPrices uncheckedPrices() {
        return uncheckedPrices;
    }

    private PurchaseOffer requireOffer() {
        return currentOffer.orElseThrow(() -> new IllegalStateException("구매가를 먼저 수집하세요."));
    }

    record MemberProgress(
            String opportunityId, String memberId, boolean completed,
            @Nullable String decision, boolean awaitingDelivery) {}

    List<MemberProgress> progress() {
        return new JdbcTemplate(members.getBean(DataSource.class)).query(
                """
                select q.opportunity_id, q.member_id, q.completed, n.decision,
                       coalesce(not d.delivered, false) as awaiting_delivery
                from quote_request q
                left join notification n using (opportunity_id, member_id)
                left join delivery_outbox d on d.opportunity_id = q.opportunity_id
                                            and d.member_id = q.member_id
                order by q.request_order
                """,
                DataClassRowMapper.newInstance(MemberProgress.class));
    }

    /** 한 회원의 전달 예약만 거절하면서 계산한다. */
    List<MemberProgress> failReservation(String member) {
        return failReservation(member, this::evaluate);
    }

    private List<MemberProgress> failReservation(String member, Runnable evaluation) {
        JdbcTemplate sql = new JdbcTemplate(members.getBean(DataSource.class));
        sql.execute("alter table delivery_outbox add constraint demo_stop check (member_id <> '%s') nocheck"
                .formatted(member));
        try {
            evaluation.run();
        } finally {
            sql.execute("alter table delivery_outbox drop constraint demo_stop");
        }
        return progress();
    }

    Delivery deliver() {
        log.reset();
        List<Key> sent = members.getBean(DeliveryOutboxScheduler.class).deliverPending();
        return new Delivery(sent, log.toString(StandardCharsets.UTF_8).lines().toList());
    }

    @Override
    public void close() {
        try (market) {
            members.close();
        }
    }
}
