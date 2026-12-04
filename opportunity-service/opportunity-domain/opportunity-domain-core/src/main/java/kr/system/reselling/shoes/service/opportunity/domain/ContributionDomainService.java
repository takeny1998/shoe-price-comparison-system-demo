package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;

import java.util.List;

public interface ContributionDomainService {

    List<ArticleVariant> resolveAffectedVariants(@NonNull Contribution contribution, @NonNull List<Opportunity> marketOpportunities);

    ContributionEvent createContribution(@NonNull Contribution contribution,
                                         @NonNull List<Opportunity> opportunities,
                                         @NonNull List<String> failureMessages);

    ContributionEvent cancelContribution(@NonNull Contribution contribution,
                                         @NonNull List<Opportunity> opportunities);

    boolean canReleaseProfits(@NonNull Contribution contribution);

    ContributionReleasedEvent releaseProfits(@NonNull Contribution contribution,
                                              @NonNull List<ArticleVariant> variants,
                                              @NonNull List<Opportunity> opportunities);
}
