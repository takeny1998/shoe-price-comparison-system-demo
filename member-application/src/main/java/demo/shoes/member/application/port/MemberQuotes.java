package demo.shoes.member.application.port;

public interface MemberQuotes {
    record Quote(boolean successful, long difference) {}
    Quote request(String publicationId, String recipientId);
}
