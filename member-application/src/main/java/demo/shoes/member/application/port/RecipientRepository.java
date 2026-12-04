package demo.shoes.member.application.port;

import demo.shoes.member.domain.RecipientTask;
import java.util.Optional;

public interface RecipientRepository {
    Optional<RecipientTask> find(String publicationId, String recipientId);
    void save(RecipientTask task);
}
