package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;

import java.util.List;
import java.time.Instant;

public record IntegrationFailedEvent(IntegrationApproval approval, List<String> failureMessages, Instant createdAt) implements IntegrationApprovalEvent {}
