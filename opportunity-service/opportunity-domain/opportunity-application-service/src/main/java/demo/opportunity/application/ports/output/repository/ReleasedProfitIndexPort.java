package demo.opportunity.application.ports.output.repository;

import java.util.UUID;

@FunctionalInterface
public interface ReleasedProfitIndexPort {
    void removeCurrentByBinding(String text, UUID eventId);
}
