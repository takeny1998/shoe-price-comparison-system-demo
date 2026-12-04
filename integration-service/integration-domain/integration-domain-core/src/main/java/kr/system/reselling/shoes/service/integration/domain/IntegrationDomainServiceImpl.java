package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationApprovedEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCancelledEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;

@RequiredArgsConstructor
public class IntegrationDomainServiceImpl implements IntegrationDomainService {

    private final Clock clock;

    @Override
    public @NonNull IntegrationCreatedEvent createIntegration(final @NonNull Integration integration) {

        final Instant createdAt = clock.instant();

        final List<IntegrationLine> aggregatedLines = aggregateIntegrationLines(integration.getLines());
        integration.bindLines(aggregatedLines);

        integration.initialize(createdAt);

        return IntegrationCreatedEvent.builder()
                .integration(integration)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public @NonNull IntegrationApprovedEvent approveIntegration(final @NonNull Integration integration) {
        final Instant createdAt = clock.instant();

        integration.approve();
        return IntegrationApprovedEvent.builder()
                .integration(integration)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public @NonNull IntegrationCancelledEvent startIntegrationCancellation(
            final @NonNull Integration integration,
            final @NonNull List<String> failureMessages
    ) {
        final Instant createdAt = clock.instant();
        integration.initCancellation(failureMessages);

        return IntegrationCancelledEvent.builder()
                .integration(integration)
                .createdAt(createdAt)
                .build();
    }

    private List<IntegrationLine> aggregateIntegrationLines(final @NonNull List<IntegrationLine> sourceLines) {
        final Map<ArticleVariant, IntegrationLine> linesByArticleVariant = new LinkedHashMap<>();
        for (final IntegrationLine sourceLine : sourceLines) {
            final ArticleVariant articleVariant = sourceLine.getArticleVariant();
            final IntegrationLine aggregated = linesByArticleVariant.computeIfAbsent(
                    articleVariant,
                    ignored -> IntegrationLine.builder()
                            .articleVariant(articleVariant)
                            .build());
            aggregated.aggregate(
                    sourceLine.getMaxSellingPrice(),
                    sourceLine.getMinBuyingPrice());
        }
        return new ArrayList<>(linesByArticleVariant.values());
    }

}
