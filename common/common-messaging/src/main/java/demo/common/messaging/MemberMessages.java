package demo.common.messaging;

import demo.common.messaging.OpportunityMessages.ProfitNotice;
import java.util.UUID;

public final class MemberMessages {
    private MemberMessages() {}

    public record NotificationCandidate(UUID memberId, ProfitNotice profit) {}
}
