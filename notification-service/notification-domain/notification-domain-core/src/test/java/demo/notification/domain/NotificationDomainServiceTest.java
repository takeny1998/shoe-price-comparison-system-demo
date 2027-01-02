package demo.notification.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;
import demo.notification.domain.valueobject.Quote.Rejected;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

class NotificationDomainServiceTest {
    private final NotificationDomainService service =
            new NotificationDomainServiceImpl(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Nested
    class Evaluate {
        @Test
        void INV_11_요청_당시_할인으로_원가와_수익을_대조한다() {
            QuoteRequest request =
                    QuoteRequest.builder()
                            .opportunity(
                                    Opportunity.builder()
                                            .id("기회")
                                            .buyingWon(100)
                                            .sellingWon(150)
                                            .build())
                            .memberId("A")
                            .discountWon(5)
                            .build();
            Member current =
                    Member.builder()
                            .id("A")
                            .subscribed(true)
                            .discountWon(20)
                            .minimumProfitWon(55)
                            .deliveryAvailable(true)
                            .build();
            Key key = request.key();
            NotificationEvaluatedEvent event =
                    service.evaluate(
                            request,
                            Quote.Calculated.builder()
                                    .key(key)
                                    .netCostWon(95)
                                    .profitWon(55)
                                    .build(),
                            current);
            assertEquals(NotificationDecision.ELIGIBLE, event.notification().decision());
            assertThrows(
                    NotificationDomainException.class,
                    () ->
                            service.evaluate(
                                    request,
                                    Quote.Calculated.builder()
                                            .key(key)
                                            .netCostWon(80)
                                            .profitWon(70)
                                            .build(),
                                    current));
            assertThrows(
                    NotificationDomainException.class,
                    () ->
                            service.evaluate(
                                    request,
                                    Quote.Calculated.builder()
                                            .key(key)
                                            .netCostWon(95)
                                            .profitWon(56)
                                            .build(),
                                    current));
        }

        @Test
        void INV_12_평가_기준과_최초_거절_사유를_유지한다() {
            QuoteRequest request =
                    QuoteRequest.builder()
                            .opportunity(
                                    Opportunity.builder()
                                            .id("기회")
                                            .buyingWon(100)
                                            .sellingWon(150)
                                            .build())
                            .memberId("A")
                            .discountWon(101)
                            .build();
            Key key = request.key();
            Rejected quote = Quote.Rejected.builder().key(key).reason("할인액 초과").build();
            NotificationEvaluatedEvent event =
                    service.evaluate(
                            request,
                            quote,
                            Member.builder()
                                    .id("A")
                                    .subscribed(true)
                                    .discountWon(0)
                                    .minimumProfitWon(70)
                                    .deliveryAvailable(true)
                                    .build());
            assertEquals(Instant.EPOCH, event.occurredAt());
            assertEquals(
                    Notification.builder()
                            .quote(quote)
                            .minimumProfitWon(70)
                            .decision(NotificationDecision.QUOTE_REJECTED)
                            .build(),
                    event.notification());
            assertThrows(
                    NotificationDomainException.class,
                    () ->
                            event.notification()
                                    .requireSameResponse(
                                            Quote.Calculated.builder()
                                                    .key(key)
                                                    .netCostWon(10)
                                                    .profitWon(90)
                                                    .build()));
        }

        @Test
        void INV_11_금액이_맞아도_다른_요청의_응답을_거절한다() {
            QuoteRequest request =
                    QuoteRequest.builder()
                            .opportunity(
                                    Opportunity.builder()
                                            .id("원본")
                                            .buyingWon(100)
                                            .sellingWon(150)
                                            .build())
                            .memberId("A")
                            .discountWon(5)
                            .build();
            Member current =
                    Member.builder()
                            .id("A")
                            .subscribed(true)
                            .discountWon(5)
                            .minimumProfitWon(50)
                            .deliveryAvailable(true)
                            .build();
            for (QuoteRequest.Key foreign :
                    java.util.List.of(
                            new QuoteRequest.Key("다른 기회", "A"), new QuoteRequest.Key("원본", "B"))) {
                assertThrows(
                        NotificationDomainException.class,
                        () ->
                                service.evaluate(
                                        request,
                                        Quote.Calculated.builder()
                                                .key(foreign)
                                                .netCostWon(95)
                                                .profitWon(55)
                                                .build(),
                                        current));
                assertThrows(
                        NotificationDomainException.class,
                        () ->
                                service.evaluate(
                                        request,
                                        Quote.Rejected.builder().key(foreign).reason("거절").build(),
                                        current));
            }
        }

        @Test
        void INV_10_응답_순서와_무관하게_최초_할인과_현재_설정을_사용한다() {
            Opportunity opportunity =
                    Opportunity.builder().id("기회").buyingWon(100).sellingWon(150).build();
            List<QuoteRequest> requests = new ArrayList<>();
            for (int discount = 0; discount < 10; discount++) {
                requests.add(
                        QuoteRequest.builder()
                                .opportunity(opportunity)
                                .memberId("회원" + discount)
                                .discountWon(discount)
                                .build());
            }

            Random random = new Random(35);
            for (int round = 0; round < 100; round++) {
                Collections.shuffle(requests, random);
                for (QuoteRequest request : requests) {
                    long profit = 50 + request.discountWon();
                    long threshold = 50 + random.nextInt(10);
                    boolean subscribed = random.nextBoolean();
                    boolean reachable = random.nextBoolean();
                    Member current =
                            Member.builder()
                                    .id(request.memberId())
                                    .subscribed(subscribed)
                                    .discountWon(30)
                                    .minimumProfitWon(threshold)
                                    .deliveryAvailable(reachable)
                                    .build();
                    NotificationEvaluatedEvent event =
                            service.evaluate(request, request.calculate(), current);
                    Notification result = event.notification();

                    assertEquals(Instant.EPOCH, event.occurredAt());
                    assertEquals(request.key(), result.quote().key());
                    assertEquals(threshold, result.minimumProfitWon());
                    assertEquals(
                            profit,
                            assertInstanceOf(Quote.Calculated.class, result.quote()).profitWon());
                    if (!subscribed) {
                        assertEquals(NotificationDecision.UNSUBSCRIBED, result.decision());
                    } else if (profit < threshold) {
                        assertEquals(NotificationDecision.BELOW_MINIMUM, result.decision());
                    } else {
                        assertEquals(
                                reachable
                                        ? NotificationDecision.ELIGIBLE
                                        : NotificationDecision.NO_DESTINATION,
                                result.decision());
                    }
                }
            }
        }
    }
}
