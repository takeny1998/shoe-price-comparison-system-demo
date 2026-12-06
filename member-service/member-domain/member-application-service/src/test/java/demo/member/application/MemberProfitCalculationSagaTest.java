package demo.member.application;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertThrows;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.AfterAll;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.Validation;
import demo.common.domain.ProfitCalculationStatus;
import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.MemberCalculationOutbox;
import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberReceiptOutbox;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberRepository;
import demo.member.domain.Member;
import demo.member.domain.Notification;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.domain.NotificationSettings;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

final class MemberProfitCalculationSagaTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    @Test
    void rejectsInconsistentResultsBeforeLookingUpOrCompletingTheSaga() {
        final MemberRepository members = mock(MemberRepository.class);
        final MemberNotificationStore store = mock(MemberNotificationStore.class);
        final MemberCalculationOutbox calculations = mock(MemberCalculationOutbox.class);
        final MemberProfitCalculationSaga saga = new MemberProfitCalculationSaga(members, store, calculations,
                new NotificationDomainServiceImpl(Clock.systemUTC()), memberId -> true, VALIDATION.getValidator());
        final UUID sagaId = UUID.randomUUID();
        final UUID profit = UUID.randomUUID();
        final MemberId member = new MemberId(UUID.randomUUID());
        final Money amount = new Money(BigDecimal.TEN);
        for (final ProfitCalculationResponse invalid : List.of(
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.COMPLETED, null, List.of()),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.COMPLETED, amount, List.of("실패")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, null, List.of()),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, null, List.of(" ")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, null, List.of("정상 사유", " ")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, amount, List.of("실패")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.PENDING, null, List.of()))) {
            assertThrows(ConstraintViolationException.class, () -> saga.complete(invalid));
        }
        verifyNoInteractions(members, store, calculations);
    }

    @Test
    void separatesMemberRequestsAndCompletesEachCorrelatedResponseOnce() {
        final MemberRepository members = mock(MemberRepository.class);
        final MemberNotificationStore store = mock(MemberNotificationStore.class);
        final MemberCalculationOutbox calculations = mock(MemberCalculationOutbox.class);
        final NotificationMessageListenerImpl listener = new NotificationMessageListenerImpl(new NotificationProfitCalculationRequestHelper(members, calculations, mock(MemberReceiptOutbox.class)),
                new MemberProfitCalculationSaga(members, store, calculations, new NotificationDomainServiceImpl(Clock.systemUTC()),
                        memberId -> true, VALIDATION.getValidator()));
        final MemberId a = new MemberId(UUID.randomUUID());
        final MemberId b = new MemberId(UUID.randomUUID());
        final UUID profit = UUID.randomUUID();
        final UUID flow = UUID.randomUUID();
        final NotificationSettings settings = new NotificationSettings(true, MembershipGrade.LEVEL_1, new Money(new BigDecimal("5000")));
        when(members.findById(a)).thenReturn(Optional.of(new Member(a, settings)));
        when(members.findById(b)).thenReturn(Optional.of(new Member(b, settings)));

        final NotificationCreationRequest first = candidate(a, profit, flow);
        when(calculations.hasStarted(first)).thenReturn(false, true);
        listener.createNotification(first);
        listener.createNotification(first);
        listener.createNotification(candidate(b, profit, flow));
        final ArgumentCaptor<CalculationRequest> requests = ArgumentCaptor.forClass(CalculationRequest.class);
        verify(calculations, times(2)).start(requests.capture());
        final CalculationRequest aRequest = requests.getAllValues().getFirst();
        final CalculationRequest bRequest = requests.getAllValues().getLast();
        assertNotEquals(aRequest.sagaId(), bRequest.sagaId());
        assertEquals(a, aRequest.candidate().memberId());
        assertEquals(b, bRequest.candidate().memberId());
        when(calculations.findStarted(aRequest.sagaId())).thenReturn(Optional.of(aRequest));
        when(calculations.findStarted(bRequest.sagaId())).thenReturn(Optional.of(bRequest), Optional.empty());

        listener.onProfitCalculationFailed(new ProfitCalculationResponse(aRequest.sagaId(), profit, a, ProfitCalculationStatus.FAILED, null, List.of("모의 견적 실패")));
        final ProfitCalculationResponse success = new ProfitCalculationResponse(bRequest.sagaId(), profit, b, ProfitCalculationStatus.COMPLETED, settings.minimumProfit(), List.of());
        listener.onProfitCalculationCompleted(success);
        listener.onProfitCalculationCompleted(success);

        verify(store).complete(eq(aRequest), argThat(n -> n.status() == Notification.Status.FAILED && n.failures().equals(List.of("모의 견적 실패"))),
                argThat(r -> r.memberId().equals(a) && r.flowId().equals(flow)), eq(Optional.empty()));
        verify(store).complete(eq(bRequest), argThat(n -> n.status() == Notification.Status.SATISFIED),
                argThat(r -> r.memberId().equals(b) && r.sagaId().equals(bRequest.sagaId())),
                argThat(d -> d.isPresent() && d.get().memberId().equals(b)));
    }

    private NotificationCreationRequest candidate(final MemberId member, final UUID profit, final UUID flow) {
        return new NotificationCreationRequest(flow, profit, member, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(20)));
    }
}
