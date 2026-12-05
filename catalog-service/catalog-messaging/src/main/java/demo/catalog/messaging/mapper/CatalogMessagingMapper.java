package demo.catalog.messaging.mapper;

import demo.catalog.application.ports.input.CatalogApplicationService.RegisterBinding;
import demo.catalog.application.ports.input.CatalogApplicationService.TransferBinding;
import demo.catalog.application.ports.output.message.CatalogOutbox.BindingChanged;

import java.util.Objects;
import java.util.UUID;

public final class CatalogMessagingMapper {
    public record Register(UUID eventId, UUID targetId, String bindingText) {}
    public record Transfer(UUID eventId, UUID sourceId, UUID targetId, UUID bindingId, String bindingText) {}
    public record Changed(UUID eventId, UUID sourceId, UUID targetId, UUID bindingId, String bindingText) {}

    public RegisterBinding toCommand(Register message) {
        return new RegisterBinding(Objects.requireNonNull(message.eventId()), message.targetId(),
                requireText(message.bindingText()));
    }

    public TransferBinding toCommand(Transfer message) {
        return new TransferBinding(Objects.requireNonNull(message.eventId()), Objects.requireNonNull(message.sourceId()),
                Objects.requireNonNull(message.targetId()), Objects.requireNonNull(message.bindingId()),
                requireText(message.bindingText()));
    }

    public Changed toMessage(BindingChanged payload) {
        return new Changed(payload.eventId(), payload.sourceId(), payload.targetId(), payload.bindingId(),
                payload.bindingText());
    }

    private String requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("외부 상품 식별값이 필요합니다.");
        }
        return text;
    }
}
