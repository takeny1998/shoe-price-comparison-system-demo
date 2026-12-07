package demo.member.domain.exception;

import demo.common.domain.exception.DomainException;

public final class MemberDomainException extends DomainException {
    public MemberDomainException(final String message) {
        super(message);
    }
}
