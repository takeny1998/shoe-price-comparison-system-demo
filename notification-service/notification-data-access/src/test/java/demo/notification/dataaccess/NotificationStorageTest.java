package demo.notification.dataaccess;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.dataaccess.adapter.JdbcDeliveryOutbox;
import demo.notification.dataaccess.adapter.JdbcMemberRepository;
import demo.notification.dataaccess.adapter.JdbcNotificationRepository;
import demo.notification.dataaccess.adapter.JdbcOpportunityRepository;
import demo.notification.dataaccess.adapter.JdbcQuoteRequestOutbox;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.time.Instant;
import java.util.List;

class NotificationStorageTest {
    private final EmbeddedDatabase database =
            new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2)
                    .addScript("classpath:notification.sql").build();
    private final JdbcTemplate sql = new JdbcTemplate(database);

    @AfterEach
    void close() {
        database.shutdown();
    }

    @Test
    void restoresRejectionAndOriginalDiscountAfterSettingsChange() {
        Opportunity opportunity =
                Opportunity.builder().id("기회").buyingWon(111).sellingWon(177).build();
        JdbcMemberRepository members = new JdbcMemberRepository(sql);
        JdbcQuoteRequestOutbox requests = new JdbcQuoteRequestOutbox(sql);
        JdbcNotificationRepository notifications = new JdbcNotificationRepository(sql);
        new JdbcOpportunityRepository(sql).save(opportunity);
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
        assertThrows(DuplicateKeyException.class, () -> requests.enqueue(request));
    }

    @Test
    void completesOnlyTheSelectedMemberAndOpportunityAndKeepsRequestOrder() {
        JdbcOpportunityRepository opportunities = new JdbcOpportunityRepository(sql);
        JdbcMemberRepository members = new JdbcMemberRepository(sql);
        JdbcQuoteRequestOutbox requests = new JdbcQuoteRequestOutbox(sql);
        JdbcNotificationRepository notifications = new JdbcNotificationRepository(sql);
        JdbcDeliveryOutbox deliveries = new JdbcDeliveryOutbox(sql);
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
        JdbcMemberRepository members = new JdbcMemberRepository(sql);
        JdbcQuoteRequestOutbox requests = new JdbcQuoteRequestOutbox(sql);
        Opportunity first = Opportunity.builder().id("첫째").buyingWon(100).sellingWon(150).build();
        new JdbcOpportunityRepository(sql).save(first);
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
}
