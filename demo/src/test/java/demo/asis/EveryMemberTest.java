package demo.asis;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.Member;
import demo.notification.domain.valueobject.PurchaseOffer;

import org.junit.jupiter.api.Test;

import java.util.List;

class EveryMemberTest {
    private static final List<Member> MEMBERS = List.of(member("A", 5_000), member("B", 0));

    @Test
    void 남는_회원이_없어도_모두_계산한다() {
        assertEquals(List.of(0L, 0L), profits(new PurchaseOffer(120_000, List.of())));
    }

    @Test
    void 회원이_쓸_수_있는_할인만_반영한다() {
        assertEquals(List.of(5_000L, 0L), profits(new PurchaseOffer(120_000, List.of(5_000L, 16_000L))));
    }

    private static List<Long> profits(PurchaseOffer offer) {
        return EveryMember.calculate(offer, 120_000, MEMBERS).stream()
                .map(EveryMember.Calculation::profitWon).toList();
    }

    private static Member member(String id, long discount) {
        return Member.builder().id(id).subscribed(true).discountWon(discount).minimumProfitWon(5_000)
                .deliveryAvailable(true).build();
    }
}
