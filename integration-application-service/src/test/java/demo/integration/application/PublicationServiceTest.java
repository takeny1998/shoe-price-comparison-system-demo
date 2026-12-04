package demo.integration.application;

import demo.integration.domain.PublicationRound;
import demo.integration.domain.PublicationRound.Input;
import demo.integration.domain.PublicationRound.Stage;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static demo.integration.domain.PublicationRound.Side.BUY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PublicationServiceTest {
    private final Map<String, PublicationRound> rounds = new HashMap<>();
    private final List<PublicationService.Request> requests = new ArrayList<>();
    private final PublicationService service = new PublicationService(new PublicationService.Store() {
        public Optional<PublicationRound> find(String id) { return Optional.ofNullable(rounds.get(id)); }
        public void commit(PublicationRound round, Optional<PublicationService.Request> request) {
            rounds.put(round.input().roundId(), round);
            request.ifPresent(requests::add);
        }
    });

    @Test
    void onlyExpectedResponseForTheRoundCanScheduleTheNextRequest() {
        start("A");
        start("B");
        service.onApproval("B", true);
        service.onContribution("과거", true);
        assertEquals(Stage.STARTED, rounds.get("B").stage());
        assertEquals(2, requests.size());

        service.onContribution("A", true);
        service.onContribution("A", true);
        service.onApproval("A", false);
        service.onApproval("A", true);
        service.onRelease("A");
        assertInstanceOf(PublicationService.CheckApproval.class, requests.get(2));
        assertInstanceOf(PublicationService.Compensate.class, requests.get(3));
        assertEquals(Stage.COMPENSATING, rounds.get("A").stage());
        service.onCompensation("A");
        service.onCompensation("A");
        assertEquals(Stage.CANCELLED, rounds.get("A").stage());

        service.onContribution("B", true);
        service.onApproval("B", true);
        service.onRelease("B");
        service.onApproval("B", false);
        assertInstanceOf(PublicationService.Release.class, requests.get(5));
        assertEquals(Stage.RELEASED, rounds.get("B").stage());
        assertEquals(6, requests.size());
    }

    private void start(String round) {
        service.start(new Input(round, "구매", "별빛/270", 1, "A", 2, BUY, 100,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(10)));
    }
}
