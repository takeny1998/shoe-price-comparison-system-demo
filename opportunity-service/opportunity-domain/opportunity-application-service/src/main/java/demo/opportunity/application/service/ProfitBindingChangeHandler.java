package demo.opportunity.application.service;

import demo.opportunity.application.ports.input.ProfitBindingChangeListener;
import demo.opportunity.application.ports.output.repository.ReleasedProfitIndexPort;

public final class ProfitBindingChangeHandler implements ProfitBindingChangeListener {
    private final ReleasedProfitIndexPort index;

    public ProfitBindingChangeHandler(ReleasedProfitIndexPort index) {
        this.index = index;
    }

    @Override
    public void invalidateBinding(BindingChange binding) {
        index.removeCurrentByBinding(binding.text(), binding.eventId());
    }
}
