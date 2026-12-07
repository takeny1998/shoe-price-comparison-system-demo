package demo.member.messaging.message;

import java.util.UUID;
import lombok.Builder;

@Builder
public record OpportunityReceiptMessage(UUID messageId, UUID flowId, UUID sagaId, UUID memberId,
                                        UUID profitId, UUID notificationId, String status) {}
