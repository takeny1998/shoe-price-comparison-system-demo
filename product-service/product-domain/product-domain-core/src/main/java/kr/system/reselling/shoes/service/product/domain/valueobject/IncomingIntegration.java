package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import lombok.Builder;

import java.time.Instant;

@Builder
public record IncomingIntegration(
        @NonNull IntegrationId integrationId,
        long revision,
        @NonNull Instant integrationCreatedAt
) { }
