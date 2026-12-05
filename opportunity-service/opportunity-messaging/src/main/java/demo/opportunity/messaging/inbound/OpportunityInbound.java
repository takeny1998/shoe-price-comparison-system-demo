package demo.opportunity.messaging.inbound;

import demo.opportunity.application.ports.input.OpportunityInputPort;
import demo.opportunity.application.ports.input.OpportunityInputPort.ReleaseResult;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.BindingChanged;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.ContributionMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.RoundMessage;

public final class OpportunityInbound {
    private final OpportunityInputPort input;
    private final OpportunityMessagingMapper mapper;

    public OpportunityInbound(OpportunityInputPort input, OpportunityMessagingMapper mapper) {
        this.input = input;
        this.mapper = mapper;
    }

    public void contribute(ContributionMessage message) {
        input.contribute(mapper.toCommand(message));
    }

    public void cancel(RoundMessage message) {
        input.cancel(mapper.toCommand(message));
    }

    public ReleaseResult release(RoundMessage message) {
        return input.release(mapper.toCommand(message));
    }

    public void bindingChanged(BindingChanged message) {
        input.invalidateBinding(mapper.toCommand(message));
    }
}
