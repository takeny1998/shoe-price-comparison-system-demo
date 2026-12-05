package demo.catalog.application.ports.input;

import java.util.Optional;
import java.util.UUID;

public interface CatalogQueryInputPort {
    record BindingView(UUID entryId, UUID bindingId, String text) {}

    Optional<BindingView> resolve(String bindingText);
    boolean hasPendingTransfer(String bindingText);
}
