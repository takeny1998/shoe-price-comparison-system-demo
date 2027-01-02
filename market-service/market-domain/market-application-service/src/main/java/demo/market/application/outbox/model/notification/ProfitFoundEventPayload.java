package demo.market.application.outbox.model.notification;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record ProfitFoundEventPayload(UUID profitId, BigDecimal buyingPrice, BigDecimal sellingPrice) {}
