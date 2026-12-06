package demo.integration.domain;

import java.util.Optional;
import demo.integration.domain.entity.IntegrationLine;
import java.time.Instant;
import demo.common.domain.Money;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.TradeType;
import demo.common.domain.ProductMarketId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import lombok.RequiredArgsConstructor;

import demo.integration.domain.entity.Integration;
import java.time.Clock;
import java.util.List;

@RequiredArgsConstructor
public final class IntegrationDomainServiceImpl implements IntegrationDomainService {
    private final Clock clock;

    @Override
    public Integration createIntegration(final ProductId productId, final ObservationId observationId, final long revision,
                                         final ProductMarketId market, final TradeType tradeType, final CatalogEntryId entryId,
                                         final Money price, final Instant observedAt, final Instant validUntil) {
        final IntegrationLine line = IntegrationLine.create(productId, entryId,
                tradeType == TradeType.SELLING ? Optional.of(price) : Optional.empty(),
                tradeType == TradeType.BUYING ? Optional.of(price) : Optional.empty());
        return Integration.create(productId, observationId, revision, market, tradeType, line,
                observedAt, validUntil, clock.instant());
    }

    @Override
    public void approveIntegration(final Integration integration) {
        integration.approve();
    }

    @Override
    public void startIntegrationCancellation(final Integration integration, final List<String> failures) {
        integration.initCancellation(failures);
    }
}
