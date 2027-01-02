package demo.asis;

import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.entity.Member;
import demo.notification.domain.valueobject.PurchaseOffer;

import java.util.Collection;
import java.util.List;

/** 상품을 먼저 고르지 않고, 가격이 바뀔 때마다 회원을 모두 계산한다. */
public final class EveryMember {
    public record Calculation(String memberId, long profitWon, NotificationDecision decision) {}

    private EveryMember() {}

    public static List<Calculation> calculate(
            final PurchaseOffer offer, final long sellingWon, final Collection<Member> members) {
        return members.stream().map(member -> calculate(offer, sellingWon, member)).toList();
    }

    private static Calculation calculate(final PurchaseOffer offer, final long sellingWon, final Member member) {
        final long netCost = offer.baseWon() - offer.bestDiscountWithin(member.discountWon());
        final long profit = sellingWon - netCost;
        return new Calculation(member.id(), profit, member.decideNotification(profit));
    }
}
