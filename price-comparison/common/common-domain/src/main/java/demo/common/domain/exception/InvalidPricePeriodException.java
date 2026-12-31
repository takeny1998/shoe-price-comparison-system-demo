package demo.common.domain.exception;

public final class InvalidPricePeriodException extends DomainException {
    public InvalidPricePeriodException() {
        super("유효 시각은 수집 시각보다 늦어야 합니다.");
    }
}
