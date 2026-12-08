package demo.product.dataaccess.entity;

import demo.product.application.outbox.model.member.MemberOutboxMessage;
import java.util.UUID;
import lombok.Builder;

@Builder
public record MemberOutboxEntity(
        UUID messageId,
        UUID flowId,
        UUID sagaId,
        String type,
        MemberOutboxMessage.ProfitResponse payload) {}
