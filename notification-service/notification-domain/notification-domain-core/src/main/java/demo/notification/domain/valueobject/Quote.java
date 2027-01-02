package demo.notification.domain.valueobject;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.exception.NotificationDomainException;

import lombok.Builder;

public sealed interface Quote {
    QuoteRequest.Key key();

    NotificationDecision decideFor(QuoteRequest.Basis basis, Member current);

    @Builder
    record Calculated(QuoteRequest.Key key, long netCostWon, long profitWon) implements Quote {
        @Override
        public NotificationDecision decideFor(final QuoteRequest.Basis basis, final Member current) {
            if (basis.appliedDiscountWon() < 0 || basis.baseWon() - netCostWon != basis.appliedDiscountWon()
                    || basis.sellingWon() - netCostWon != profitWon) {
                throw new NotificationDomainException("견적 금액이 산정 기준가와 적용 할인에 맞지 않습니다.");
            }

            return current.decideNotification(profitWon);
        }
    }

    @Builder
    record Rejected(QuoteRequest.Key key, String reason) implements Quote {
        @Override
        public NotificationDecision decideFor(final QuoteRequest.Basis basis, final Member current) {
            return NotificationDecision.QUOTE_REJECTED;
        }
    }
}
