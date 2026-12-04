package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;

import java.time.Instant;
import java.util.List;

public interface OpportunityDomainService {

    void applyContribution(@NonNull Contribution contribution,
                           @NonNull List<Opportunity> opportunities,
                           @NonNull Instant createdAt);

    ContributionReleasedEvent releaseProfits(@NonNull Contribution contribution,
                                  @NonNull List<ArticleVariant> variants,
                                  @NonNull List<Opportunity> opportunities,
                                  @NonNull Instant evaluatedAt);

}
