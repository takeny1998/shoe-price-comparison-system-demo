package kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class OpportunityPayload {

    @JsonProperty
    private @NonNull UUID profitId;

    @JsonProperty
    private @Nullable UUID notificationId;

    @JsonProperty
    private @NonNull Instant acceptedAt;
}
