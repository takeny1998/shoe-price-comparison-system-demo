package demo.shoes.adapters;

import demo.shoes.product.application.ObservationService;
import demo.shoes.product.application.port.ObservationInput.Input;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.product.domain.Observation.TradeSide;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Currency;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ObservationServiceTest {
    @Test
    void preservesFirstEventContentAndSelectsOnlyTheHigherSequence() {
        var bus = new MemoryMessaging();
        var service = new ObservationService(new MemoryStore(), bus);
        var listing = new Listing("MARKET_A", "A-1001", "270", TradeSide.BUY);
        var time = Instant.parse("2026-01-01T00:00:00Z");
        var currency = Currency.getInstance("KRW");

        var newer = service.record(new Input("NEWER", listing, 132000, currency, time, 2));
        var earlier = service.record(new Input("EARLIER", listing, 135000, currency, time, 1));
        var repeated = service.record(new Input("NEWER", listing, 1, currency, time.plusSeconds(2), 10));

        assertEquals(newer, repeated);
        assertEquals(132000L, service.findById(newer.observationId()).orElseThrow().amount());
        assertEquals(earlier, service.findById(earlier.observationId()).orElseThrow());
        assertEquals(newer, service.current(listing).orElseThrow());
        assertEquals(earlier.observationId(), bus.takeNewestObservation());
        assertEquals(newer.observationId(), bus.takeObservation());
        assertThrows(NoSuchElementException.class, bus::takeObservation);
    }
}
