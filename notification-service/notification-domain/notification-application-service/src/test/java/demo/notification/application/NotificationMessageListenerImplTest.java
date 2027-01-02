package demo.notification.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.notification.application.mapper.NotificationDataMapper;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener.MarketPrices;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.Subscriber;
import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.exception.NotificationDomainException;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

class NotificationMessageListenerImplTest {
    private final MemberRepository members = mock(MemberRepository.class);
    private final OpportunityRepository opportunities = mock(OpportunityRepository.class);
    private final QuoteRequestOutboxRepository outbox = mock(QuoteRequestOutboxRepository.class);
    private final NotificationMessageListenerImpl service =
            new NotificationMessageListenerImpl(members, opportunities, outbox, new NotificationDataMapper());
    private final Opportunity input =
            Opportunity.builder().id("기회").buyingWon(100).sellingWon(150).build();
    private final MarketPrices prices =
            MarketPrices.builder().opportunityId("기회").buyingWon(100).sellingWon(150).build();
    private final Subscriber a = Subscriber.builder().memberId("A").discountWon(5).build();

    @Test
    void submitsOnlySubscribedMembersOncePerOpportunity() {
        when(opportunities.find("기회")).thenReturn(Optional.of(input));
        when(members.findUnrequestedSubscribers("기회"))
                .thenReturn(List.of(Subscriber.builder().memberId("C").discountWon(0).build()));
        QuoteRequest next =
                QuoteRequest.builder().opportunity(input).memberId("C").discountWon(0).build();
        assertEquals(List.of(next), service.request(prices).orElseThrow().requests());
        verify(outbox).enqueue(next);
        verify(outbox, never())
                .enqueue(
                        QuoteRequest.builder()
                                .opportunity(input)
                                .memberId("A")
                                .discountWon(5)
                                .build());
    }

    @Test
    void refusesChangedPricesBeforeReadingAnyNewSubscribers() {
        when(opportunities.find("기회")).thenReturn(Optional.of(input));
        assertThrows(
                NotificationDomainException.class,
                () ->
                        service.request(
                                MarketPrices.builder()
                                        .opportunityId("기회")
                                        .buyingWon(90)
                                        .sellingWon(150)
                                        .build()));
        assertThrows(
                NotificationDomainException.class,
                () ->
                        service.request(
                                MarketPrices.builder()
                                        .opportunityId("기회")
                                        .buyingWon(100)
                                        .sellingWon(180)
                                        .build()));
        verifyNoInteractions(members, outbox);
    }

    @Test
    void skipsNonProfitablePricesBeforeReadingMembers() {
        assertTrue(
                service.request(
                                MarketPrices.builder()
                                        .opportunityId("동일")
                                        .buyingWon(100)
                                        .sellingWon(100)
                                        .build())
                        .isEmpty());
        assertTrue(
                service.request(
                                MarketPrices.builder()
                                        .opportunityId("하락")
                                        .buyingWon(100)
                                        .sellingWon(99)
                                        .build())
                        .isEmpty());
        verify(opportunities, never()).save(any());
        verifyNoInteractions(members, outbox);
    }

    @Test
    void retriesAnInterruptedSubmissionWithoutRepeatingAcceptedQuotes() {
        Subscriber b = Subscriber.builder().memberId("B").discountWon(10).build();
        Subscriber c = Subscriber.builder().memberId("C").discountWon(15).build();
        when(members.findUnrequestedSubscribers("기회"))
                .thenReturn(List.of(a, b, c))
                .thenReturn(List.of(b, c));
        QuoteRequest first =
                QuoteRequest.builder().opportunity(input).memberId("A").discountWon(5).build();
        QuoteRequest interrupted =
                QuoteRequest.builder().opportunity(input).memberId("B").discountWon(10).build();
        QuoteRequest last =
                QuoteRequest.builder().opportunity(input).memberId("C").discountWon(15).build();
        IllegalStateException failure = new IllegalStateException("접수 중단");
        doThrow(failure).doNothing().when(outbox).enqueue(interrupted);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.request(prices)));
        verify(outbox, never()).enqueue(last);
        assertEquals(List.of(interrupted, last), service.request(prices).orElseThrow().requests());
        verify(outbox).enqueue(first);
        verify(outbox, times(2)).enqueue(interrupted);
        verify(outbox).enqueue(last);
    }

    @Test
    void submitsAnotherOpportunityForTheSameMemberEvenAtTheSamePrices() {
        when(members.findUnrequestedSubscribers(anyString())).thenReturn(List.of(a));
        Opportunity next = Opportunity.builder().id("다음").buyingWon(100).sellingWon(150).build();
        service.request(prices);
        service.request(
                MarketPrices.builder().opportunityId("다음").buyingWon(100).sellingWon(150).build());
        verify(outbox)
                .enqueue(
                        QuoteRequest.builder()
                                .opportunity(input)
                                .memberId("A")
                                .discountWon(5)
                                .build());
        verify(outbox)
                .enqueue(
                        QuoteRequest.builder()
                                .opportunity(next)
                                .memberId("A")
                                .discountWon(5)
                                .build());
    }
}
