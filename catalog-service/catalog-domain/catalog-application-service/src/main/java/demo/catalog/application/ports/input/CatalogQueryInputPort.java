package demo.catalog.application.ports.input;

import java.util.Optional;
import demo.catalog.application.model.BindingView;

public interface CatalogQueryInputPort {
    Optional<BindingView> resolve(String bindingText);
    boolean hasPendingTransfer(String bindingText);
}
