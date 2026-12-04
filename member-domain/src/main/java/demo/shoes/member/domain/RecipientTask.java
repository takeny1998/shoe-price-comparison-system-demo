package demo.shoes.member.domain;

/** 한 후보·한 수신자의 독립 처리 단위. 운영 회원 혜택/알림 정책은 포함하지 않는다. */
public record RecipientTask(String publicationId, String recipientId, Status status, int attempts) {
    public enum Status { PENDING, SENT }

    public static RecipientTask pending(String publicationId, String recipientId) {
        return new RecipientTask(publicationId, recipientId, Status.PENDING, 0);
    }

    public RecipientTask attempt(boolean delivered) {
        if (status == Status.SENT) return this;
        return new RecipientTask(publicationId, recipientId,
                delivered ? Status.SENT : Status.PENDING, attempts + 1);
    }
}
