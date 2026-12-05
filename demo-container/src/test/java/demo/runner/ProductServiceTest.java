package demo.runner;

import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.service.ProductApplicationServiceImpl;
import demo.product.application.service.ProductMessageListenerImpl;
import demo.product.messaging.mapper.ProductMessagingMapper.QuoteRequest;
import demo.product.dataaccess.adapter.MemoryProductRepository;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.domain.service.ProductDomainServiceImpl;
import demo.product.messaging.inbound.ProductInbound;
import demo.product.messaging.mapper.ProductMessagingMapper;
import demo.product.messaging.mapper.ProductMessagingMapper.ApprovalRequest;
import demo.product.messaging.mapper.ProductMessagingMapper.BindingChanged;
import demo.product.messaging.mapper.ProductMessagingMapper.Collection;
import demo.product.messaging.mapper.ProductMessagingMapper.IntegrationStart;
import demo.product.messaging.outbound.ProductOutbound;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProductServiceTest {
    private final Instant epoch = Instant.EPOCH;
    private final MemoryProductRepository repository = new MemoryProductRepository(new ProductDataAccessMapper());
    private final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.fixed(epoch, ZoneOffset.UTC));
    private final ProductApplicationMapper mapper = new ProductApplicationMapper();
    private final ProductApplicationService service = new ProductApplicationServiceImpl(repository, repository, repository,
            text -> Optional.empty(), domain, mapper);
    private final ProductInbound inbound = new ProductInbound(service,
            new ProductMessageListenerImpl(repository, repository, repository, domain, mapper), new ProductMessagingMapper());
    private final ProductOutbound outbound = new ProductOutbound(repository, new ProductMessagingMapper());

    @Test
    void preservesFirstFactAndAdvancesRevisionOnlyForEffectiveInterpretation() {
        var key = UUID.randomUUID();
        var first = inbound.observe(observation(key, "A", 100, true, 0));
        assertEquals(first, inbound.observe(observation(key, "A", 110, true, 2)));
        assertThrows(IllegalArgumentException.class, () -> inbound.observe(new Collection(UUID.randomUUID(),
                "시장", "A", "SELL", "A", BigDecimal.valueOf(120), true, epoch.plusSeconds(5),
                epoch.plusSeconds(60))));
        assertEquals(first, service.current("시장", "A").orElseThrow());
        assertEquals(1, first.revision());
        assertNull(first.entryId());
        assertFalse(outbound.publishStart(payload -> fail("미식별 관측에서 시작 요청이 나왔습니다. " + payload)));
        var x = UUID.randomUUID();
        var y = UUID.randomUUID();
        var moveToX = new BindingChanged(UUID.randomUUID(), x, "A");
        inbound.bindingChanged(moveToX);
        assertEquals(2, service.interpretation(first.observationId()).orElseThrow().revision());
        inbound.bindingChanged(new BindingChanged(UUID.randomUUID(), x, "A"));
        assertEquals(2, service.current("시장", "A").orElseThrow().revision());
        inbound.bindingChanged(new BindingChanged(UUID.randomUUID(), y, "A"));
        inbound.bindingChanged(moveToX);
        var latest = service.current("시장", "A").orElseThrow();
        assertEquals(3, latest.revision());
        assertEquals(y, latest.entryId());
        assertEquals(first.price(), latest.price());
        assertEquals(first.observedAt(), latest.observedAt());
        assertEquals(first.validUntil(), latest.validUntil());
        assertEquals(first.createdAt(), latest.createdAt());

        var soldOut = inbound.observe(observation(UUID.randomUUID(), "B", 100, false, 0));
        inbound.bindingChanged(new BindingChanged(UUID.randomUUID(), x, "B"));
        var inactive = service.current("시장", "B").orElseThrow();
        assertEquals(soldOut.revision(), inactive.revision());
        assertEquals(x, inactive.entryId());

        var starts = new ArrayList<IntegrationStart>();
        while (outbound.publishStart(starts::add)) {
            // 시작 의무를 발행 순서대로 수집한다.
        }
        assertEquals(List.of(2L, 3L), starts.stream().map(IntegrationStart::revision).toList());
        assertTrue(starts.stream().allMatch(start -> start.observationId().equals(first.observationId())));
    }

    @Test
    void approvesIdentityAndRevisionIndependentlyAndReusesStoredResult() {
        var older = inbound.observe(observation(UUID.randomUUID(), "A", 100, true, 0));
        var current = inbound.observe(observation(UUID.randomUUID(), "A", 101, true, 2));
        var late = inbound.observe(observation(UUID.randomUUID(), "A", 99, true, 1));
        inbound.observe(observation(UUID.randomUUID(), "A", 110, true, 2));
        inbound.bindingChanged(new BindingChanged(UUID.randomUUID(), UUID.randomUUID(), "A"));
        assertEquals(current.observationId(), service.current("시장", "A").orElseThrow().observationId());
        assertEquals(List.of("STALE_ID"), inbound.approve(approval(older.observationId(), 1)).reasons());
        assertEquals(List.of("STALE_ID"), inbound.approve(approval(late.observationId(), 1)).reasons());
        assertEquals(List.of("STALE_REVISION"), inbound.approve(approval(current.observationId(), 1)).reasons());
        assertEquals(List.of("STALE_ID", "STALE_REVISION"), inbound.approve(approval(older.observationId(), 2)).reasons());
        assertEquals(List.of("STALE_ID"), inbound.approve(approval(UUID.randomUUID(), 1)).reasons());
        var request = approval(current.observationId(), 2);
        var approved = inbound.approve(request);
        assertEquals("APPROVED", approved.status());
        assertTrue(approved.reasons().isEmpty());
        assertNotEquals(request.integrationId(), approved.acceptanceId());
        assertEquals(approved, inbound.approve(request));
        var replies = new ArrayList<UUID>();
        while (outbound.publishApproval(reply -> replies.add(reply.integrationId()))) {
            // 같은 승인 요청을 재전달해도 발행 의무는 하나다.
        }
        assertEquals(6, replies.size());
        assertEquals(1, replies.stream().filter(request.integrationId()::equals).count());
    }

    @Test
    void reusesQuoteResultsWithoutCreatingAnotherResponseAfterDelivery() {
        var profitId = UUID.randomUUID();
        var memberId = UUID.randomUUID();
        var message = new QuoteRequest(profitId, memberId, 1, BigDecimal.valueOf(100_000), BigDecimal.valueOf(110_000));
        var first = inbound.quote(message);
        assertEquals(first, inbound.quote(message));
        assertTrue(outbound.publishQuote(result -> {
            assertEquals(profitId, result.profitId());
            assertEquals(memberId, result.memberId());
            assertEquals(first.amount(), result.amount());
        }));
        assertEquals(first, inbound.quote(message));
        assertFalse(outbound.publishQuote(result -> fail("처리한 견적이 다시 발행됐습니다. " + result)));
    }

    private Collection observation(UUID eventId, String listing, int price, boolean inStock, long seconds) {
        return new Collection(eventId, "시장", listing, "BUY", listing, BigDecimal.valueOf(price), inStock,
                epoch.plusSeconds(seconds), epoch.plusSeconds(60));
    }

    private ApprovalRequest approval(UUID observationId, long revision) {
        return new ApprovalRequest(UUID.randomUUID(), UUID.randomUUID(), "시장", "A", observationId, revision, epoch);
    }
}
