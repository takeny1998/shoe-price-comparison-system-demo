package demo.product.application;

import demo.product.domain.Observation;
import demo.product.domain.Observation.Identity;
import demo.product.domain.Observation.Raw;
import demo.product.domain.Observation.Rejection;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static demo.product.domain.Observation.Side.BUY;
import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
    private final Instant time = Instant.EPOCH;
    private final Map<String, Observation> observations = new HashMap<>();
    private final Map<String, Observation> current = new HashMap<>();
    private final ProductService service = new ProductService(new ProductService.Store() {
        public Optional<Observation> find(String id) { return Optional.ofNullable(observations.get(id)); }
        public Optional<Observation> current(String listing) { return Optional.ofNullable(current.get(listing)); }
        public void save(Observation observation, boolean makeCurrent) {
            observations.put(observation.raw().eventId(), observation);
            if (makeCurrent) {
                current.put(observation.raw().listing(), observation);
            }
        }
    }, request -> OptionalInt.empty());

    @Test
    void preservesFirstEventAndChangesRevisionOnlyForEffectiveInterpretation() {
        var original = new Raw("A", "B", BUY, 100, true, time, time.plusSeconds(60));
        var first = service.record(original);
        assertSame(first, service.record(new Raw("A", "B", BUY, 110, true, time, time.plusSeconds(60))));
        var identity = new Identity("별빛/270", 1);
        var resolved = service.reinterpret("B", identity);
        assertSame(original, resolved.raw());
        assertEquals(2, resolved.revision());
        assertEquals(Optional.of(identity), service.contributionIdentity(resolved));
        assertSame(resolved, service.reinterpret("B", identity));

        var unavailable = service.record(new Raw("C", "C", BUY, 100, false, time, time.plusSeconds(60)));
        var interpreted = service.reinterpret("C", identity);
        assertEquals(identity, interpreted.identity());
        assertEquals(unavailable.revision(), interpreted.revision());
        assertTrue(service.contributionIdentity(interpreted).isEmpty());
    }

    @Test
    void rejectsStaleIdAndRevisionIndependently() {
        service.record(new Raw("A", "B", BUY, 100, true, time, time.plusSeconds(60)));
        service.record(new Raw("B", "B", BUY, 101, true, time.plusSeconds(2), time.plusSeconds(60)));
        service.record(new Raw("C", "B", BUY, 99, true, time.plusSeconds(1), time.plusSeconds(60)));
        service.reinterpret("B", new Identity("별빛/270", 1));
        assertEquals(Set.of(Rejection.STALE_ID), service.approve(new ProductInput.ApprovalCheck("B", "A", 1)));
        assertEquals(Set.of(Rejection.STALE_ID), service.approve(new ProductInput.ApprovalCheck("B", "C", 1)));
        assertEquals(Set.of(Rejection.STALE_REVISION), service.approve(new ProductInput.ApprovalCheck("B", "B", 1)));
        assertTrue(service.approve(new ProductInput.ApprovalCheck("B", "B", 2)).isEmpty());
    }
}
