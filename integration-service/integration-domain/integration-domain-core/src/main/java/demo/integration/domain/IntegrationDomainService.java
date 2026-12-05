package demo.integration.domain;

import demo.integration.domain.entity.Integration;
import java.util.List;

public interface IntegrationDomainService {
    void createIntegration(Integration integration);

    void approveIntegration(Integration integration);

    void startIntegrationCancellation(Integration integration, List<String> failures);
}
