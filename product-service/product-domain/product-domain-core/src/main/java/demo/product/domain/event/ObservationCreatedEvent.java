package demo.product.domain.event;

import demo.product.domain.entity.Observation;
import java.time.Instant;

public record ObservationCreatedEvent(Observation observation, Instant createdAt) {}
