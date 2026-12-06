package demo.opportunity.application;

import demo.common.domain.IntegrationId;
import demo.opportunity.application.ports.input.ContributionQueryHandler;
import demo.opportunity.application.ports.output.ContributionRepository;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.valueobject.ContributionStatus;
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
