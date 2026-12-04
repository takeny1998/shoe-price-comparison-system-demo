package demo.shoes.product.application.port;

import demo.shoes.product.domain.Observation.Listing;

import java.time.Instant;
import java.util.Currency;
import java.util.Objects;
import java.util.Optional;

public interface ObservationInput {
    record Input(String eventId, Listing listing, long amount, Currency currency,
                 Instant observedAt, long sourceSequence) {
        public Input {
            Objects.requireNonNull(listing, "시장 목록이 필요합니다.");
            Objects.requireNonNull(listing.side(), "시장 거래 역할이 필요합니다.");
            Objects.requireNonNull(currency, "화폐 단위가 필요합니다.");
            Objects.requireNonNull(observedAt, "관측 시각이 필요합니다.");
            if (eventId == null || eventId.isBlank() || amount <= 0 || sourceSequence <= 0) {
                throw new IllegalArgumentException("이벤트 ID와 양의 금액·관측 순번이 필요합니다.");
            }
            if (listing.market() == null || listing.market().isBlank()
                    || listing.listing() == null || listing.listing().isBlank()
                    || listing.variant() == null || listing.variant().isBlank()) {
                throw new IllegalArgumentException("시장 목록 식별에 시장, 목록, 규격이 모두 필요합니다.");
            }
        }
    }

    record Recorded(String observationId, String eventId, Listing listing, long amount,
                    Currency currency, Instant observedAt, long sourceSequence) {}

    record Authority(String observationId, long revision) {}
    enum ApprovalDecision { APPROVED, STALE_OBSERVATION, STALE_REVISION }

    Recorded record(Input input);
    Authority reinterpret(String observationId, String resolvedIdentity);
    Authority authority(String observationId);
    ApprovalDecision approve(String observationId, long revision);
    Optional<Recorded> findById(String observationId);
    Optional<Recorded> current(Listing listing);
}
