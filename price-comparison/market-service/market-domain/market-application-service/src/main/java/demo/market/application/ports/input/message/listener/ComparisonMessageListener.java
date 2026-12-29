package demo.market.application.ports.input.message.listener;

import demo.common.application.validation.RequiredId;
import demo.market.domain.valueobject.UpdateId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public interface ComparisonMessageListener {
    void compare(@NotNull @Valid ComparisonRequest request);

    record ComparisonRequest(@RequiredId UpdateId updateId) {}
}
