package demo;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.messaging.MemoryMessageBus;
import demo.market.application.ports.input.ProfitPublication;
import demo.market.domain.valueobject.ProfitId;
import demo.notification.application.ports.input.service.*;
import demo.notification.application.ports.input.service.QuoteRequestHandler.Submission;
import demo.notification.container.NotificationConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

class ProfitRelayTest {
    @Test
    void INV_13_접수_직후_완료_표시가_실패해도_동일한_회원에게_한_번만_계산한다() {
        try (AnnotationConfigApplicationContext context =
                NotificationConfiguration.start(System.out, false, new MemoryMessageBus())) {
            context.getBean(MemberSettings.class)
                    .update(
                            MemberSettings.Change.builder()
                                    .memberId("A")
                                    .subscribed(true)
                                    .discountWon(3000)
                                    .deliveryAvailable(true)
                                    .build());
            ProfitId id = new ProfitId(UUID.randomUUID());
            ProfitPublication market =
                    new ProfitPublication() {
                        private int attempts;

                        public List<Candidate> pending() {
                            return attempts < 2
                                    ? List.of(
                                            new Candidate(
                                                    id,
                                                    BigDecimal.valueOf(91000),
                                                    BigDecimal.valueOf(140000)))
                                    : List.of();
                        }

                        public void acknowledge(ProfitId accepted) {
                            assertEquals(id, accepted);
                            if (++attempts == 1) throw new IllegalStateException("완료 기록 중단");
                        }
                    };
            ProfitRelay relay = new ProfitRelay(market, context.getBean(QuoteRequestHandler.class));
            assertThrows(IllegalStateException.class, relay::publishPending);
            Submission replay = relay.publishPending().getFirst();
            assertEquals(id.value().toString(), replay.opportunity().id());
            assertTrue(replay.requests().isEmpty());
            assertTrue(relay.publishPending().isEmpty());
            assertEquals(1, context.getBean(PendingQuotes.class).processPending().size());
            assertEquals(1, context.getBean(PendingDeliveries.class).deliverPending().size());
        }
    }
}
