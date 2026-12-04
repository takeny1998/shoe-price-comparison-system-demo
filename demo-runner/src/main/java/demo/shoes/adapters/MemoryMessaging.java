package demo.shoes.adapters;

import demo.shoes.product.application.port.PublicationRequestPublisher;
import demo.shoes.member.application.port.MemberInput;
import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.application.port.PublicationOutput.Delivery;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class MemoryMessaging implements PublicationRequestPublisher, Delivery {
    private final ArrayDeque<String> observations = new ArrayDeque<>();
    private final Set<String> accepted = new LinkedHashSet<>();
    private String loseAcknowledgmentFor;
    private final java.util.Optional<MemberInput> members;

    public MemoryMessaging() { this.members = Optional.empty(); }
    public MemoryMessaging(MemberInput members) { this.members = Optional.of(members); }

    @Override
    public void observationRecorded(String observationId) {
        observations.addLast(observationId);
    }

    public String takeObservation() {
        return observations.removeFirst();
    }

    public String takeNewestObservation() {
        return observations.removeLast();
    }

    public void loseNextAcknowledgmentFor(String messageId) {
        loseAcknowledgmentFor = messageId;
    }

    @Override
    public Optional<String> deliver(OutboxRecord message) {
        accepted.add(message.id());
        members.ifPresent(member -> member.onCandidatePublished(message.id()));
        if (message.id().equals(loseAcknowledgmentFor)) {
            loseAcknowledgmentFor = null;
            return Optional.of("모의 수신 확인 유실");
        }
        return Optional.empty();
    }

    public List<String> acceptedIds() {
        return List.copyOf(accepted);
    }
}
