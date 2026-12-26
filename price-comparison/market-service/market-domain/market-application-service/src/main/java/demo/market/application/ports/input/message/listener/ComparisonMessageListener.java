package demo.market.application.ports.input.message.listener;

import demo.market.domain.valueobject.UpdateId;

public interface ComparisonMessageListener {
    void compare(ComparisonRequest request);

    record ComparisonRequest(UpdateId updateId) {}
}
