package demo.integration.domain.event;

import demo.integration.domain.entity.Integration;

import java.time.Instant;

public record IntegrationCancelledEvent(Integration integration, Instant createdAt) {}
