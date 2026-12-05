package demo.opportunity.messaging.mapper;

import demo.opportunity.application.ports.input.ProfitBindingChangeListener.BindingChange;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.input.OpportunityMessageListener.RoundRequest;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.Candidate;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.ContributionResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class OpportunityMessagingMapper {
    public record ContributionMessage(UUID sagaId, UUID integrationId, UUID observationId, long revision,
                                      String marketCode, String marketProductCode, UUID entryId,
                                      BigDecimal sellingPrice, BigDecimal buyingPrice, Instant observedAt,
                                      Instant integratedAt, Instant validUntil) {}
    public record RoundMessage(UUID sagaId, UUID integrationId) {}
    public record BindingChanged(String text, UUID eventId) {}
    public record ContributionReply(UUID sagaId, UUID integrationId, String status, List<String> reasons) {}
    public record CandidateMessage(UUID profitId, BigDecimal buy, BigDecimal sell, String buyingMarket,
                                   String buyingProductCode, String sellingMarket, String sellingProductCode,
                                   UUID buyingObservationId, UUID sellingObservationId) {}

    public ContributionRequest toCommand(ContributionMessage message) {
        BigDecimal sell = message.sellingPrice();
        BigDecimal buy = message.buyingPrice();
        if ((sell == null) == (buy == null) || (sell == null ? buy : sell).signum() <= 0) {
            throw new IllegalArgumentException("양수인 매수 또는 매도 가격 하나가 필요합니다.");
        }
        if (message.revision() < 1 || !Objects.requireNonNull(message.validUntil())
                .isAfter(Objects.requireNonNull(message.observedAt()))) {
            throw new IllegalArgumentException("양수 리비전과 유효한 관측 범위가 필요합니다.");
        }
        return new ContributionRequest(Objects.requireNonNull(message.sagaId()), Objects.requireNonNull(message.integrationId()),
                Objects.requireNonNull(message.observationId()), message.revision(), requireText(message.marketCode()),
                requireText(message.marketProductCode()), Objects.requireNonNull(message.entryId()), sell, buy,
                message.observedAt(), Objects.requireNonNull(message.integratedAt()), message.validUntil());
    }

    public RoundRequest toCommand(RoundMessage message) {
        return new RoundRequest(Objects.requireNonNull(message.sagaId()), Objects.requireNonNull(message.integrationId()));
    }

    public BindingChange toCommand(BindingChanged message) {
        return new BindingChange(requireText(message.text()), Objects.requireNonNull(message.eventId()));
    }

    public ContributionReply toMessage(ContributionResponse payload) {
        return new ContributionReply(payload.sagaId(), payload.integrationId(), payload.status(), payload.reasons());
    }

    public CandidateMessage toMessage(Candidate payload) {
        ProfitView row = payload.profit();
        return new CandidateMessage(row.profitId(), row.buy().price(), row.sell().price(), row.buy().marketCode(),
                row.buy().marketProductCode(), row.sell().marketCode(), row.sell().marketProductCode(),
                row.buy().observationId(), row.sell().observationId());
    }

    private static String requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("외부 시장 또는 바인딩 식별값이 필요합니다.");
        }
        return text;
    }
}
