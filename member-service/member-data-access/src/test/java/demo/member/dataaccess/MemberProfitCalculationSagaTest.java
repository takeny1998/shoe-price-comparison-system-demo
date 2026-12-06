package demo.member.dataaccess;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.member.application.MemberProfitCalculationSaga;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.MemberNotificationStore.CalculationRequest;
import demo.member.domain.Member;
import demo.member.domain.Notification;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.domain.NotificationSettings;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MemberProfitCalculationSagaTest {
    @Test
    void separateSagaIdsIsolateFailedAndQualifiedMembersAndIgnoreDuplicateResponses() {
        final var members = new MemoryMemberRepository();
        final var store = new MemoryNotificationRepository();
        final var listener = new NotificationMessageListenerImpl(new NotificationProfitCalculationRequestHelper(members, store),
                new MemberProfitCalculationSaga(members, store, new NotificationDomainServiceImpl(Clock.systemUTC()),
                        memberId -> true));
        final MemberId a = new MemberId(UUID.randomUUID());
        final MemberId b = new MemberId(UUID.randomUUID());
        final UUID profit = UUID.randomUUID();
        final UUID flow = UUID.randomUUID();
        final var settings = new NotificationSettings(true, MembershipGrade.LEVEL_1, new Money(new BigDecimal("5000")));
        members.save(new Member(a, settings));
        members.save(new Member(b, settings));

        final NotificationCreationRequest first = candidate(a, profit, flow);
        listener.createNotification(first);
        listener.createNotification(first);
        listener.createNotification(candidate(b, profit, flow));
        assertEquals(2, store.pendingCalculations().size());
        final CalculationRequest aRequest = store.pendingCalculations().getFirst();
        final CalculationRequest bRequest = store.pendingCalculations().getLast();
        final var failure = new ProfitCalculationResponse(aRequest.sagaId(), profit, a, null, List.of("모의 견적 실패"));
        final var success = new ProfitCalculationResponse(bRequest.sagaId(), profit, b, settings.minimumProfit(), List.of());

        listener.onProfitCalculationFailed(failure);
        listener.onProfitCalculationCompleted(success);
        final UUID deliveredId = store.pendingDeliveries().getFirst().messageId();
        listener.onProfitCalculationCompleted(success);

        assertEquals(Notification.Status.FAILED, store.findNotification(a, profit).orElseThrow().status());
        assertEquals(Notification.Status.SATISFIED, store.findNotification(b, profit).orElseThrow().status());
        assertEquals(2, store.pendingReceipts().size());
        assertEquals(1, store.pendingDeliveries().size());
        assertEquals(deliveredId, store.pendingDeliveries().getFirst().messageId());
        store.markDeliveryCompleted(deliveredId);
        store.markDeliveryCompleted(deliveredId);
        assertTrue(store.pendingDeliveries().isEmpty());
    }

    private NotificationCreationRequest candidate(final MemberId member, final UUID profit, final UUID flow) {
        return new NotificationCreationRequest(flow, profit, member, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(20)));
    }
}
