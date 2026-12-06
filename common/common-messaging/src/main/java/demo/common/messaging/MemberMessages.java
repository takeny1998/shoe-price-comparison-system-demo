package demo.common.messaging;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import demo.common.messaging.OpportunityMessages.ProfitNotice;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MemberMessages {

    public record NotificationCandidate(UUID memberId, ProfitNotice profit) {}
}
