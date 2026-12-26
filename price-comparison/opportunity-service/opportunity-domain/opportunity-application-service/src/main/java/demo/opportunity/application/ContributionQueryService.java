package demo.opportunity.application;

import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.ports.input.handler.query.ContributionQueryHandler;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.domain.entity.Contribution;
import demo.common.domain.valueobject.ContributionStatus;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionQueryService implements ContributionQueryHandler {
    private final ContributionRepository contributions;

    @Override
    public Optional<ContributionStatus> findStatus(final IntegrationId id) {
        return contributions.findByIntegrationId(id).map(Contribution::status);
    }
}
