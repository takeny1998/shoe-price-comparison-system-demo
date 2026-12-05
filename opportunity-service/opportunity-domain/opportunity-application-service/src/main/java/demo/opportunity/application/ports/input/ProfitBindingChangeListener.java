package demo.opportunity.application.ports.input;

import java.util.UUID;

@FunctionalInterface
public interface ProfitBindingChangeListener {
    record BindingChange(String text, UUID eventId) {}

    void invalidateBinding(BindingChange binding);
}
