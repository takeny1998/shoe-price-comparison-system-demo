package demo.market.messaging.listener.memory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MarketMessages.CancellationRequest;
import demo.common.messaging.MarketMessages.UpdateRequest;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.messaging.exception.MarketMessagingException;
import demo.market.messaging.mapper.MarketMessagingDataMapper;
import demo.market.messaging.mapper.UpdateMessagingDataMapper;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

class UpdateRequestMemoryListenerTest {
    @Test
    void preservesCorrelationAndRejectsUnreadableDirection() {
        MarketMessageListener port = mock(MarketMessageListener.class);
        UpdateRequestMemoryListener listener =
                new UpdateRequestMemoryListener(port, new UpdateMessagingDataMapper());
        UUID id = UUID.randomUUID();
        UUID flow = UUID.randomUUID();
        UUID saga = UUID.randomUUID();
        CancellationRequest payload = new MarketMessages.CancellationRequest(id);
        assertThrows(
                MarketMessagingException.class,
                () ->
                        listener.cancel(
                                new MessageEnvelope<>(UUID.randomUUID(), flow, null, payload)));
        UpdateRequest bad =
                MarketMessages.UpdateRequest.builder()
                        .replacementId(id)
                        .productId(UUID.randomUUID())
                        .itemId(UUID.randomUUID())
                        .marketCode("시장")
                        .tradeType("UNKNOWN")
                        .price(BigDecimal.ONE)
                        .revision(3)
                        .collectedAt(Instant.EPOCH)
                        .validUntil(Instant.EPOCH.plusSeconds(5))
                        .build();
        assertThrows(
                MarketMessagingException.class,
                () -> listener.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, bad)));
        verifyNoInteractions(port);
        listener.cancel(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, payload));
        verify(port)
                .cancelUpdate(
                        MarketMessageListener.CancellationRequest.builder()
                                .flowId(flow)
                                .sagaId(saga)
                                .replacementId(new ReplacementId(id))
                                .build());
    }

    @Test
    void routesSaleAndConfirmationWithTheirOriginalKeysAndTimes() {
        MarketMessageListener port = mock(MarketMessageListener.class);
        UpdateRequestMemoryListener requests =
                new UpdateRequestMemoryListener(port, new UpdateMessagingDataMapper());
        UpdateConfirmMemoryListener confirmations =
                new UpdateConfirmMemoryListener(port, new MarketMessagingDataMapper());
        UUID flow = UUID.randomUUID();
        UUID saga = UUID.randomUUID();
        UUID replacement = UUID.randomUUID();
        UUID product = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        Instant collected = Instant.ofEpochSecond(123);
        Instant expiry = collected.plusSeconds(27);
        MarketMessages.UpdateRequest sale =
                MarketMessages.UpdateRequest.builder()
                        .replacementId(replacement)
                        .productId(product)
                        .itemId(item)
                        .marketCode("판매")
                        .tradeType("SELLING")
                        .price(BigDecimal.valueOf(12345))
                        .revision(7)
                        .collectedAt(collected)
                        .validUntil(expiry)
                        .build();
        MarketMessages.ConfirmRequest confirm = new MarketMessages.ConfirmRequest(replacement);

        assertThrows(
                MarketMessagingException.class,
                () ->
                        confirmations.receive(
                                new MessageEnvelope<>(UUID.randomUUID(), flow, null, confirm)));
        verifyNoInteractions(port);
        requests.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, sale));
        confirmations.receive(new MessageEnvelope<>(UUID.randomUUID(), flow, saga, confirm));

        verify(port)
                .createUpdate(
                        MarketMessageListener.UpdateRequest.builder()
                                .flowId(flow)
                                .sagaId(saga)
                                .replacementId(new ReplacementId(replacement))
                                .productId(new ProductId(product))
                                .revision(7)
                                .marketCode("판매")
                                .itemId(new ItemId(item))
                                .tradeType(TradeType.SELLING)
                                .price(BigDecimal.valueOf(12345))
                                .collectedAt(collected)
                                .validUntil(expiry)
                                .build());
        verify(port)
                .confirmUpdate(
                        MarketMessageListener.ConfirmRequest.builder()
                                .flowId(flow)
                                .sagaId(saga)
                                .replacementId(new ReplacementId(replacement))
                                .build());
        verifyNoMoreInteractions(port);
    }

    @Test
    void 구매_가격을_입력_포트로_보낼_때_소수점_둘째_자리까지_반올림한다() {
        MarketMessageListener port = mock(MarketMessageListener.class);
        UpdateRequestMemoryListener listener =
                new UpdateRequestMemoryListener(port, new UpdateMessagingDataMapper());
        UpdateRequest request =
                UpdateRequest.builder()
                        .replacementId(UUID.randomUUID())
                        .productId(UUID.randomUUID())
                        .itemId(UUID.randomUUID())
                        .marketCode("구매")
                        .tradeType("BUYING")
                        .revision(1)
                        .price(new BigDecimal("10.005"))
                        .collectedAt(Instant.EPOCH)
                        .validUntil(Instant.EPOCH.plusSeconds(60))
                        .build();

        listener.receive(
                new MessageEnvelope<>(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), request));

        verify(port)
                .createUpdate(
                        argThat(
                                message ->
                                        message.tradeType() == TradeType.BUYING
                                                && message.price()
                                                        .equals(new BigDecimal("10.01"))));
    }
}
