package demo.notification.container;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.notification.application.outbox.scheduler.DeliveryOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler.Evaluation;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener.MarketPrices;
import demo.notification.application.ports.input.service.MemberApplicationService;
import demo.notification.application.ports.input.service.MemberApplicationService.Change;
import demo.notification.application.ports.input.service.NotificationApplicationService;
import demo.notification.application.ports.input.service.NotificationApplicationService.CalculationResponse;
import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;
import demo.notification.domain.valueobject.Quote.Calculated;

import jakarta.validation.ConstraintViolationException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

class NotificationConfigurationTest {
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private final DeliveryMessagePublisher channel = mock(DeliveryMessagePublisher.class);
    private final Opportunity opportunity =
            Opportunity.builder().id("첫 기회").buyingWon(100).sellingWon(150).build();
    private final MarketPrices prices =
            MarketPrices.builder().opportunityId("첫 기회").buyingWon(100).sellingWon(150).build();
    private final Change a =
            Change.builder()
                    .memberId("A")
                    .subscribed(true)
                    .discountWon(5)
                    .minimumProfitWon(55)
                    .deliveryAvailable(true)
                    .build();
    private final Change b =
            Change.builder()
                    .memberId("B")
                    .subscribed(true)
                    .discountWon(0)
                    .minimumProfitWon(50)
                    .deliveryAvailable(true)
                    .build();
    private final MemoryMessageBus bus = new MemoryMessageBus();
    private MemberApplicationService settings;
    private NotificationMessageListener requests;
    private NotificationApplicationService responses;
    private QuoteRequestOutboxScheduler quotes;
    private DeliveryOutboxScheduler deliveries;
    private JdbcTemplate sql;

    @BeforeEach
    void start() {
        context.registerBean(DeliveryMessagePublisher.class, () -> channel);
        context.registerBean(Clock.class, () -> Clock.systemUTC());
        context.registerBean(MessageBus.class, () -> bus);
        context.register(NotificationConfiguration.class);
        context.refresh();
        settings = context.getBean(MemberApplicationService.class);
        requests = context.getBean(NotificationMessageListener.class);
        responses = context.getBean(NotificationApplicationService.class);
        quotes = context.getBean(QuoteRequestOutboxScheduler.class);
        deliveries = context.getBean(DeliveryOutboxScheduler.class);
        sql = new JdbcTemplate(context.getBean(DataSource.class));
    }

    @Test
    void rejectsMalformedOrInconsistentQuotesWithoutConsumingThePendingRequest() {
        settings.update(a);
        QuoteRequest request = requests.request(prices)
                .orElseThrow().requests().getFirst();
        Key key = request.key();
        for (Quote invalid :
                List.of(
                        Quote.Rejected.builder().key(key).reason(null).build(),
                        Quote.Rejected.builder().key(key).reason(" ").build(),
                        Quote.Calculated.builder().key(key).netCostWon(-100).profitWon(999).build(),
                        Quote.Calculated.builder().key(null).netCostWon(95).profitWon(55).build(),
                        Quote.Calculated.builder()
                                .key(new QuoteRequest.Key(" ", "A"))
                                .netCostWon(95)
                                .profitWon(55)
                                .build())) {
            assertThrows(ConstraintViolationException.class,
                    () -> responses.evaluate(CalculationResponse.builder().requestKey(key).quote(invalid).build()));
        }
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        responses.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(new QuoteRequest.Key("첫 기회", null))
                                        .quote(request.calculate())
                                        .build()));
        settings.update(
                Change.builder()
                        .memberId("A")
                        .subscribed(true)
                        .discountWon(20)
                        .minimumProfitWon(55)
                        .deliveryAvailable(true)
                        .build());
        for (Calculated inconsistent :
                List.of(
                        Quote.Calculated.builder().key(key).netCostWon(95).profitWon(999).build(),
                        Quote.Calculated.builder().key(key).netCostWon(80).profitWon(70).build())) {
            assertThrows(
                    NotificationDomainException.class,
                    () ->
                            responses.evaluate(
                                    CalculationResponse.builder()
                                            .requestKey(key)
                                            .quote(inconsistent)
                                            .build()));
        }
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from delivery_outbox", Integer.class));
        assertEquals(
                Quote.Calculated.builder().key(key).netCostWon(95).profitWon(55).build(),
                quotes.processPending().getFirst().notification().quote());
        assertTrue(quotes.processPending().isEmpty());
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void rejectsInvalidCommandsBeforeWriting() {
        assertThrows(ConstraintViolationException.class, () -> settings.update(null));
        assertThrows(ConstraintViolationException.class, () -> requests.request(null));
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        responses.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(null)
                                        .quote(null)
                                        .build()));
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        settings.update(
                                Change.builder()
                                        .memberId(" ")
                                        .subscribed(true)
                                        .discountWon(0)
                                        .minimumProfitWon(0)
                                        .deliveryAvailable(true)
                                        .build()));
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        settings.update(
                                Change.builder()
                                        .memberId("A")
                                        .subscribed(true)
                                        .discountWon(5)
                                        .minimumProfitWon(-1)
                                        .deliveryAvailable(true)
                                        .build()));
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        requests.request(
                                MarketPrices.builder()
                                        .opportunityId("기회")
                                        .buyingWon(0)
                                        .sellingWon(120)
                                        .build()));
        assertThrows(
                ConstraintViolationException.class,
                () ->
                        requests.request(
                                MarketPrices.builder()
                                        .opportunityId("기회")
                                        .buyingWon(100)
                                        .sellingWon(0)
                                        .build()));
        assertTrue(
                requests.request(
                                MarketPrices.builder()
                                        .opportunityId("역전")
                                        .buyingWon(100)
                                        .sellingWon(95)
                                        .build())
                        .isEmpty());
        assertEquals(0, sql.queryForObject("select count(*) from member_settings", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from opportunity", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
    }

    @Test
    void ignoresAnUnrequestedResponseEvenWhenBothMemberAndOpportunityExist() {
        settings.update(a);
        requests.request(prices);
        settings.update(b);
        Key key = new QuoteRequest.Key(prices.opportunityId(), b.memberId());
        assertTrue(
                responses
                        .evaluate(
                                CalculationResponse.builder()
                                        .requestKey(key)
                                        .quote(
                                                Quote.Calculated.builder()
                                                        .key(key)
                                                        .netCostWon(90)
                                                        .profitWon(60)
                                                        .build())
                                        .build())
                        .isEmpty());
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from delivery_outbox", Integer.class));
        assertEquals(
                List.of(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("A")
                                .discountWon(5)
                                .build()),
                context.getBean(QuoteRequestOutboxRepository.class).pending());
        verifyNoInteractions(channel);
    }

    @Test
    void bindsPricesEvenBeforeTheFirstSubscriptionAndSkipsAcceptedMembers() {
        settings.update(
                Change.builder()
                        .memberId("B")
                        .subscribed(false)
                        .discountWon(0)
                        .minimumProfitWon(0)
                        .deliveryAvailable(true)
                        .build());
        assertTrue(requests.request(prices)
                .orElseThrow().requests().isEmpty());
        settings.update(a);
        assertThrows(
                NotificationDomainException.class,
                () ->
                        requests.request(
                                MarketPrices.builder()
                                        .opportunityId("첫 기회")
                                        .buyingWon(90)
                                        .sellingWon(150)
                                        .build()));
        assertEquals(
                List.of(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("A")
                                .discountWon(5)
                                .build()),
                requests.request(prices)
                        .orElseThrow().requests());
        settings.update(
                Change.builder()
                        .memberId("A")
                        .subscribed(true)
                        .discountWon(10)
                        .minimumProfitWon(60)
                        .deliveryAvailable(true)
                        .build());
        assertTrue(requests.request(prices)
                .orElseThrow().requests().isEmpty());
        settings.update(b);
        assertThrows(
                NotificationDomainException.class,
                () ->
                        requests.request(
                                MarketPrices.builder()
                                        .opportunityId("첫 기회")
                                        .buyingWon(100)
                                        .sellingWon(180)
                                        .build()));
        assertEquals(
                List.of(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("B")
                                .discountWon(0)
                                .build()),
                requests.request(prices)
                        .orElseThrow().requests());
        Evaluation first = quotes.processPending().getFirst();
        assertEquals(5, first.request().discountWon());
        assertEquals(60, first.notification().minimumProfitWon());
        assertEquals(NotificationDecision.BELOW_MINIMUM, first.notification().decision());
    }

    @Test
    void commitsEachRequestSeparatelyAndResumesAfterAnInterruptedInsert() {
        settings.update(a);
        settings.update(b);
        sql.execute("alter table quote_request add constraint stop_b check (member_id <> 'B')");
        assertThrows(DataIntegrityViolationException.class, () -> requests.request(prices)
                .orElseThrow().requests());
        assertEquals(
                List.of(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("A")
                                .discountWon(5)
                                .build()),
                context.getBean(QuoteRequestOutboxRepository.class).pending());
        sql.execute("alter table quote_request drop constraint stop_b");
        assertEquals(
                List.of(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("B")
                                .discountWon(0)
                                .build()),
                requests.request(prices)
                        .orElseThrow().requests());
        assertTrue(requests.request(prices)
                .orElseThrow().requests().isEmpty());
        assertEquals(2, quotes.processPending().size());
    }

    @Test
    void INV_12_앞_회원의_저장이_실패해도_뒤_회원을_계산하고_실패한_회원만_다시_계산한다() {
        settings.update(a);
        settings.update(b);
        List<QuoteRequest> submitted = requests.request(prices)
                .orElseThrow().requests();
        sql.execute("alter table delivery_outbox add constraint stop_a check (member_id <> 'A')");
        assertEquals(List.of(submitted.getLast()),
                quotes.processPending().stream().map(Evaluation::request).toList());
        assertEquals(
                List.of("B"), sql.queryForList("select member_id from notification", String.class));
        assertEquals(
                List.of("B"),
                sql.queryForList("select member_id from delivery_outbox", String.class));
        assertEquals(List.of(submitted.getFirst()), context.getBean(QuoteRequestOutboxRepository.class).pending());
        sql.execute("alter table delivery_outbox drop constraint stop_a");
        List<Evaluation> resumed = quotes.processPending();
        assertEquals(1, resumed.size());
        assertEquals(submitted.getFirst(), resumed.getFirst().request());
        assertTrue(quotes.processPending().isEmpty());
        when(channel.send(any())).thenReturn(true);
        final List<Key> submittedKeys = submitted
                .stream()
                .map(QuoteRequest::key)
                .toList();
        assertEquals(submittedKeys.reversed(), deliveries.deliverPending());
        assertTrue(deliveries.deliverPending().isEmpty());
        verify(channel).send((Quote.Calculated) submitted.getFirst().calculate());
        verify(channel).send((Quote.Calculated) submitted.getLast().calculate());
        verifyNoMoreInteractions(channel);
    }

    @Test
    void rollsBackEvaluationAndPendingDeliveryWhenRequestCompletionFails() {
        settings.update(a);
        List<QuoteRequest> submitted = requests.request(prices)
                .orElseThrow().requests();
        sql.execute(
                "alter table quote_request add constraint stop_completion check (not completed)");
        assertTrue(quotes.processPending().isEmpty());
        assertEquals(submitted, context.getBean(QuoteRequestOutboxRepository.class).pending());
        assertTrue(context.getBean(NotificationRepository.class).find(submitted.getFirst().key()).isEmpty());
        assertTrue(deliveries.deliverPending().isEmpty());
        verifyNoInteractions(channel);
    }

    @Test
    void retriesOnlyFailedDeliveryAndNeverReopensCompletedResult() {
        settings.update(a);
        settings.update(b);
        List<QuoteRequest> submitted = requests.request(prices)
                .orElseThrow().requests();
        Notification saved = quotes.processPending().getFirst().notification();
        Calculated first = (Quote.Calculated) saved.quote();
        Calculated second = (Quote.Calculated) submitted.getLast().calculate();
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(second)).thenReturn(true);
        CalculationResponse wrong = CalculationResponse.builder().requestKey(second.key()).quote(first).build();
        assertThrows(NotificationDomainException.class, () -> responses.evaluate(wrong));
        assertEquals(List.of(second.key()), deliveries.deliverPending());
        settings.update(
                Change.builder()
                        .memberId("A")
                        .subscribed(false)
                        .discountWon(0)
                        .minimumProfitWon(70)
                        .deliveryAvailable(false)
                        .build());
        assertEquals(
                saved,
                responses
                        .evaluate(
                                CalculationResponse.builder()
                                        .requestKey(first.key())
                                        .quote(first)
                                        .build())
                        .orElseThrow());
        assertEquals(List.of(first.key()), deliveries.deliverPending());
        assertThrows(NotificationDomainException.class, () -> responses.evaluate(wrong));
        assertThrows(
                NotificationDomainException.class,
                () ->
                        responses.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(first.key())
                                        .quote(
                                                Quote.Calculated.builder()
                                                        .key(first.key())
                                                        .netCostWon(80)
                                                        .profitWon(70)
                                                        .build())
                                        .build()));
        assertEquals(
                saved,
                responses
                        .evaluate(
                                CalculationResponse.builder()
                                        .requestKey(first.key())
                                        .quote(first)
                                        .build())
                        .orElseThrow());
        assertTrue(deliveries.deliverPending().isEmpty());
        verify(channel, times(2)).send(first);
        verify(channel).send(second);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void retriesOnlyTheUndeliveredOpportunityForTheSameMemberAtIdenticalPrices() {
        settings.update(a);
        requests.request(prices)
                .orElseThrow().requests();
        requests.request(
                MarketPrices.builder()
                        .opportunityId("다음 기회")
                        .buyingWon(100)
                        .sellingWon(150)
                        .build());
        List<Evaluation> evaluated = quotes.processPending();
        Calculated first = (Quote.Calculated) evaluated.getFirst().notification().quote();
        Calculated next = (Quote.Calculated) evaluated.getLast().notification().quote();
        assertNotEquals(first.key(), next.key());
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(next)).thenReturn(true);
        assertEquals(List.of(next.key()), deliveries.deliverPending());
        responses.evaluate(CalculationResponse.builder().requestKey(next.key()).quote(next).build());
        assertEquals(List.of(first.key()), deliveries.deliverPending());
        verify(channel, times(2)).send(first);
        verify(channel).send(next);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void lowerThresholdOnlyAppliesToTheNextOpportunityAfterACompletedMiss() {
        settings.update(
                Change.builder()
                        .memberId("A")
                        .subscribed(true)
                        .discountWon(5)
                        .minimumProfitWon(60)
                        .deliveryAvailable(true)
                        .build());
        QuoteRequest request = requests.request(prices)
                .orElseThrow().requests().getFirst();
        CalculationResponse response =
                CalculationResponse.builder()
                        .requestKey(request.key())
                        .quote(request.calculate())
                        .build();
        Notification missed = responses.evaluate(response)
                .orElseThrow();
        assertEquals(NotificationDecision.BELOW_MINIMUM, missed.decision());
        assertEquals(60, missed.minimumProfitWon());

        settings.update(a);
        assertEquals(missed, responses.evaluate(response).orElseThrow());
        assertTrue(deliveries.deliverPending().isEmpty());
        verifyNoInteractions(channel);

        QuoteRequest next =
                requests.request(
                                MarketPrices.builder()
                                        .opportunityId("다음 기회")
                                        .buyingWon(100)
                                        .sellingWon(150)
                                        .build())
                        .orElseThrow()
                        .requests()
                        .getFirst();
        Notification result = quotes.processPending().getFirst().notification();
        assertEquals(NotificationDecision.ELIGIBLE, result.decision());
        assertEquals(55, result.minimumProfitWon());
        Calculated calculated = (Quote.Calculated) next.calculate();
        when(channel.send(calculated)).thenReturn(true);
        assertEquals(List.of(next.key()), deliveries.deliverPending());
        verify(channel).send(calculated);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void INV_12_평가할_때_전달처가_없었다면_복구해도_같은_기회를_다시_보내지_않는다() {
        settings.update(a);
        QuoteRequest request = requests.request(prices).orElseThrow().requests().getFirst();
        settings.update(Change.builder().memberId("A").subscribed(true).discountWon(20)
                .minimumProfitWon(55).deliveryAvailable(false).build());

        Notification result = quotes.processPending().getFirst().notification();
        assertEquals(NotificationDecision.NO_DESTINATION, result.decision());
        assertEquals(request.calculate(), result.quote());
        settings.update(a);
        assertTrue(requests.request(prices).orElseThrow().requests().isEmpty());
        assertTrue(quotes.processPending().isEmpty());
        assertEquals(result, context.getBean(NotificationRepository.class).find(request.key()).orElseThrow());
        assertTrue(deliveries.deliverPending().isEmpty());
        verifyNoInteractions(channel);
    }

    @Test
    void INV_13_남는_상품을_알리는_메시지가_다시_와도_회원마다_한_번만_계산한다() {
        settings.update(a);
        settings.update(b);
        MessageEnvelope<ProfitFound> message = profitFound(UUID.randomUUID(), 100, 150);
        sql.execute("alter table quote_request add constraint stop_b check (member_id <> 'B')");
        bus.dispatch(message);
        assertEquals(1, bus.failed().size());
        assertEquals(1, sql.queryForObject("select count(*) from quote_request", Integer.class));
        sql.execute("alter table quote_request drop constraint stop_b");

        bus.dispatch(bus.failed().getFirst().message());
        bus.dispatch(message);
        assertEquals(1, bus.failed().size());
        List<Evaluation> evaluations = quotes.processPending();
        assertEquals(List.of("A", "B"), evaluations.stream().map(row -> row.request().memberId()).toList());

        bus.dispatch(message);
        assertTrue(quotes.processPending().isEmpty());
    }

    @Test
    void INV_9_같은_번호에_다른_가격이_오면_접수하지_않고_실패로_남긴다() {
        settings.update(a);
        UUID profitId = UUID.randomUUID();
        bus.dispatch(profitFound(profitId, 100, 150));
        bus.dispatch(profitFound(profitId, 90, 150));
        assertInstanceOf(NotificationDomainException.class, bus.failed().getFirst().cause());
        assertEquals(100, quotes.processPending().getFirst().request().opportunity().buyingWon());
    }

    private static MessageEnvelope<ProfitFound> profitFound(UUID profitId, long buyingWon, long sellingWon) {
        return new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), null, ProfitFound.builder()
                .profitId(profitId)
                .buyingPrice(BigDecimal.valueOf(buyingWon))
                .sellingPrice(BigDecimal.valueOf(sellingWon))
                .build());
    }
}
