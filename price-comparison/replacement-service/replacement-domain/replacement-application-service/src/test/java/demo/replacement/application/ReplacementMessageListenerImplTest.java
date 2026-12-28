package demo.replacement.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReplacementMessageListenerImplTest {
    private final ReplacementUpdateSaga update = mock(ReplacementUpdateSaga.class);
    private final ReplacementApprovalSaga approval = mock(ReplacementApprovalSaga.class);
    private final ReplacementId id = new ReplacementId(UUID.randomUUID());
    private final UUID sagaId = UUID.randomUUID();

    private ReplacementMessageListener listener(ValidatorFactory factory) {
        var target = new ReplacementMessageListenerImpl(mock(ReplacementRepository.class),
                new ReplacementDomainServiceImpl(Clock.systemUTC()), new ReplacementDataMapper(),
                mock(MarketOutboxHelper.class), update, approval);
        var proxy = new ProxyFactory(target);
        proxy.addAdvice(new MethodValidationInterceptor(factory.getValidator()));
        return (ReplacementMessageListener) proxy.getProxy();
    }

    @Test
    void onlyFailureCanOmitUpdateIdentity() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            var listener = listener(factory);
            assertThrows(ConstraintViolationException.class, () -> listener.onUpdateResponse(
                    new UpdateResponse(sagaId, id, null, UpdateStatus.COMPLETED, List.of())));
            assertThrows(ConstraintViolationException.class, () -> listener.onUpdateResponse(
                    new UpdateResponse(sagaId, id, null, UpdateStatus.CANCELLED, List.of())));
            verifyNoInteractions(update);
            var failed = new UpdateResponse(sagaId, id, null, UpdateStatus.FAILED, List.of("초기화 거절"));
            listener.onUpdateResponse(failed);
            verify(update).rollback(failed);
        }
    }

    @Test
    void rejectsMissingReasonsButAcceptsAnEmptyListForApproval() {
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            var listener = listener(factory);
            assertThrows(ConstraintViolationException.class, () -> listener.onUpdateResponse(
                    new UpdateResponse(sagaId, id, null, UpdateStatus.FAILED, null)));
            assertThrows(ConstraintViolationException.class, () -> listener.onApprovalResponse(
                    new ApprovalResponse(sagaId, id, true, null)));
            verifyNoInteractions(update, approval);
            var approved = new ApprovalResponse(sagaId, id, true, List.of());
            listener.onApprovalResponse(approved);
            verify(approval).process(approved);
        }
    }
}
