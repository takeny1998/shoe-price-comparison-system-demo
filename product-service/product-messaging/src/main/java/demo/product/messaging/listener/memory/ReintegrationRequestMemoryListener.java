package demo.product.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.messaging.mapper.ReintegrationRequestMessagingDataMapper;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReintegrationRequestMemoryListener {
    private final ProductMessageListener listener;
    private final ReintegrationRequestMessagingDataMapper mapper = new ReintegrationRequestMessagingDataMapper();

    public void receive(final MessageEnvelope<ProductMessages.CatalogInterpretation> message) {
        listener.onReintegrationRequest(mapper.toReintegrationRequest(message));
    }
}
