package demo.integration.application.ports.input;

import demo.common.domain.valueobject.ContributionStatus;

import java.util.List;
import java.util.UUID;

@FunctionalInterface
public interface ContributionResponseInputPort {
    record Response(UUID sagaId, UUID integrationId, ContributionStatus status, List<String> reasons) {}

    void handle(Response response);
}
