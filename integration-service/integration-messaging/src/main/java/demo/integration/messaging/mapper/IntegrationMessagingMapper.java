package demo.integration.messaging.mapper;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.integration.application.ports.input.ApprovalResponseInputPort;
import demo.integration.application.ports.input.ContributionResponseInputPort;
import demo.integration.application.ports.input.IntegrationInputPort.Start;
import demo.integration.application.ports.output.message.IntegrationOutbox.Approve;
import demo.integration.application.ports.output.message.IntegrationOutbox.Cancel;
import demo.integration.application.ports.output.message.IntegrationOutbox.Contribute;
import demo.integration.application.ports.output.message.IntegrationOutbox.Payload;
import demo.integration.application.ports.output.message.IntegrationOutbox.Release;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class IntegrationMessagingMapper {
    public record StartMessage(UUID eventId, UUID observationId, long revision, String marketCode, String marketProductCode,
                               String tradeType, UUID entryId, BigDecimal price, Instant observedAt, Instant validUntil) {}
    public record Reply(UUID sagaId, UUID integrationId, String status, List<String> reasons) {}

    public sealed interface Message permits ContributionRequest, ApprovalRequest, CancellationRequest, ReleaseRequest {
        UUID sagaId();
        UUID integrationId();
    }
    public record ContributionRequest(UUID sagaId, UUID integrationId, UUID observationId, long revision,
                                      String marketCode, String marketProductCode, UUID entryId, BigDecimal sellingPrice,
                                      BigDecimal buyingPrice, Instant observedAt, Instant integratedAt,
                                      Instant validUntil) implements Message {}
    public record ApprovalRequest(UUID sagaId, UUID integrationId, String marketCode, String marketProductCode,
                                  UUID observationId, long revision, Instant integratedAt) implements Message {}
    public record CancellationRequest(UUID sagaId, UUID integrationId) implements Message {}
    public record ReleaseRequest(UUID sagaId, UUID integrationId) implements Message {}

    public Start toCommand(StartMessage message) {
        if (!"BUY".equals(message.tradeType()) && !"SELL".equals(message.tradeType())) {
            throw new IllegalArgumentException("매수 또는 매도 입력이 필요합니다.");
        }
        if (message.price() == null || message.price().signum() <= 0 || message.revision() < 1
                || !Objects.requireNonNull(message.validUntil()).isAfter(Objects.requireNonNull(message.observedAt()))) {
            throw new IllegalArgumentException("양수 가격·리비전과 유효한 관측 구간이 필요합니다.");
        }
        return new Start(Objects.requireNonNull(message.eventId()), Objects.requireNonNull(message.observationId()),
                message.revision(), requireText(message.marketCode()), requireText(message.marketProductCode()), message.tradeType(),
                Objects.requireNonNull(message.entryId()), message.price(), message.observedAt(), message.validUntil());
    }

    public ContributionResponseInputPort.Response toContributionResponse(Reply reply) {
        return new ContributionResponseInputPort.Response(Objects.requireNonNull(reply.sagaId()),
                Objects.requireNonNull(reply.integrationId()), ContributionStatus.valueOf(reply.status()),
                List.copyOf(reply.reasons()));
    }

    public ApprovalResponseInputPort.Response toApprovalResponse(Reply reply) {
        return new ApprovalResponseInputPort.Response(Objects.requireNonNull(reply.sagaId()),
                Objects.requireNonNull(reply.integrationId()), IntegrationApprovalStatus.valueOf(reply.status()),
                List.copyOf(reply.reasons()));
    }

    public Message toMessage(Payload payload) {
        return switch (payload) {
            case Contribute row -> new ContributionRequest(row.sagaId(), row.integrationId(), row.observationId(),
                    row.revision(), row.marketCode(), row.marketProductCode(), row.entryId(), row.sellingPrice(),
                    row.buyingPrice(), row.observedAt(), row.integratedAt(), row.validUntil());
            case Approve row -> new ApprovalRequest(row.sagaId(), row.integrationId(), row.marketCode(),
                    row.marketProductCode(), row.observationId(), row.revision(), row.integratedAt());
            case Cancel row -> new CancellationRequest(row.sagaId(), row.integrationId());
            case Release row -> new ReleaseRequest(row.sagaId(), row.integrationId());
        };
    }

    private static String requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("외부 시장 식별값이 필요합니다.");
        }
        return text;
    }
}
