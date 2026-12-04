package kr.system.reselling.shoes.service.opportunity.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.entity.OpportunityHistory;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionCancelledEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionCompletedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionFailedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionReleasedEvent;
import kr.system.reselling.shoes.service.opportunity.domain.exception.OpportunityDomainException;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Objects;

@RequiredArgsConstructor
public class ContributionDomainServiceImpl implements ContributionDomainService {

    private final Clock clock;
    private final OpportunityDomainService opportunityDomainService;

    @Override
    public List<ArticleVariant> resolveAffectedVariants(final @NonNull Contribution contribution,
                                                        final @NonNull List<Opportunity> marketOpportunities) {
        final LinkedHashSet<ArticleVariant> variants = new LinkedHashSet<>();
        marketOpportunities.stream().filter(Opportunity::isActive)
                .map(Opportunity::getArticleVariant).forEach(variants::add);
        contribution.getLines().stream().map(line -> line.articleVariant()).forEach(variants::add);
        return List.copyOf(variants);
    }

    @Override
    public ContributionEvent createContribution(final @NonNull Contribution contribution,
                                                final @NonNull List<Opportunity> opportunities,
                                                final @NonNull List<String> failureMessages) {
        final Instant createdAt = clock.instant();
        contribution.initialize(createdAt);

        validateCurrentProjection(contribution, opportunities, failureMessages);
        if (!failureMessages.isEmpty()) {
            contribution.updateStatus(ContributionStatus.FAILED);
            return ContributionFailedEvent.builder()
                    .contribution(contribution)
                    .failedAt(createdAt)
                    .failureMessages(failureMessages)
                    .createdAt(createdAt)
                    .build();
        }

        opportunityDomainService.applyContribution(contribution, opportunities, createdAt);
        contribution.updateStatus(ContributionStatus.COMPLETED);

        return ContributionCompletedEvent.builder()
                .contribution(contribution)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public ContributionEvent cancelContribution(final @NonNull Contribution contribution,
                                               final @NonNull List<Opportunity> opportunities) {
        final Instant createdAt = clock.instant();
        if (contribution.getStatus() == ContributionStatus.CANCELLED) {
            return ContributionCancelledEvent.builder()
                    .contribution(contribution)
                    .createdAt(createdAt)
                    .build();
        }
        if (contribution.getStatus() == ContributionStatus.COMPLETED) {
            if (contribution.getReleasedAt() != null) {
                throw new OpportunityDomainException("Release가 완료된 Contribution은 보상할 수 없습니다.");
            }
            compensate(contribution, opportunities, createdAt);
        } else if (contribution.getStatus() != ContributionStatus.FAILED) {
            throw new OpportunityDomainException(
                    "취소할 수 없는 Contribution 상태입니다. status=%s".formatted(contribution.getStatus()));
        }

        contribution.updateStatus(ContributionStatus.CANCELLED);
        return ContributionCancelledEvent.builder()
                .contribution(contribution)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public boolean canReleaseProfits(final @NonNull Contribution contribution) {
        return contribution.getStatus() == ContributionStatus.COMPLETED
                && contribution.getReleasedAt() == null;
    }

    @Override
    public ContributionReleasedEvent releaseProfits(final @NonNull Contribution contribution,
                                                     final @NonNull List<ArticleVariant> variants,
                                                     final @NonNull List<Opportunity> opportunities) {
        final Instant evaluatedAt = clock.instant();
        return opportunityDomainService.releaseProfits(contribution, variants, opportunities, evaluatedAt);
    }

    private void validateCurrentProjection(final @NonNull Contribution contribution,
                                           final @NonNull List<Opportunity> opportunities,
                                           final @NonNull List<String> failureMessages) {
        final boolean stale = opportunities.stream()
                .filter(opportunity -> Objects.equals(opportunity.getMarketId(), contribution.getMarketId()))
                .filter(opportunity -> opportunity.getAuthorityAt() != null)
                .anyMatch(opportunity -> opportunity.getAuthorityAt().isAfter(contribution.getAuthorityAt())
                        || (opportunity.getAuthorityAt().equals(contribution.getAuthorityAt())
                        && opportunity.getIntegratedAt().isAfter(contribution.getIntegratedAt())));
        if (stale) {
            failureMessages.add("현재 Opportunity 변경보다 오래된 Contribution은 적용할 수 없습니다.");
        }
    }

    private void compensate(final @NonNull Contribution contribution,
                            final @NonNull List<Opportunity> opportunities,
                            final @NonNull Instant compensatedAt) {
        for (final OpportunityHistory history : contribution.getHistories()) {
            opportunities.stream()
                    .filter(opportunity -> Objects.equals(opportunity.getId(), history.getOpportunityId()))
                    .findFirst()
                    .filter(current -> isStillApplied(contribution, current))
                    .ifPresent(current -> current.restore(history, compensatedAt));
        }
    }

    private boolean isStillApplied(final @NonNull Contribution contribution, final @NonNull Opportunity opportunity) {
        return Objects.equals(opportunity.getObservationId(), contribution.getObservationId())
                && Objects.equals(opportunity.getIntegratedAt(), contribution.getIntegratedAt());
    }
}
