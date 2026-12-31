package demo.personal.application.ports.input;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import lombok.Builder;

public interface MemberSettings {
    @Builder
    record Change(
            @NotBlank String memberId,

            boolean subscribed,

            long discountWon,

            @PositiveOrZero long minimumProfitWon,

            boolean deliveryAvailable) {}

    void update(@NotNull @Valid Change change);
}
