package demo.catalog.application.ports.output.message;

import java.util.Optional;
import java.util.UUID;

public interface CatalogOutbox {
    enum Destination { PRODUCT, OPPORTUNITY }

    record BindingChanged(UUID eventId, UUID sourceId, UUID targetId, UUID bindingId, String bindingText) {}

    Optional<BindingChanged> next(Destination destination);
    void delivered(UUID eventId, Destination destination);
    boolean hasPendingTransfer(String bindingText);
}
