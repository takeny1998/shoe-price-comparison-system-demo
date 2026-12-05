package demo.integration.domain.event;

import demo.integration.domain.entity.Integration;

import java.time.Instant;

public record IntegrationCreatedEvent(Integration integration, Instant createdAt) {}
