package demo.opportunity.messaging.outbound;

import demo.opportunity.application.ports.output.message.OpportunityOutbox;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.Candidate;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.ContributionResponse;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.CandidateMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.ContributionReply;

import java.util.Optional;
import java.util.function.Consumer;

public final class OpportunityOutbound {
    private final OpportunityOutbox outbox;
    private final OpportunityMessagingMapper mapper;

    public OpportunityOutbound(OpportunityOutbox outbox, OpportunityMessagingMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    public boolean publishResponse(Consumer<ContributionReply> receiver) {
        Optional<ContributionResponse> pending = outbox.nextResponse();
        if (pending.isEmpty()) {
            return false;
        }
        ContributionResponse payload = pending.get();
        receiver.accept(mapper.toMessage(payload));
        outbox.delivered(payload);
        return true;
    }

    public boolean publishCandidate(Consumer<CandidateMessage> receiver) {
        Optional<Candidate> pending = outbox.nextCandidate();
        if (pending.isEmpty()) {
            return false;
        }
        Candidate payload = pending.get();
        receiver.accept(mapper.toMessage(payload));
        outbox.delivered(payload);
        return true;
    }
}
