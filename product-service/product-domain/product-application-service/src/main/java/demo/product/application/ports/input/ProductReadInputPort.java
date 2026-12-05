package demo.product.application.ports.input;

import demo.product.application.ports.input.ProductInputPort.ObservationView;

import java.util.Optional;
import java.util.UUID;

public interface ProductReadInputPort {
    Optional<ObservationView> interpretation(UUID observationId);
    Optional<ObservationView> current(String marketCode, String marketProductCode);
}
