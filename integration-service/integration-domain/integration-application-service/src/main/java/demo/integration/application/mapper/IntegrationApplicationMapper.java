package demo.integration.application.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.application.ports.input.IntegrationInputPort.IntegrationView;
import demo.integration.application.ports.input.IntegrationInputPort.Start;
import demo.integration.application.ports.output.message.IntegrationOutbox.Approve;
import demo.integration.application.ports.output.message.IntegrationOutbox.Contribute;
import demo.integration.application.ports.output.repository.IntegrationRepository.SagaRow;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;

import java.util.List;

public final class IntegrationApplicationMapper {
    public Integration toIntegration(Start input) {
        TradeType type = input.tradeType().equals("BUY") ? TradeType.BUYING : TradeType.SELLING;
        var money = new Money(input.price());
        var line = new IntegrationLine(null, new CatalogEntryId(input.entryId()),
                type == TradeType.SELLING ? money : null, type == TradeType.BUYING ? money : null);
        return new Integration(null, null, new ObservationId(input.observationId()), input.revision(),
                new ProductMarketId(input.marketCode(), input.marketProductCode()), type, List.of(line),
                input.validUntil(), input.observedAt(), null, null, List.of());
    }

    public IntegrationView toView(SagaRow row) {
        Integration integration = row.integration();
        return new IntegrationView(integration.id().value(), integration.trackingId().value(), row.sagaId(),
                integration.status().name(), row.status().name(), integration.failureMessages());
    }

    public Contribute toContribution(SagaRow row) {
        Integration integration = row.integration();
        IntegrationLine line = integration.lines().getFirst();
        return new Contribute(row.sagaId(), integration.id().value(), integration.observationId().value(),
                integration.revision(), integration.marketId().marketCode(), integration.marketId().marketProductCode(),
                line.entryId().value(), line.maxSellingPrice() == null ? null : line.maxSellingPrice().amount(),
                line.minBuyingPrice() == null ? null : line.minBuyingPrice().amount(),
                integration.observedAt(), integration.createdAt(), integration.validUntil());
    }

    public Approve toApproval(SagaRow row) {
        Integration integration = row.integration();
        return new Approve(row.sagaId(), integration.id().value(), integration.marketId().marketCode(),
                integration.marketId().marketProductCode(), integration.observationId().value(), integration.revision(),
                integration.createdAt());
    }
}
