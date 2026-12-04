package demo.shoes.member.application.port;

import demo.shoes.member.domain.RecipientTask;
import demo.shoes.member.domain.MemberEligibility.Status;
import java.util.Optional;

public interface MemberInput {
    void onCandidatePublished(String publicationId);
    Optional<Status> decision(String publicationId, String recipientId);
    RecipientTask deliver(String publicationId, String recipientId, boolean simulateFailure);
    Optional<RecipientTask> find(String publicationId, String recipientId);
}
