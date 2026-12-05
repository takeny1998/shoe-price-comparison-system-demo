package demo.catalog.application.ports.input;

import demo.catalog.application.model.BindingView;

import java.util.UUID;

public interface CatalogApplicationService {
    record RegisterBinding(UUID eventId, UUID targetId, String bindingText) {}
    record TransferBinding(UUID eventId, UUID sourceId, UUID targetId, UUID bindingId, String bindingText) {}

    BindingView register(RegisterBinding command);
    BindingView transfer(TransferBinding command);
}
