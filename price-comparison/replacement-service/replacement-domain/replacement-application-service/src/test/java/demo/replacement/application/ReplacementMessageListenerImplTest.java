package demo.replacement.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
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
    @Test
    void onlyFailureCanOmitUpdateIdentity() {
        var saga = mock(ReplacementUpdateSaga.class);
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            var target = new ReplacementMessageListenerImpl(mock(ReplacementRepository.class),
                    new ReplacementDomainServiceImpl(Clock.systemUTC()), new ReplacementDataMapper(),
                    mock(MarketOutboxHelper.class), saga, mock(ReplacementApprovalSaga.class));
            var proxy = new ProxyFactory(target);
            proxy.addAdvice(new MethodValidationInterceptor(factory.getValidator()));
            var listener = (ReplacementMessageListener) proxy.getProxy();
            var id = new ReplacementId(UUID.randomUUID());
            var correlation = UUID.randomUUID();
            assertThrows(ConstraintViolationException.class, () -> listener.onUpdateCompleted(
                    new UpdateResponse(correlation, id, null, UpdateStatus.COMPLETED, List.of())));
            assertThrows(ConstraintViolationException.class, () -> listener.onUpdateCancelled(
                    new UpdateResponse(correlation, id, null, UpdateStatus.CANCELLED, List.of())));
            verifyNoInteractions(saga);
            var failed = new UpdateResponse(correlation, id, null, UpdateStatus.FAILED, List.of("초기화 거절"));
            listener.onUpdateFailed(failed);
            verify(saga).rollback(failed);
        }
    }
}
