package demo.member.messaging.exception;

import demo.common.messaging.exception.MessageContractException;

public class MemberMessagingException extends MessageContractException {
    public MemberMessagingException(final String message) {
        super(message);
    }

    public MemberMessagingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
