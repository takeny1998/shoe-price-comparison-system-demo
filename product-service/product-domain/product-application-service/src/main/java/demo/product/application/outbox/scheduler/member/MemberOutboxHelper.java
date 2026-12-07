package demo.product.application.outbox.scheduler.member;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.member.MemberOutboxMessage;
import demo.product.application.outbox.model.member.MemberOutboxMessage.ProfitResponse;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class MemberOutboxHelper {
    private final MemberOutboxRepository repository;

    @Transactional
    public void updateOutboxMessage(final MemberOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    @Transactional
    public void saveResponseOutboxMessage(final ProfitResponse payload) {
        repository.saveProfitResponse(new MemberOutboxMessage(UUID.randomUUID(), payload.flowId(), payload.sagaId(), MemberOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME, payload));
    }

    @Transactional(readOnly = true)
    public List<MemberOutboxMessage> findByStatus(final OutboxStatus status) {
        return repository.findByStatus(status);
    }

    @Transactional
    public boolean replayProfitResponse(final UUID sagaId) {
        final Optional<MemberOutboxMessage> response = repository.findProfitResponse(sagaId);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
