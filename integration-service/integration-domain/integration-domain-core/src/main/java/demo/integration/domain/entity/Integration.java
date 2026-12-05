package demo.integration.domain.entity;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.integration.domain.valueobject.TrackingId;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Integration(IntegrationId id, TrackingId trackingId, ObservationId observationId, long revision,
                          ProductMarketId marketId, TradeType tradeType, List<IntegrationLine> lines, Instant validUntil,
                          Instant observedAt, IntegrationStatus status, Instant createdAt, List<String> failureMessages) {
    public Integration {
        lines = List.copyOf(lines);
        failureMessages = List.copyOf(failureMessages);
    }

    public Integration initialize(Instant now) {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 통합입니다.");
        }
        return new Integration(new IntegrationId(UUID.randomUUID()), new TrackingId(UUID.randomUUID()),
                observationId, revision, marketId, tradeType, lines.stream().map(IntegrationLine::initialize).toList(),
                validUntil, observedAt, IntegrationStatus.PENDING, now, List.of());
    }

    public Integration contribute() {
        requireStatus(IntegrationStatus.PENDING);
        return withStatus(IntegrationStatus.CONTRIBUTED, failureMessages);
    }

    public Integration approve() {
        requireStatus(IntegrationStatus.CONTRIBUTED);
        return withStatus(IntegrationStatus.APPROVED, failureMessages);
    }

    public Integration initCancellation(List<String> failures) {
        requireStatus(IntegrationStatus.CONTRIBUTED);
        return withStatus(IntegrationStatus.CANCELLING, failures);
    }

    public Integration cancel(List<String> failures) {
        if (status != IntegrationStatus.PENDING && status != IntegrationStatus.CANCELLING) {
            throw new IllegalStateException("이 통합 상태에서는 취소할 수 없습니다.");
        }
        return withStatus(IntegrationStatus.CANCELLED, failures);
    }

    private void requireStatus(IntegrationStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("현재 통합 상태에서 전이할 수 없습니다.");
        }
    }

    private Integration withStatus(IntegrationStatus next, List<String> failures) {
        return new Integration(id, trackingId, observationId, revision, marketId, tradeType, lines, validUntil, observedAt,
                next, createdAt, failures);
    }
}
