package demo.integration.application.ports.input;

import demo.common.domain.valueobject.IntegrationApprovalStatus;

import java.util.List;
import java.util.UUID;

@FunctionalInterface
public interface ApprovalResponseInputPort {
    record Response(UUID sagaId, UUID integrationId, IntegrationApprovalStatus status, List<String> reasons) {}

    void handle(Response response);
}
