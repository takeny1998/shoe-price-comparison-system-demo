package demo.shoes.member.application;

import demo.shoes.member.application.port.RecipientRepository;
import demo.shoes.member.domain.RecipientTask;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MemberDeliveryServiceTest {
    @Test
    void oneRecipientsFailureCannotRollbackAnotherRecipientsDelivery() {
        var tasks = new HashMap<String, RecipientTask>();
        RecipientRepository repository = new RecipientRepository() {
            public Optional<RecipientTask> find(String publication, String recipient) {
                return Optional.ofNullable(tasks.get(publication + "@" + recipient));
            }
            public void save(RecipientTask task) {
                tasks.put(task.publicationId() + "@" + task.recipientId(), task);
            }
        };
        var service = new MemberDeliveryService(repository, List.of("A", "B"));
        service.onCandidatePublished("PUB-1");
        service.onCandidatePublished("PUB-1");
        assertEquals(2, tasks.size());

        assertEquals(RecipientTask.Status.PENDING, service.deliver("PUB-1", "A", true).status());
        assertEquals(RecipientTask.Status.SENT, service.deliver("PUB-1", "B", false).status());
        assertEquals(RecipientTask.Status.SENT, service.deliver("PUB-1", "A", false).status());
        assertEquals(1, service.find("PUB-1", "B").orElseThrow().attempts());
        assertEquals(2, service.find("PUB-1", "A").orElseThrow().attempts());
    }
}
