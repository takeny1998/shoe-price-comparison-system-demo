package demo.common.domain.valueobject;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public enum MembershipGrade {
    LEVEL_0(0),
    LEVEL_1(1),
    LEVEL_2(2);

    private final int level;

    public static MembershipGrade fromLevel(final int level) {
        return switch (level) {
            case 0 -> LEVEL_0;
            case 1 -> LEVEL_1;
            case 2 -> LEVEL_2;
            default -> throw new IllegalArgumentException("지원하지 않는 회원 등급입니다.");
        };
    }
}
