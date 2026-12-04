package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationApprovedEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCancelledEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;

import java.util.List;

public interface IntegrationDomainService {

    @NonNull IntegrationCreatedEvent createIntegration(@NonNull Integration integration);

    @NonNull IntegrationApprovedEvent approveIntegration(@NonNull Integration integration);

    @NonNull IntegrationCancelledEvent startIntegrationCancellation(@NonNull Integration integration, @NonNull List<String> failureMessages);

}
