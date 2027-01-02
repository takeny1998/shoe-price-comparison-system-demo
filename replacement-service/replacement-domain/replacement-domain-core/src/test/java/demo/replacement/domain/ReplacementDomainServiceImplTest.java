package demo.replacement.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.event.ReplacementCreatedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;
import java.util.UUID;

class ReplacementDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Replacement replacement = newReplacement();
    private final ReplacementDomainServiceImpl domain = new ReplacementDomainServiceImpl(clock);

    private Replacement newReplacement() {
        return Replacement.builder()
                .productId(new ProductId(UUID.randomUUID()))
                .collectionId(new CollectionId(UUID.randomUUID()))
                .revision(2)
                .marketCode("시장")
                .tradeType(TradeType.SELLING)
                .itemId(new ItemId(UUID.randomUUID()))
                .price(new Money(BigDecimal.TEN))
                .period(new PriceValidityPeriod(now.minusSeconds(20), now.plusSeconds(20)))
                .failureMessages(List.of())
                .build();
    }

    private void checkTransition(
            ReplacementStatus from,
            ReplacementStatus to,
            Executable action,
            ReplacementStatus... allowed) {
        domain.createReplacement(replacement);
        if (from != ReplacementStatus.PENDING) {
            domain.recordPriceApplied(replacement);
        }
        if (from == ReplacementStatus.APPROVED) {
            domain.approveReplacement(replacement);
        }
        if (from == ReplacementStatus.CANCELLING || from == ReplacementStatus.CANCELLED) {
            domain.startReplacementCancellation(replacement, List.of("최초 거절"));
        }
        if (from == ReplacementStatus.CANCELLED) {
            domain.cancelReplacement(replacement, List.of());
        }

        assertEquals(from, replacement.status());
        List<String> before = replacement.failureMessages();
        if (List.of(allowed).contains(from)) {
            assertDoesNotThrow(action);
            assertEquals(to, replacement.status());
        } else {
            assertThrows(ReplacementDomainException.class, action);
            assertEquals(from, replacement.status());
            assertEquals(before, replacement.failureMessages());
        }
    }

    @Nested
    class CreateReplacement {
        @Test
        void INV_4_재초기화하거나_승인을_번복할_수_없다() {
            assertInstanceOf(ReplacementCreatedEvent.class, domain.createReplacement(replacement));
            ReplacementId id = replacement.replacementId();
            ReplacementDomainException failure =
                    assertThrows(
                            ReplacementDomainException.class,
                            () -> domain.createReplacement(replacement));
            assertTrue(failure.getMessage().contains("초기화 전 교체 ID"));
            assertEquals(ReplacementStatus.PENDING, replacement.status());
            assertEquals(id, replacement.replacementId());
            assertThrows(
                    ReplacementDomainException.class, () -> domain.approveReplacement(replacement));
            domain.recordPriceApplied(replacement);
            domain.approveReplacement(replacement);
            assertThrows(
                    ReplacementDomainException.class,
                    () -> domain.cancelReplacement(replacement, List.of()));
            assertEquals(ReplacementStatus.APPROVED, replacement.status());
        }
    }

    @Nested
    class CancelReplacement {
        @Test
        void INV_5_보상_후에도_승인_거절_사유를_보존한다() {
            domain.createReplacement(replacement);
            domain.recordPriceApplied(replacement);
            List<String> reasons = List.of("요청한 수집보다 새로운 결과가 있습니다.", "수집 식별 순서가 일치하지 않습니다.");
            domain.startReplacementCancellation(replacement, reasons);
            assertEquals(ReplacementStatus.CANCELLING, replacement.status());
            domain.cancelReplacement(replacement, List.of());
            assertEquals(ReplacementStatus.CANCELLED, replacement.status());
            assertEquals(reasons, replacement.failureMessages());
        }

        @ParameterizedTest
        @EnumSource(ReplacementStatus.class)
        void INV_4_시장_실패나_보상_중에만_취소를_마친다(ReplacementStatus from) {
            List<String> reasons = from == ReplacementStatus.PENDING ? List.of("시장 거절") : List.of();
            checkTransition(
                    from,
                    ReplacementStatus.CANCELLED,
                    () -> domain.cancelReplacement(replacement, reasons),
                    ReplacementStatus.PENDING,
                    ReplacementStatus.CANCELLING);
        }
    }

    @Nested
    class RecordPriceApplied {
        @ParameterizedTest
        @EnumSource(ReplacementStatus.class)
        void INV_4_대기_중에만_시장_반영을_기록한다(ReplacementStatus from) {
            checkTransition(
                    from,
                    ReplacementStatus.UPDATED,
                    () -> domain.recordPriceApplied(replacement),
                    ReplacementStatus.PENDING);
        }
    }

    @Nested
    class ApproveReplacement {
        @ParameterizedTest
        @EnumSource(ReplacementStatus.class)
        void INV_4_반영한_가격만_승인한다(ReplacementStatus from) {
            checkTransition(
                    from,
                    ReplacementStatus.APPROVED,
                    () -> domain.approveReplacement(replacement),
                    ReplacementStatus.UPDATED);
        }

        @Test
        void INV_4_응답을_섞어도_종료한_교체의_번호와_결과와_사유를_보존한다() {
            Random random = new Random(35);
            for (int round = 0; round < 100; round++) {
                Replacement target = newReplacement();
                domain.createReplacement(target);
                ReplacementId original = target.replacementId();
                List<String> reasons = List.of();
                ReplacementStatus expected = ReplacementStatus.APPROVED;
                if (random.nextBoolean()) {
                    domain.recordPriceApplied(target);
                    if (random.nextBoolean()) {
                        domain.approveReplacement(target);
                    } else {
                        reasons = List.of("승인 거절");
                        domain.startReplacementCancellation(target, reasons);
                        assertEquals(reasons, target.failureMessages());
                        domain.cancelReplacement(target, List.of());
                        expected = ReplacementStatus.CANCELLED;
                    }
                } else {
                    reasons = List.of("시장 거절");
                    domain.cancelReplacement(target, reasons);
                    expected = ReplacementStatus.CANCELLED;
                }

                List<Executable> replies =
                        List.of(
                                () -> domain.recordPriceApplied(target),
                                () -> domain.approveReplacement(target),
                                () -> domain.startReplacementCancellation(target, List.of("늦은 거절")),
                                () -> domain.cancelReplacement(target, List.of()));
                for (int step = 0; step < 30; step++) {
                    Executable reply = replies.get(random.nextInt(replies.size()));
                    assertThrows(ReplacementDomainException.class, reply);
                    assertEquals(original, target.replacementId());
                    assertEquals(expected, target.status());
                    assertEquals(reasons, target.failureMessages());
                }
            }
        }
    }

    @Nested
    class StartReplacementCancellation {
        @ParameterizedTest
        @EnumSource(ReplacementStatus.class)
        void INV_4_반영한_가격만_보상을_시작한다(ReplacementStatus from) {
            checkTransition(
                    from,
                    ReplacementStatus.CANCELLING,
                    () -> domain.startReplacementCancellation(replacement, List.of("승인 거절")),
                    ReplacementStatus.UPDATED);
        }
    }
}
