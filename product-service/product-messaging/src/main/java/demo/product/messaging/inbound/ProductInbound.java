package demo.product.messaging.inbound;

import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.model.ApprovalResult;
import demo.product.application.model.ObservationView;
import demo.product.application.model.QuoteResult;
import demo.product.messaging.mapper.ProductMessagingMapper;
import demo.product.messaging.mapper.ProductMessagingMapper.ApprovalRequest;
import demo.product.messaging.mapper.ProductMessagingMapper.BindingChanged;
import demo.product.messaging.mapper.ProductMessagingMapper.Collection;
import demo.product.messaging.mapper.ProductMessagingMapper.QuoteRequest;

public final class ProductInbound {
    private final ProductApplicationService products;
    private final ProductMessageListener messages;
    private final ProductMessagingMapper mapper;

    public ProductInbound(ProductApplicationService products, ProductMessageListener messages, ProductMessagingMapper mapper) {
        this.products = products;
        this.messages = messages;
        this.mapper = mapper;
    }

    public ObservationView observe(Collection message) {
        return products.observe(mapper.toCommand(message));
    }

    public void bindingChanged(BindingChanged message) {
        messages.reinterpret(mapper.toCommand(message));
    }

    public ApprovalResult approve(ApprovalRequest message) {
        return messages.approve(mapper.toCommand(message));
    }

    public QuoteResult quote(QuoteRequest message) {
        return messages.quote(mapper.toCommand(message));
    }
}
