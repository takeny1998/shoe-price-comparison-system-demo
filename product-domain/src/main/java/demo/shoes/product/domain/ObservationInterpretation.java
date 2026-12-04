package demo.shoes.product.domain;

import java.util.Objects;

/** 관측 사실과 별개인 통합 식별 해석. */
public record ObservationInterpretation(String identity, long revision) {
    public ObservationInterpretation {
        if (revision < 1) throw new IllegalArgumentException("해석 Revision은 양수여야 합니다.");
    }

    public static ObservationInterpretation initial() {
        return new ObservationInterpretation(null, 1);
    }

    public ObservationInterpretation reinterpret(String nextIdentity) {
        return Objects.equals(identity, nextIdentity)
                ? this : new ObservationInterpretation(nextIdentity, revision + 1);
    }
}
