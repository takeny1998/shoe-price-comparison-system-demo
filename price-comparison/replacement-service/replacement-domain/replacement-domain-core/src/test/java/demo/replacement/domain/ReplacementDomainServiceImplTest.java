package demo.replacement.domain;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReplacementDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Replacement replacement = Replacement.builder().productId(new ProductId(UUID.randomUUID()))
            .collectionId(new CollectionId(UUID.randomUUID())).revision(2).marketCode("시장")
            .tradeType(TradeType.SELLING).itemId(new ItemId(UUID.randomUUID())).price(new Money(BigDecimal.TEN))
            .collectedAt(now.minusSeconds(20)).validUntil(now.plusSeconds(20)).failureMessages(List.of()).build();
    private final ReplacementDomainServiceImpl domain = new ReplacementDomainServiceImpl(clock);

    @Test
    void doesNotReinitializeOrReopenAnApprovedReplacement() {
        assertInstanceOf(ReplacementCreatedEvent.class, domain.createReplacement(replacement));
        var id = replacement.replacementId();
        var failure = assertThrows(ReplacementDomainException.class, () -> domain.createReplacement(replacement));
        assertTrue(failure.getMessage().contains("초기화 전 교체 ID"));
        assertEquals(ReplacementStatus.PENDING, replacement.status());
        assertEquals(id, replacement.replacementId());
        assertThrows(ReplacementDomainException.class, () -> domain.approveReplacement(replacement));
        domain.updateReplacement(replacement);
        domain.approveReplacement(replacement);
        assertThrows(ReplacementDomainException.class, () -> domain.cancelReplacement(replacement, List.of()));
        assertEquals(ReplacementStatus.APPROVED, replacement.status());
    }

    @Test
    void preservesRejectionReasonsThroughCompensation() {
        domain.createReplacement(replacement);
        domain.updateReplacement(replacement);
        var reasons = List.of("요청한 수집이 현재 수집이 아닙니다.", "수집 식별 순서가 일치하지 않습니다.");
        domain.startReplacementCancellation(replacement, reasons);
        assertEquals(ReplacementStatus.CANCELLING, replacement.status());
        domain.cancelReplacement(replacement, List.of());
        assertEquals(ReplacementStatus.CANCELLED, replacement.status());
        assertEquals(reasons, replacement.failureMessages());
    }
}
