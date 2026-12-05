package demo.catalog.messaging.inbound;

import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.messaging.mapper.CatalogMessagingMapper;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Register;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Transfer;

public final class CatalogInbound {
    private final CatalogApplicationService input;
    private final CatalogMessagingMapper mapper;

    public CatalogInbound(CatalogApplicationService input, CatalogMessagingMapper mapper) {
        this.input = input;
        this.mapper = mapper;
    }

    public BindingView register(Register message) {
        return input.register(mapper.toCommand(message));
    }

    public BindingView transfer(Transfer message) {
        return input.transfer(mapper.toCommand(message));
    }
}
