package demo.integration.messaging.inbound;

import demo.integration.application.ports.input.ApprovalResponseInputPort;
import demo.integration.application.ports.input.ContributionResponseInputPort;
import demo.integration.application.ports.input.IntegrationInputPort;
import demo.integration.application.ports.input.IntegrationInputPort.IntegrationView;
import demo.integration.messaging.mapper.IntegrationMessagingMapper;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.Reply;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.StartMessage;

public final class IntegrationInbound {
    private final IntegrationInputPort input;
    private final ContributionResponseInputPort contributions;
    private final ApprovalResponseInputPort approvals;
    private final IntegrationMessagingMapper mapper;

    public IntegrationInbound(IntegrationInputPort input, ContributionResponseInputPort contributions,
                              ApprovalResponseInputPort approvals, IntegrationMessagingMapper mapper) {
        this.input = input;
        this.contributions = contributions;
        this.approvals = approvals;
        this.mapper = mapper;
    }

    public IntegrationView start(StartMessage message) {
        return input.start(mapper.toCommand(message));
    }

    public void contributionResponse(Reply reply) {
        contributions.handle(mapper.toContributionResponse(reply));
    }

    public void approvalResponse(Reply reply) {
        approvals.handle(mapper.toApprovalResponse(reply));
    }
}
