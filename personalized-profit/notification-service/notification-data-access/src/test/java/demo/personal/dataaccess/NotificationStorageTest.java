package demo.personal.dataaccess;

import demo.personal.domain.Member;
import demo.personal.domain.Notification;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.NotificationEvaluatedEvent;
import demo.personal.domain.Opportunity;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import static org.junit.jupiter.api.Assertions.*;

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
        var opportunity = new Opportunity("기회", 111, 177);
        var members = new JdbcMemberRepository(sql);
        var requests = new JdbcQuoteRequestOutbox(sql);
        var notifications = new JdbcNotificationRepository(sql);
        new JdbcOpportunityRepository(sql).save(opportunity);
        members.save(new Member("A", true, 112, 87, true));
        var request = new QuoteRequest(opportunity, "A", 112);
        requests.enqueue(request);
        members.save(new Member("A", false, 1, 39, false));
        assertEquals(List.of(request), requests.pending());
        assertTrue(members.findUnrequestedSubscribers("다음").isEmpty());
        var notification = new Notification(new Quote.Rejected(request.key(), "계산 거절"), 39,
                NotificationDecision.QUOTE_REJECTED);
        notifications.save(new NotificationEvaluatedEvent(notification, Instant.EPOCH));
        assertEquals(notification, notifications.find(request.key()).orElseThrow());
        requests.complete(request.key());
        assertTrue(requests.pending().isEmpty());
        assertThrows(DuplicateKeyException.class, () -> requests.enqueue(request));
    }
}
