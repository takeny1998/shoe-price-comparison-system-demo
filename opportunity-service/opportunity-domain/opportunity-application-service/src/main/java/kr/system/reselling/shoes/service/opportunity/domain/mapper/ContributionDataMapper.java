package kr.system.reselling.shoes.service.opportunity.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.event.ContributionEvent;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class ContributionDataMapper {

    public Contribution toContribution(final @NonNull ContributionRequest contribution) {
        final ObservationId observationId = new ObservationId(contribution.observationId());
        return Contribution.builder()
                .integrationId(new IntegrationId(contribution.integrationId()))
                .observationId(observationId)
                .revision(contribution.revision())
                .marketId(new ProductMarketId(contribution.marketCode(), contribution.marketProductCode()))
                .authorityAt(contribution.observedAt())
                .integratedAt(contribution.integratedAt())
                .validUntil(contribution.validUntil())
                .lines(contribution.lines().stream()
                        .map(line -> toContributionLine(contribution.observedAt(), contribution.validUntil(), line))
                        .toList())
                .build();
    }

    public IntegrationEventPayload toIntegrationEventPayload(final @NonNull ContributionEvent contributionEvent) {
        final Contribution contribution = contributionEvent.getContribution();
        return IntegrationEventPayload.builder()
                .integrationId(contribution.getIntegrationId().getValue())
                .contributionId(contribution.getId().getValue())
                .contributionStatus(contribution.getStatus())
                .createdAt(contributionEvent.getCreatedAt())
                .failureMessages(contributionEvent.getFailureMessages())
                .build();
    }

    private static ContributionLine toContributionLine(final @NonNull Instant authorityAt,
                                                       final @NonNull Instant validUntil,
                                                       final ContributionRequest.@NonNull Line line) {
        return ContributionLine.builder()
                .articleVariant(new ArticleVariant(line.articleId(), line.sizeId()))
                .sellingPrice(Optional.ofNullable(line.sellingPrice()).map(Money::new).orElse(null))
                .buyingPrice(Optional.ofNullable(line.buyingPrice()).map(Money::new).orElse(null))
                .authorityAt(authorityAt)
                .validUntil(validUntil)
                .build();
    }
}
