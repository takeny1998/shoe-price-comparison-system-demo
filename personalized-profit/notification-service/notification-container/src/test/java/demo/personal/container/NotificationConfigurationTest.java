package demo.personal.container;

import demo.personal.application.ports.input.MemberSettings.Change;
import demo.personal.application.ports.input.MemberSettings;
import demo.personal.application.ports.input.NotificationHandler.CalculationResponse;
import demo.personal.application.ports.input.NotificationHandler;
import demo.personal.application.ports.input.PendingDeliveries;
import demo.personal.application.ports.input.PendingQuotes;
import demo.personal.application.ports.input.QuoteRequestHandler.MarketPrices;
import demo.personal.application.ports.input.QuoteRequestHandler;
import demo.personal.application.ports.output.DeliveryPublisher;
import demo.personal.application.ports.output.NotificationRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.NotificationDomainException;
import demo.personal.domain.Opportunity;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationConfigurationTest {
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private final DeliveryPublisher channel = mock(DeliveryPublisher.class);
    private final Opportunity opportunity = new Opportunity("첫 기회", 100, 150);
    private final MarketPrices prices = new MarketPrices("첫 기회", 100, 150);
    private final Change a = new Change("A", true, 5, 55, true);
    private final Change b = new Change("B", true, 0, 50, true);
    private MemberSettings settings;
    private QuoteRequestHandler requests;
    private NotificationHandler responses;
    private PendingQuotes quotes;
    private PendingDeliveries deliveries;
    private JdbcTemplate sql;

    @BeforeEach
    void start() {
        context.registerBean(DeliveryPublisher.class, () -> channel);
        context.register(NotificationConfiguration.class);
        context.refresh();
        settings = context.getBean(MemberSettings.class);
        requests = context.getBean(QuoteRequestHandler.class);
        responses = context.getBean(NotificationHandler.class);
        quotes = context.getBean(PendingQuotes.class);
        deliveries = context.getBean(PendingDeliveries.class);
        sql = context.getBean(JdbcTemplate.class);
    }

    @Test
    void rejectsMalformedOrInconsistentQuotesWithoutConsumingThePendingRequest() {
        settings.update(a);
        var request = requests.request(prices).orElseThrow().requests().getFirst();
        var key = request.key();
        for (Quote invalid : List.of(new Quote.Rejected(key, null), new Quote.Rejected(key, " "),
                new Quote.Calculated(key, -100, 999), new Quote.Calculated(null, 95, 55),
                new Quote.Calculated(new QuoteRequest.Key(" ", "A"), 95, 55))) {
            assertThrows(ConstraintViolationException.class,
                    () -> responses.evaluate(new CalculationResponse(key, invalid)));
        }
        assertThrows(ConstraintViolationException.class, () -> responses.evaluate(
                new CalculationResponse(new QuoteRequest.Key("첫 기회", null), request.calculate())));
        settings.update(new Change("A", true, 20, 55, true));
        for (var inconsistent : List.of(new Quote.Calculated(key, 95, 999), new Quote.Calculated(key, 80, 70))) {
            assertThrows(NotificationDomainException.class,
                    () -> responses.evaluate(new CalculationResponse(key, inconsistent)));
        }
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from delivery_outbox", Integer.class));
        assertEquals(new Quote.Calculated(key, 95, 55), quotes.processPending().getFirst().notification().quote());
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
        assertThrows(ConstraintViolationException.class, () -> responses.evaluate(new CalculationResponse(null, null)));
        assertThrows(ConstraintViolationException.class, () -> settings.update(new Change(" ", true, 0, 0, true)));
        assertThrows(ConstraintViolationException.class, () -> settings.update(new Change("A", true, 5, -1, true)));
        assertThrows(ConstraintViolationException.class, () -> requests.request(new MarketPrices("기회", 0, 120)));
        assertThrows(ConstraintViolationException.class, () -> requests.request(new MarketPrices("기회", 100, 0)));
        assertTrue(requests.request(new MarketPrices("역전", 100, 95)).isEmpty());
        assertEquals(0, sql.queryForObject("select count(*) from member_settings", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from opportunity", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
    }

    @Test
    void ignoresAnUnrequestedResponseEvenWhenBothMemberAndOpportunityExist() {
        settings.update(a);
        requests.request(prices);
        settings.update(b);
        var key = new QuoteRequest.Key(prices.opportunityId(), b.memberId());
        assertTrue(responses.evaluate(new CalculationResponse(key, new Quote.Calculated(key, 90, 60))).isEmpty());
        assertEquals(0, sql.queryForObject("select count(*) from notification", Integer.class));
        assertEquals(0, sql.queryForObject("select count(*) from delivery_outbox", Integer.class));
        assertEquals(List.of(new QuoteRequest(opportunity, "A", 5)),
                context.getBean(QuoteRequestOutbox.class).pending());
        verifyNoInteractions(channel);
    }

    @Test
    void bindsPricesEvenBeforeTheFirstSubscriptionAndSkipsAcceptedMembers() {
        settings.update(new Change("B", false, 0, 0, true));
        assertTrue(requests.request(prices).orElseThrow().requests().isEmpty());
        settings.update(a);
        assertThrows(NotificationDomainException.class, () ->
                requests.request(new MarketPrices("첫 기회", 90, 150)));
        assertEquals(List.of(new QuoteRequest(opportunity, "A", 5)), requests.request(prices).orElseThrow().requests());
        settings.update(new Change("A", true, 10, 60, true));
        assertTrue(requests.request(prices).orElseThrow().requests().isEmpty());
        settings.update(b);
        assertThrows(NotificationDomainException.class, () ->
                requests.request(new MarketPrices("첫 기회", 100, 180)));
        assertEquals(List.of(new QuoteRequest(opportunity, "B", 0)), requests.request(prices).orElseThrow().requests());
        var first = quotes.processPending().getFirst();
        assertEquals(5, first.request().discountWon());
        assertEquals(60, first.notification().minimumProfitWon());
        assertEquals(NotificationDecision.BELOW_MINIMUM, first.notification().decision());
    }

    @Test
    void commitsEachRequestSeparatelyAndResumesAfterAnInterruptedInsert() {
        settings.update(a);
        settings.update(b);
        sql.execute("alter table quote_request add constraint stop_b check (member_id <> 'B')");
        assertThrows(DataIntegrityViolationException.class, () -> requests.request(prices).orElseThrow().requests());
        assertEquals(List.of(new QuoteRequest(opportunity, "A", 5)),
                context.getBean(QuoteRequestOutbox.class).pending());
        sql.execute("alter table quote_request drop constraint stop_b");
        assertEquals(List.of(new QuoteRequest(opportunity, "B", 0)), requests.request(prices).orElseThrow().requests());
        assertTrue(requests.request(prices).orElseThrow().requests().isEmpty());
        assertEquals(2, quotes.processPending().size());
    }

    @Test
    void rollsBackOnlyTheMemberWhoseDeliveryCannotBeStored() {
        settings.update(a);
        settings.update(b);
        var submitted = requests.request(prices).orElseThrow().requests();
        sql.execute("alter table delivery_outbox add constraint stop_b check (member_id <> 'B')");
        assertThrows(DataIntegrityViolationException.class, quotes::processPending);
        assertEquals(List.of("A"), sql.queryForList("select member_id from notification", String.class));
        assertEquals(List.of("A"), sql.queryForList("select member_id from delivery_outbox", String.class));
        assertEquals(List.of(submitted.getLast()), context.getBean(QuoteRequestOutbox.class).pending());
        sql.execute("alter table delivery_outbox drop constraint stop_b");
        var resumed = quotes.processPending();
        assertEquals(1, resumed.size());
        assertEquals(submitted.getLast(), resumed.getFirst().request());
        assertTrue(quotes.processPending().isEmpty());
        when(channel.send(any())).thenReturn(true);
        assertEquals(submitted.stream().map(QuoteRequest::key).toList(), deliveries.deliverPending());
        assertTrue(deliveries.deliverPending().isEmpty());
        verify(channel).send((Quote.Calculated) submitted.getFirst().calculate());
        verify(channel).send((Quote.Calculated) submitted.getLast().calculate());
        verifyNoMoreInteractions(channel);
    }

    @Test
    void rollsBackEvaluationAndPendingDeliveryWhenRequestCompletionFails() {
        settings.update(a);
        var submitted = requests.request(prices).orElseThrow().requests();
        sql.execute("alter table quote_request add constraint stop_completion check (not completed)");
        assertThrows(DataIntegrityViolationException.class, quotes::processPending);
        assertEquals(submitted, context.getBean(QuoteRequestOutbox.class).pending());
        assertTrue(context.getBean(NotificationRepository.class).find(submitted.getFirst().key()).isEmpty());
        assertTrue(deliveries.deliverPending().isEmpty());
        verifyNoInteractions(channel);
    }

    @Test
    void retriesOnlyFailedDeliveryAndNeverReopensCompletedResult() {
        settings.update(a);
        settings.update(b);
        var submitted = requests.request(prices).orElseThrow().requests();
        var saved = quotes.processPending().getFirst().notification();
        var first = (Quote.Calculated) saved.quote();
        var second = (Quote.Calculated) submitted.getLast().calculate();
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(second)).thenReturn(true);
        var wrong = new CalculationResponse(second.key(), first);
        assertThrows(NotificationDomainException.class, () -> responses.evaluate(wrong));
        assertEquals(List.of(second.key()), deliveries.deliverPending());
        settings.update(new Change("A", false, 0, 70, false));
        assertEquals(saved, responses.evaluate(new CalculationResponse(first.key(), first)).orElseThrow());
        assertEquals(List.of(first.key()), deliveries.deliverPending());
        assertThrows(NotificationDomainException.class, () -> responses.evaluate(wrong));
        assertThrows(NotificationDomainException.class, () -> responses.evaluate(
                new CalculationResponse(first.key(), new Quote.Calculated(first.key(), 80, 70))));
        assertEquals(saved, responses.evaluate(new CalculationResponse(first.key(), first)).orElseThrow());
        assertTrue(deliveries.deliverPending().isEmpty());
        verify(channel, times(2)).send(first);
        verify(channel).send(second);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void retriesOnlyTheUndeliveredOpportunityForTheSameMemberAtIdenticalPrices() {
        settings.update(a);
        requests.request(prices).orElseThrow().requests();
        requests.request(new MarketPrices("다음 기회", 100, 150));
        var evaluated = quotes.processPending();
        var first = (Quote.Calculated) evaluated.getFirst().notification().quote();
        var next = (Quote.Calculated) evaluated.getLast().notification().quote();
        assertNotEquals(first.key(), next.key());
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(next)).thenReturn(true);
        assertEquals(List.of(next.key()), deliveries.deliverPending());
        responses.evaluate(new CalculationResponse(next.key(), next));
        assertEquals(List.of(first.key()), deliveries.deliverPending());
        verify(channel, times(2)).send(first);
        verify(channel).send(next);
        verifyNoMoreInteractions(channel);
    }
}
