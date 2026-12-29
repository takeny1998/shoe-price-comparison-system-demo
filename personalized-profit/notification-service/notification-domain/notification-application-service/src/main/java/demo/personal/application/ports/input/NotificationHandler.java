package demo.personal.application.ports.input;

import demo.personal.domain.Notification;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Optional;

public interface NotificationHandler {
    record CalculationResponse(@NotNull Key requestKey, @NotNull Quote quote) {}

    Optional<Notification> evaluate(@NotNull @Valid CalculationResponse response);
}
