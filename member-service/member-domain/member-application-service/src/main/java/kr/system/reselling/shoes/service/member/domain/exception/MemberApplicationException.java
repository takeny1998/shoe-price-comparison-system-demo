package kr.system.reselling.shoes.service.member.domain.exception;

import org.jspecify.annotations.NonNull;

public class MemberApplicationException extends RuntimeException {

    public MemberApplicationException(final @NonNull String message) {
        super(message);
    }

    public MemberApplicationException(final @NonNull String message, final @NonNull Throwable cause) {
        super(message, cause);
    }
}
