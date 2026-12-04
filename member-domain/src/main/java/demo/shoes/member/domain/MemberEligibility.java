package demo.shoes.member.domain;

/** Member owns eligibility. Missing quotes are not the same as normal rejection. */
public final class MemberEligibility {
    private MemberEligibility() {}
    public enum Status { ELIGIBLE, BELOW_THRESHOLD, CALCULATION_FAILED }

    public static Status decide(long requiredDifference, Long quotedDifference) {
        if (quotedDifference == null) return Status.CALCULATION_FAILED;
        return quotedDifference >= requiredDifference ? Status.ELIGIBLE : Status.BELOW_THRESHOLD;
    }
}
