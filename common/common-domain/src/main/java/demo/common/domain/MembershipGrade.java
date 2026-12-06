package demo.common.domain;

public enum MembershipGrade {
    LEVEL_0(0),
    LEVEL_1(1),
    LEVEL_2(2);

    private final int level;

    MembershipGrade(final int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }

    public static MembershipGrade fromLevel(final int level) {
        return switch (level) {
            case 0 -> LEVEL_0;
            case 1 -> LEVEL_1;
            case 2 -> LEVEL_2;
            default -> throw new IllegalArgumentException("지원하지 않는 회원 등급입니다.");
        };
    }
}
