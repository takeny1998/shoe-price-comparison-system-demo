package demo.member.application;

import java.util.OptionalInt;

public interface MemberInput {
    record Candidate(String id) {}
    record Key(String candidateId, String memberId) {}

    void onCandidate(Candidate candidate);
    void onQuote(Key key, OptionalInt quote);
    void onDelivery(Key key, int attempt, boolean delivered);
    void retry(Key key);
}
