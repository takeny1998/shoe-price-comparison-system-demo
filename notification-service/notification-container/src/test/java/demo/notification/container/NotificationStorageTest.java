package demo.notification.container;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

class NotificationStorageTest {
    private final AnnotationConfigApplicationContext context =
            new AnnotationConfigApplicationContext();
    private MemberRepository members;
    private OpportunityRepository opportunities;
    private QuoteRequestOutboxRepository requests;
    private NotificationRepository notifications;
    private DeliveryOutboxRepository deliveries;

    @BeforeEach
    void start() {
        context.registerBean(DeliveryMessagePublisher.class, () -> mock(DeliveryMessagePublisher.class));
        context.registerBean(Clock.class, () -> Clock.systemUTC());
        context.registerBean(MessageBus.class, () -> new MemoryMessageBus());
        context.register(NotificationConfiguration.class);
        context.refresh();
        members = context.getBean(MemberRepository.class);
        opportunities = context.getBean(OpportunityRepository.class);
        requests = context.getBean(QuoteRequestOutboxRepository.class);
        notifications = context.getBean(NotificationRepository.class);
        deliveries = context.getBean(DeliveryOutboxRepository.class);
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void restoresRejectionAndOriginalDiscountAfterSettingsChange() {
        Opportunity opportunity =
                Opportunity.builder().id("기회").buyingWon(111).sellingWon(177).build();
        opportunities.save(opportunity);
        members.save(
                Member.builder()
                        .id("A")
                        .subscribed(true)
                        .discountWon(112)
                        .minimumProfitWon(87)
                        .deliveryAvailable(true)
                        .build());
        QuoteRequest request =
                QuoteRequest.builder()
                        .opportunity(opportunity)
                        .memberId("A")
                        .discountWon(112)
                        .build();
        requests.enqueue(request);
        members.save(
                Member.builder()
                        .id("A")
                        .subscribed(false)
                        .discountWon(1)
                        .minimumProfitWon(39)
                        .deliveryAvailable(false)
                        .build());
        assertEquals(List.of(request), requests.pending());
        assertTrue(members.findUnrequestedSubscribers("다음").isEmpty());
        Notification notification =
                Notification.builder()
                        .quote(Quote.Rejected.builder().key(request.key()).reason("계산 거절").build())
                        .minimumProfitWon(39)
                        .decision(NotificationDecision.QUOTE_REJECTED)
                        .build();
        notifications.save(
                NotificationEvaluatedEvent.builder()
                        .notification(notification)
                        .occurredAt(Instant.EPOCH)
                        .build());
        assertEquals(notification, notifications.find(request.key()).orElseThrow());
        requests.complete(request.key());
        assertTrue(requests.pending().isEmpty());
        assertThrows(DataIntegrityViolationException.class, () -> requests.enqueue(request));
    }

    @Test
    void completesOnlyTheSelectedMemberAndOpportunityAndKeepsRequestOrder() {
        Opportunity first = Opportunity.builder().id("첫째").buyingWon(111).sellingWon(177).build();
        Opportunity next = Opportunity.builder().id("다음").buyingWon(131).sellingWon(198).build();
        opportunities.save(first);
        opportunities.save(next);
        members.save(
                Member.builder()
                        .id("B")
                        .subscribed(true)
                        .discountWon(7)
                        .minimumProfitWon(30)
                        .deliveryAvailable(true)
                        .build());
        members.save(
                Member.builder()
                        .id("A")
                        .subscribed(true)
                        .discountWon(3)
                        .minimumProfitWon(30)
                        .deliveryAvailable(true)
                        .build());
        QuoteRequest b =
                QuoteRequest.builder().opportunity(first).memberId("B").discountWon(7).build();
        QuoteRequest a =
                QuoteRequest.builder().opportunity(first).memberId("A").discountWon(3).build();
        QuoteRequest later =
                QuoteRequest.builder().opportunity(next).memberId("A").discountWon(3).build();
        for (QuoteRequest request : List.of(b, a, later)) {
            requests.enqueue(request);
            Notification result =
                    Notification.builder()
                            .quote(request.calculate())
                            .minimumProfitWon(30)
                            .decision(NotificationDecision.ELIGIBLE)
                            .build();
            notifications.save(
                    NotificationEvaluatedEvent.builder()
                            .notification(result)
                            .occurredAt(Instant.EPOCH)
                            .build());
        }
        requests.complete(a.key());
        assertEquals(List.of(b, later), requests.pending());
        assertTrue(members.findForPendingQuote(a.key()).isEmpty());
        assertTrue(members.findUnrequestedSubscribers("첫째").isEmpty());

        deliveries.enqueue(later.key());
        deliveries.enqueue(a.key());
        deliveries.enqueue(b.key());
        deliveries.complete(a.key());

        assertEquals(List.of(Quote.Calculated.builder().key(later.key()).netCostWon(128).profitWon(70).build(),
                Quote.Calculated.builder().key(b.key()).netCostWon(104).profitWon(73).build()), deliveries.pending());
    }

    @Test
    void INV_10_재구독하면_새_기회에만_바뀐_할인을_사용한다() {
        Opportunity first = Opportunity.builder().id("첫째").buyingWon(100).sellingWon(150).build();
        opportunities.save(first);
        members.save(Member.builder().id("A").subscribed(true).discountWon(5)
                .minimumProfitWon(50).deliveryAvailable(true).build());
        QuoteRequest original = QuoteRequest.builder().opportunity(first).memberId("A").discountWon(5).build();
        requests.enqueue(original);
        members.save(Member.builder().id("A").subscribed(false).discountWon(10)
                .minimumProfitWon(50).deliveryAvailable(true).build());
        assertTrue(members.findUnrequestedSubscribers("둘째").isEmpty());

        members.save(Member.builder().id("A").subscribed(true).discountWon(20)
                .minimumProfitWon(50).deliveryAvailable(true).build());
        assertTrue(members.findUnrequestedSubscribers("첫째").isEmpty());
        assertEquals(20, members.findUnrequestedSubscribers("둘째").getFirst().discountWon());
        assertEquals(List.of(original), requests.pending());
    }

    @Test
    void INV_12_같은_요청이나_판단을_다시_저장하면_덮어쓰지_않고_실패한다() {
        Opportunity opportunity = Opportunity.builder().id("기회").buyingWon(100).sellingWon(150).build();
        opportunities.save(opportunity);
        members.save(Member.builder().id("A").subscribed(true).discountWon(5)
                .minimumProfitWon(50).deliveryAvailable(true).build());
        QuoteRequest request = QuoteRequest.builder().opportunity(opportunity).memberId("A").discountWon(5).build();
        requests.enqueue(request);
        Notification original = Notification.builder().quote(request.calculate())
                .minimumProfitWon(50).decision(NotificationDecision.ELIGIBLE).build();
        notifications.save(evaluated(original));
        deliveries.enqueue(request.key());
        deliveries.complete(request.key());

        assertThrows(DataIntegrityViolationException.class, () -> opportunities.save(
                Opportunity.builder().id("기회").buyingWon(90).sellingWon(150).build()));
        assertThrows(DataIntegrityViolationException.class, () -> requests.enqueue(
                QuoteRequest.builder().opportunity(opportunity).memberId("A").discountWon(20).build()));
        assertThrows(DataIntegrityViolationException.class, () -> notifications.save(evaluated(
                Notification.builder().quote(request.calculate())
                        .minimumProfitWon(60).decision(NotificationDecision.BELOW_MINIMUM).build())));
        assertThrows(DataIntegrityViolationException.class, () -> deliveries.enqueue(request.key()));

        assertEquals(opportunity, opportunities.find("기회").orElseThrow());
        assertEquals(List.of(request), requests.pending());
        assertEquals(original, notifications.find(request.key()).orElseThrow());
        assertTrue(deliveries.pending().isEmpty());
    }

    @Test
    void refusesResultsWithoutAnAcceptedRequest() {
        QuoteRequest request = QuoteRequest.builder()
                .opportunity(Opportunity.builder().id("없음").buyingWon(100).sellingWon(150).build())
                .memberId("A").discountWon(0).build();
        assertThrows(DataIntegrityViolationException.class, () -> requests.enqueue(request));
        assertThrows(DataIntegrityViolationException.class, () -> notifications.save(evaluated(
                Notification.builder().quote(request.calculate())
                        .minimumProfitWon(0).decision(NotificationDecision.ELIGIBLE).build())));
        assertThrows(DataIntegrityViolationException.class, () -> deliveries.enqueue(request.key()));
    }

    private static NotificationEvaluatedEvent evaluated(Notification notification) {
        return NotificationEvaluatedEvent.builder().notification(notification).occurredAt(Instant.EPOCH).build();
    }
}
