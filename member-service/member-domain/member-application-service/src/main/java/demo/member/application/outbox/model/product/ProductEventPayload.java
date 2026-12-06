package demo.member.application.outbox.model.product;

import demo.common.domain.valueobject.MembershipGrade;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;

public record ProductEventPayload(CreationRequest candidate, MembershipGrade grade) {}
