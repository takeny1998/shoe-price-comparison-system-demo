package kr.system.reselling.shoes.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMethodTest {

    @Test
    void paymentMethodIdentityUsesOriginalCategoryAndProviderNames() {
        final PaymentMethod samsungCard = new PaymentMethod("토스페이", "삼성카드");
        final PaymentMethod samsungCreditCard = new PaymentMethod("토스페이", "삼성 신용카드");

        assertThat(samsungCard.covers(samsungCreditCard)).isFalse();
    }

    @Test
    void nullProviderScopeCoversAnyProviderUnderTheCategory() {
        assertThat(new PaymentMethod("무신사페이", null)
                .covers(new PaymentMethod("무신사페이", "무신사 삼성카드")))
                .isTrue();
    }

    @Test
    void doesNotCoverDifferentCategory() {
        final PaymentMethod musinsaPay = new PaymentMethod("무신사페이", null);

        assertThat(musinsaPay.covers(new PaymentMethod("토스페이", null))).isFalse();
    }

    @Test
    void compatibleScopesIntersectToTheMoreSpecificProvider() {
        final PaymentMethod broad = new PaymentMethod("카카오페이", null);
        final PaymentMethod specific = new PaymentMethod("카카오페이", "페이머니");

        assertThat(broad.isCompatibleWith(specific)).isTrue();
        assertThat(specific.isCompatibleWith(broad)).isTrue();
        assertThat(broad.intersection(specific)).contains(specific);
        assertThat(specific.covers(specific)).isTrue();
        assertThat(specific.covers(broad)).isFalse();
        assertThat(new PaymentMethod("무신사페이", "무신사 삼성카드")
                .covers(new PaymentMethod("무신사페이", null)))
                .isFalse();
    }

    @Test
    void incompatibleProviderNamesHaveNoIntersection() {
        final PaymentMethod samsung = new PaymentMethod("토스페이", "삼성카드");
        final PaymentMethod hyundai = new PaymentMethod("토스페이", "현대카드");

        assertThat(samsung.isCompatibleWith(hyundai)).isFalse();
        assertThat(samsung.intersection(hyundai)).isEmpty();
        assertThat(new PaymentMethod("무신사페이", null)
                .isCompatibleWith(new PaymentMethod("토스페이", null))).isFalse();
    }
}
