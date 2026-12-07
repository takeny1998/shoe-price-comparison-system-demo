package demo.member.application.outbox.model.opportunity;

import demo.common.domain.valueobject.MemberId;
import demo.member.domain.valueobject.NotificationStatus;
import java.util.UUID;
import lombok.Builder;

@Builder
public record OpportunityPayload(UUID profitId, MemberId memberId, UUID notificationId, NotificationStatus status) {}
