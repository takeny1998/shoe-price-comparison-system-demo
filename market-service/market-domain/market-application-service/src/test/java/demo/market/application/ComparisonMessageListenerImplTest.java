package demo.market.application;

import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.market.application.mapper.ComparisonDataMapper;
import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener.ComparisonRequest;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.application.ports.output.repository.NotificationOutboxRepository;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.ComparisonDomainServiceImpl;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateId;
import demo.market.domain.valueobject.UpdateItem;
import demo.outbox.OutboxStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

class ComparisonMessageListenerImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(long revision, int price) {
        return Update.builder()
                .productId(product)
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision)
                .marketCode("구매")
                .period(new PriceValidityPeriod(now.minusSeconds(10), now.plusSeconds(60)))
                .item(
                        UpdateItem.builder()
                                .itemId(itemId)
                                .tradeType(TradeType.BUYING)
                                .price(new Money(BigDecimal.valueOf(price)))
                                .build())
                .histories(List.of())
                .failureMessages(List.of())
                .build();
    }

    @Test
    void recordsEmptyComparisonOnceAndSkipsTerminalStates() {
        Update change = change(1, 100);
        service.createUpdate(change, List.of());
        service.confirmUpdate(change);
        UpdateId id = change.updateId();
        UpdateRepository updates = mock(UpdateRepository.class);
        ItemRepository items = mock(ItemRepository.class);
        ComparisonRepository results = mock(ComparisonRepository.class);
        ComparisonOutboxRepository outbox = mock(ComparisonOutboxRepository.class);
        NotificationOutboxRepository notifications = mock(NotificationOutboxRepository.class);
        ComparisonOutboxMessage message =
                ComparisonOutboxMessage.builder()
                        .updateId(id)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build();
        when(outbox.findById(id)).thenReturn(Optional.of(message),
                Optional.of(message.withOutboxStatus(OutboxStatus.COMPLETED)),
                Optional.of(message.withOutboxStatus(OutboxStatus.FAILED)));
        when(updates.getById(id)).thenReturn(change);
        ComparisonMessageListenerImpl listener = new ComparisonMessageListenerImpl(updates, items, results,
                new ComparisonDomainServiceImpl(clock), new ComparisonDataMapper(), new ComparisonOutboxHelper(outbox),
                new NotificationOutboxHelper(notifications));
        ComparisonRequest request = new ComparisonMessageListener.ComparisonRequest(id);
        listener.compare(request);
        listener.compare(request);
        listener.compare(request);
        verify(items).findComparisonCandidates(List.of(itemId));
        verify(results).save(argThat(c -> c.updateId().equals(id) && c.profits().isEmpty()));
        verify(outbox).save(message.withOutboxStatus(OutboxStatus.COMPLETED));
        verifyNoMoreInteractions(results);
        verifyNoInteractions(notifications);
    }
}
