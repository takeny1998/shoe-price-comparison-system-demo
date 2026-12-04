package kr.system.reselling.shoes.service.catalog.application;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;

public record BindingDecisionRequest(
        @NotNull @NonNull ResolutionStatus status) {

    @JsonIgnore
    @AssertTrue(message = "status must be RESOLVED or UNRESOLVED")
    public boolean isValidStatus() {
        return status == null
                || status == ResolutionStatus.RESOLVED
                || status == ResolutionStatus.UNRESOLVED;
    }
}
