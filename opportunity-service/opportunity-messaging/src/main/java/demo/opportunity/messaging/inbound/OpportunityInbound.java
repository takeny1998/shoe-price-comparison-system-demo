package demo.opportunity.messaging.inbound;

import demo.opportunity.application.ports.input.OpportunityMessageListener;
import demo.opportunity.application.ports.input.ProfitBindingChangeListener;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ReleaseResult;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.BindingChanged;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.ContributionMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.RoundMessage;

public final class OpportunityInbound {
    private final OpportunityMessageListener input;
    private final ProfitBindingChangeListener bindingChanges;
    private final OpportunityMessagingMapper mapper;

    public OpportunityInbound(OpportunityMessageListener input, ProfitBindingChangeListener bindingChanges,
                              OpportunityMessagingMapper mapper) {
        this.input = input;
        this.bindingChanges = bindingChanges;
        this.mapper = mapper;
    }

    public void contribute(ContributionMessage message) {
        input.contribute(mapper.toCommand(message));
    }

    public void cancel(RoundMessage message) {
        input.cancel(mapper.toCommand(message));
    }

    public ReleaseResult release(RoundMessage message) {
        return input.releaseProfits(mapper.toCommand(message));
    }

    public void bindingChanged(BindingChanged message) {
        bindingChanges.invalidateBinding(mapper.toCommand(message));
    }
}
