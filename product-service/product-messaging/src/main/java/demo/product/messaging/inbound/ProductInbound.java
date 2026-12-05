package demo.product.messaging.inbound;

import demo.product.application.ports.input.ProductInputPort;
import demo.product.application.ports.input.ProductInputPort.ApprovalView;
import demo.product.application.ports.input.ProductInputPort.ObservationView;
import demo.product.application.ports.input.ProductInputPort.QuoteView;
import demo.product.messaging.mapper.ProductMessagingMapper;
import demo.product.messaging.mapper.ProductMessagingMapper.ApprovalRequest;
import demo.product.messaging.mapper.ProductMessagingMapper.BindingChanged;
import demo.product.messaging.mapper.ProductMessagingMapper.Collection;
import demo.product.messaging.mapper.ProductMessagingMapper.QuoteRequest;

public final class ProductInbound {
    private final ProductInputPort input;
    private final ProductMessagingMapper mapper;

    public ProductInbound(ProductInputPort input, ProductMessagingMapper mapper) {
        this.input = input;
        this.mapper = mapper;
    }

    public ObservationView observe(Collection message) {
        return input.observe(mapper.toCommand(message));
    }

    public void bindingChanged(BindingChanged message) {
        input.reinterpret(mapper.toCommand(message));
    }

    public ApprovalView approve(ApprovalRequest message) {
        return input.approve(mapper.toCommand(message));
    }

    public QuoteView quote(QuoteRequest message) {
        return input.quote(mapper.toCommand(message));
    }
}
