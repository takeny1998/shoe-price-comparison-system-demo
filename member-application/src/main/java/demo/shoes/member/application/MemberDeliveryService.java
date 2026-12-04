package demo.shoes.member.application;

import demo.shoes.member.application.port.MemberInput;
import demo.shoes.member.application.port.MemberQuotes;
import demo.shoes.member.application.port.RecipientRepository;
import demo.shoes.member.domain.MemberEligibility;
import demo.shoes.member.domain.RecipientTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class MemberDeliveryService implements MemberInput {
    private final RecipientRepository tasks;
    private final List<String> recipientIds;
    private final MemberQuotes quotes;
    private final Map<String, Long> thresholds;
    private final Map<String, MemberEligibility.Status> decisions = new HashMap<>();

    /** Legacy fixture remains to preserve the verified delivery-isolation contract. */
    public MemberDeliveryService(RecipientRepository tasks, List<String> recipientIds) {
        this(tasks, recipientIds, (candidate, recipient) -> new MemberQuotes.Quote(true, 6000L), Map.of());
    }

    public MemberDeliveryService(RecipientRepository tasks, List<String> recipientIds,
                                 MemberQuotes quotes, Map<String, Long> thresholds) {
        this.tasks = tasks;
        this.recipientIds = List.copyOf(recipientIds);
        this.quotes = quotes;
        this.thresholds = Map.copyOf(thresholds);
    }

    @Override
    public void onCandidatePublished(String publicationId) {
        for (String recipient : recipientIds) {
            var decisionKey = publicationId + "@" + recipient;
            if (decisions.containsKey(decisionKey)) continue;
            var result = quotes.request(publicationId, recipient);
            var decision = MemberEligibility.decide(thresholds.getOrDefault(recipient, 0L),
                    result.successful() ? result.difference() : null);
            decisions.put(decisionKey, decision);
            if (decision == MemberEligibility.Status.ELIGIBLE && tasks.find(publicationId, recipient).isEmpty()) {
                tasks.save(RecipientTask.pending(publicationId, recipient));
            }
        }
    }

    @Override
    public Optional<MemberEligibility.Status> decision(String publicationId, String recipientId) {
        return Optional.ofNullable(decisions.get(publicationId + "@" + recipientId));
    }

    @Override
    public RecipientTask deliver(String publicationId, String recipientId, boolean simulateFailure) {
        var current = tasks.find(publicationId, recipientId)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 합성 수신 작업"));
        var updated = current.attempt(!simulateFailure);
        tasks.save(updated);
        return updated;
    }

    @Override
    public Optional<RecipientTask> find(String publicationId, String recipientId) {
        return tasks.find(publicationId, recipientId);
    }
}
