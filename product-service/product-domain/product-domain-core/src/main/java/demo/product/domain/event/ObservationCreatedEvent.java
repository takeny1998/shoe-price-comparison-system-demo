package demo.product.domain.event;

import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;

import java.time.Instant;

public record ObservationCreatedEvent(Product product, Observation observation, Instant createdAt) {}
