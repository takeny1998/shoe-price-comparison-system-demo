package demo.market.application;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.market.application.mapper.ComparisonDataMapper;
import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.ComparisonDomainServiceImpl;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateItem;
import demo.outbox.OutboxStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class ComparisonMessageListenerImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(long revision, int price) {
        return Update.builder().productId(product).replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision).marketCode("구매").collectedAt(now.minusSeconds(10)).validUntil(now.plusSeconds(60))
                .item(new UpdateItem(itemId, TradeType.BUYING, new Money(BigDecimal.valueOf(price))))
                .histories(List.of()).failureMessages(List.of()).build();
    }

    @Test
    void recordsEmptyComparisonOnceAndSkipsTerminalStates() {
        var change = change(1, 100);
        service.createUpdate(change, List.of());
        service.confirmUpdate(change);
        var id = change.updateId();
        var updates = mock(UpdateRepository.class);
        var items = mock(ItemRepository.class);
        var results = mock(ComparisonRepository.class);
        var outbox = mock(ComparisonOutboxRepository.class);
        var message = new ComparisonOutboxMessage(id, OutboxStatus.STARTED);
        when(outbox.findById(id)).thenReturn(Optional.of(message),
                Optional.of(message.withOutboxStatus(OutboxStatus.COMPLETED)),
                Optional.of(message.withOutboxStatus(OutboxStatus.FAILED)));
        when(updates.getById(id)).thenReturn(change);
        var listener = new ComparisonMessageListenerImpl(updates, items, results,
                new ComparisonDomainServiceImpl(clock), new ComparisonDataMapper(), new ComparisonOutboxHelper(outbox));
        var request = new ComparisonMessageListener.ComparisonRequest(id);
        listener.compare(request);
        listener.compare(request);
        listener.compare(request);
        verify(items).findAllByItemIds(List.of(itemId));
        verify(results).save(argThat(c -> c.updateId().equals(id) && c.profits().isEmpty()));
        verify(outbox).save(message.withOutboxStatus(OutboxStatus.COMPLETED));
        verifyNoMoreInteractions(results);
    }
}
