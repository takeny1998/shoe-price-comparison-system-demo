package demo.member.domain.exception;

import demo.common.domain.exception.DomainException;

public class MemberNotFoundException extends DomainException {
    public MemberNotFoundException(final String message) {
        super(message);
    }

    public MemberNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
