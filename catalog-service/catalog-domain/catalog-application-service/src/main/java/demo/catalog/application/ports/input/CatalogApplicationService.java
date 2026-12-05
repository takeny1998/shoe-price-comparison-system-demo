package demo.catalog.application.ports.input;

import java.util.UUID;

public interface CatalogApplicationService {
    record RegisterBinding(UUID eventId, UUID targetId, String bindingText) {}
    record TransferBinding(UUID eventId, UUID sourceId, UUID targetId, UUID bindingId, String bindingText) {}

    CatalogQueryInputPort.BindingView register(RegisterBinding command);
    CatalogQueryInputPort.BindingView transfer(TransferBinding command);
}
