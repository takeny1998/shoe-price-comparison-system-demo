package demo.common.messaging;

import jakarta.validation.ConstraintViolationException;
import demo.common.messaging.exception.RetryableMessageHandlingException;
import demo.common.messaging.exception.MessageContractException;
import demo.common.domain.exception.DomainException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public final class MemoryMessageBus implements MessageBus {
    private final ArrayDeque<MessageEnvelope<?>> queue = new ArrayDeque<>();
    private final Map<Class<?>, Consumer<MessageEnvelope<?>>> subscriptions = new HashMap<>();
    private final List<FailedMessage> failed = new ArrayList<>();

    @Override
    public <T> void subscribe(final Class<T> type, final Consumer<MessageEnvelope<T>> handler) {
        if (subscriptions.putIfAbsent(type, message -> handler.accept(new MessageEnvelope<>(
                message.messageId(), message.flowId(), message.sagaId(), type.cast(message.payload())))) != null) {
            throw new IllegalStateException("같은 메시지 자료형의 수신기가 이미 등록됐습니다.");
        }
    }

    @Override
    public void enqueue(final MessageEnvelope<?> message) {
        queue.addLast(message);
    }

    @Override
    public Optional<MessageEnvelope<?>> poll() {
        return Optional.ofNullable(queue.pollFirst());
    }

    @Override
    public boolean dispatchNext() {
        final Optional<MessageEnvelope<?>> next = poll();
        next.ifPresent(this::dispatch);
        return next.isPresent();
    }

    public void dispatch(final MessageEnvelope<?> message) {
        final Consumer<MessageEnvelope<?>> handler = subscriptions.get(message.payload().getClass());
        if (handler == null) {
            failed.add(new FailedMessage(message, FailureKind.INPUT_REJECTED,
                    new MessageContractException("수신기가 등록되지 않은 메시지입니다.")));
            return;
        }
        try {
            handler.accept(message);
        } catch (final RuntimeException failure) {
            final FailureKind kind = switch (failure) {
                case MessageContractException rejected -> FailureKind.INPUT_REJECTED;
                case ConstraintViolationException rejected -> FailureKind.INPUT_REJECTED;
                case DomainException rejected -> FailureKind.DOMAIN_REJECTED;
                case RetryableMessageHandlingException transientFailure -> FailureKind.RETRYABLE;
                default -> FailureKind.PROCESSING_ERROR;
            };
            failed.add(new FailedMessage(message, kind, failure));
        }
    }

    public List<FailedMessage> failed() {
        return List.copyOf(failed);
    }

    public void retryFailed() {
        failed.removeIf(failure -> {
            if (failure.kind() != FailureKind.RETRYABLE) {
                return false;
            }
            enqueue(failure.message());
            return true;
        });
    }

    public enum FailureKind {
        INPUT_REJECTED, DOMAIN_REJECTED, RETRYABLE, PROCESSING_ERROR
    }

    public record FailedMessage(MessageEnvelope<?> message, FailureKind kind, RuntimeException cause) {}
}
