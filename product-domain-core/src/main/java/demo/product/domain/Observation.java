package demo.product.domain;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public record Observation(Raw raw, Identity identity, long revision) {
    public enum Side { BUY, SELL }
    public enum Rejection { STALE_ID, STALE_REVISION }

    public record Raw(String eventId, String listing, Side side, int price, boolean available,
                      Instant observedAt, Instant validUntil) {
        public Raw {
            if (eventId.isBlank() || listing.isBlank() || price <= 0
                    || !validUntil.isAfter(observedAt)) {
                throw new IllegalArgumentException("관측 ID, 외부 목록, 양수 가격과 유효한 시간 범위가 필요합니다.");
            }
            Objects.requireNonNull(side);
        }
    }

    public record Identity(String variant, long generation) {}

    public static Observation initial(Raw raw) {
        return new Observation(raw, null, 1);
    }

    public boolean isNewerThan(Observation other) {
        return raw.observedAt().isAfter(other.raw.observedAt());
    }

    public Observation reinterpret(Identity resolved) {
        if (Objects.equals(identity, resolved)) {
            return this;
        }
        // 재고가 없는 관측은 해석을 보존하되 시장 반영 입력을 만들지 않는다.
        return new Observation(raw, resolved, raw.available() ? revision + 1 : revision);
    }

    public Set<Rejection> approve(Observation current, long requestedRevision) {
        var rejection = EnumSet.noneOf(Rejection.class);
        if (current == null || !raw.eventId().equals(current.raw.eventId())) {
            rejection.add(Rejection.STALE_ID);
        }
        if (revision != requestedRevision) {
            rejection.add(Rejection.STALE_REVISION);
        }
        return Set.copyOf(rejection);
    }
}
