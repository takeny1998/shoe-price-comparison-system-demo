package demo.member.application;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.MemberRepository;
import demo.member.application.ports.output.repository.NotificationRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.application.saga.MemberProfitCalculationSaga;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.domain.entity.Member;
import demo.member.domain.valueobject.NotificationSettings;
import demo.member.domain.valueobject.NotificationStatus;
import demo.saga.SagaStatus;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
        final NotificationRepository notifications = mock(NotificationRepository.class);
        final OpportunityOutboxRepository receipts = mock(OpportunityOutboxRepository.class);
        final DeliveryOutboxRepository deliveries = mock(DeliveryOutboxRepository.class);
        final ProductOutboxRepository calculations = mock(ProductOutboxRepository.class);
        final MemberProfitCalculationSaga saga = new MemberProfitCalculationSaga(members, notifications, new ProductOutboxHelper(calculations), new OpportunityOutboxHelper(receipts), new DeliveryOutboxHelper(deliveries),
                new NotificationDomainServiceImpl(Clock.systemUTC()), memberId -> true, VALIDATION.getValidator(), new NotificationDataMapper());
        final UUID sagaId = UUID.randomUUID();
        final UUID profit = UUID.randomUUID();
        final MemberId member = new MemberId(UUID.randomUUID());
        final Money amount = new Money(BigDecimal.TEN);
        for (final ProfitCalculationResponse invalid : List.of(
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.COMPLETED, null, List.of()),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.COMPLETED, amount, List.of("실패")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, null, List.of()),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, null, List.of("정상 사유", " ")),
                new ProfitCalculationResponse(sagaId, profit, member, ProfitCalculationStatus.FAILED, amount, List.of("실패")))) {
            assertThrows(ConstraintViolationException.class, () -> saga.process(invalid));
        }
        final ProfitCalculationResponse missingStatus =
                new ProfitCalculationResponse(sagaId, profit, member, null, null, List.of());
        final ConstraintViolationException rejection =
                assertThrows(ConstraintViolationException.class, () -> saga.process(missingStatus));
        assertEquals(List.of("status"), rejection.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList());
        verifyNoInteractions(members, notifications, calculations, receipts, deliveries);
    }

    @Test
    void separatesMemberRequestsAndCompletesEachCorrelatedResponseOnce() {
        final MemberRepository members = mock(MemberRepository.class);
        final NotificationRepository notifications = mock(NotificationRepository.class);
        final OpportunityOutboxRepository receipts = mock(OpportunityOutboxRepository.class);
        final DeliveryOutboxRepository deliveries = mock(DeliveryOutboxRepository.class);
        final ProductOutboxRepository calculations = mock(ProductOutboxRepository.class);
        final NotificationMessageListenerImpl listener = new NotificationMessageListenerImpl(new NotificationProfitCalculationRequestHelper(members, new ProductOutboxHelper(calculations), new OpportunityOutboxHelper(receipts), new NotificationDataMapper()),
                new MemberProfitCalculationSaga(members, notifications, new ProductOutboxHelper(calculations), new OpportunityOutboxHelper(receipts), new DeliveryOutboxHelper(deliveries), new NotificationDomainServiceImpl(Clock.systemUTC()),
                        memberId -> true, VALIDATION.getValidator(), new NotificationDataMapper()));
        final MemberId a = new MemberId(UUID.randomUUID());
        final MemberId b = new MemberId(UUID.randomUUID());
        final UUID profit = UUID.randomUUID();
        final UUID flow = UUID.randomUUID();
        final NotificationSettings settings = new NotificationSettings(true, MembershipGrade.LEVEL_1, new Money(new BigDecimal("5000")));
        when(members.findById(a)).thenReturn(Optional.of(new Member(a, settings)));
        when(members.findById(b)).thenReturn(Optional.of(new Member(b, settings)));

        final CreationRequest first = candidate(a, profit, flow);
        when(calculations.hasStarted(first)).thenReturn(false, true);
        listener.createNotification(first);
        listener.createNotification(first);
        listener.createNotification(candidate(b, profit, flow));
        final ArgumentCaptor<ProductOutboxMessage> requests = ArgumentCaptor.forClass(ProductOutboxMessage.class);
        verify(calculations, times(2)).start(requests.capture());
        final ProductOutboxMessage aRequest = requests.getAllValues().getFirst();
        final ProductOutboxMessage bRequest = requests.getAllValues().getLast();
        assertNotEquals(aRequest.sagaId(), bRequest.sagaId());
        assertEquals(a, aRequest.payload().memberId());
        assertEquals(b, bRequest.payload().memberId());
        when(calculations.findBySagaIdAndSagaStatus(aRequest.sagaId(), SagaStatus.STARTED)).thenReturn(Optional.of(aRequest));
        when(calculations.findBySagaIdAndSagaStatus(bRequest.sagaId(), SagaStatus.STARTED)).thenReturn(Optional.of(bRequest), Optional.empty());

        listener.onProfitCalculationFailed(new ProfitCalculationResponse(aRequest.sagaId(), profit, a, ProfitCalculationStatus.FAILED, null, List.of("모의 견적 실패")));
        final ProfitCalculationResponse success = new ProfitCalculationResponse(bRequest.sagaId(), profit, b, ProfitCalculationStatus.COMPLETED, settings.minimumProfit(), List.of());
        listener.onProfitCalculationCompleted(success);
        listener.onProfitCalculationCompleted(success);

        verify(notifications).save(argThat(n -> n.memberId().equals(a)
                && n.status() == NotificationStatus.FAILED && n.failures().equals(List.of("모의 견적 실패"))));
        final ArgumentCaptor<OpportunityOutboxMessage> completedReceipts = ArgumentCaptor.forClass(OpportunityOutboxMessage.class);
        verify(receipts, times(2)).saveReceipt(completedReceipts.capture());
        final OpportunityOutboxMessage receipt = completedReceipts.getAllValues().stream()
                .filter(result -> result.payload().memberId().equals(a)).findFirst().orElseThrow();
        assertEquals(flow, receipt.flowId());
        assertEquals(aRequest.sagaId(), receipt.sagaId());
        when(receipts.findReceipt(first)).thenReturn(Optional.of(receipt));
        listener.createNotification(first);
        verify(receipts).queueReceipt(receipt);
        verify(calculations, times(2)).start(org.mockito.ArgumentMatchers.any());
        verify(calculations).saveSaga(new ProductOutboxMessage(aRequest.messageId(), aRequest.sagaId(), aRequest.payload(), SagaStatus.FAILED));
        verify(notifications).save(argThat(n -> n.memberId().equals(b) && n.status() == NotificationStatus.SATISFIED));
        verify(deliveries).saveDelivery(argThat(d -> d.payload().memberId().equals(b)));
        assertEquals(bRequest.sagaId(), completedReceipts.getAllValues().stream()
                .filter(result -> result.payload().memberId().equals(b)).findFirst().orElseThrow().sagaId());
        verify(calculations).saveSaga(new ProductOutboxMessage(bRequest.messageId(), bRequest.sagaId(), bRequest.payload(), SagaStatus.SUCCEEDED));
        verify(deliveries, times(1)).saveDelivery(org.mockito.ArgumentMatchers.any());
    }

    private CreationRequest candidate(final MemberId member, final UUID profit, final UUID flow) {
        return new CreationRequest(flow, profit, member, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(20)));
    }
}
