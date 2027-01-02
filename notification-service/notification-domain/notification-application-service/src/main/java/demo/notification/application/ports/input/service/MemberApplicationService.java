package demo.notification.application.ports.input.service;

import lombok.Builder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public interface MemberApplicationService {
    @Builder
    record Change(
            @NotBlank String memberId,

            boolean subscribed,

            long discountWon,

            @PositiveOrZero long minimumProfitWon,

            boolean deliveryAvailable) {}

    void update(@NotNull @Valid Change change);
}
