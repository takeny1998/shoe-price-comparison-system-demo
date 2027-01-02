package demo.notification.application.ports.input.service;

import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import lombok.Builder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.util.Optional;

public interface NotificationApplicationService {
    @Builder
    record CalculationResponse(@NotNull Key requestKey, @NotNull Quote quote) {
        @AssertTrue(message = "요청과 견적에는 기회와 회원 식별자가 필요합니다.")
        public boolean isIdentified() {
            return (requestKey == null || identified(requestKey)) && (quote == null || identified(quote.key()));
        }

        private static boolean identified(Key key) {
            return key != null && key.opportunityId() != null && !key.opportunityId().isBlank()
                    && key.memberId() != null && !key.memberId().isBlank();
        }

        @AssertTrue(message = "순매입가는 음수일 수 없으며 거절한 견적에는 사유가 필요합니다.")
        public boolean isQuoteValid() {
            return switch (quote) {
                case null -> true;
                case Quote.Calculated result -> result.netCostWon() >= 0;
                case Quote.Rejected rejection -> rejection.reason() != null && !rejection.reason().isBlank();
            };
        }
    }

    Optional<Notification> evaluate(@NotNull @Valid CalculationResponse response);

    Optional<Notification> evaluateCurrent(@NotNull Key key, @NotNull PurchaseOffer offer);
}
