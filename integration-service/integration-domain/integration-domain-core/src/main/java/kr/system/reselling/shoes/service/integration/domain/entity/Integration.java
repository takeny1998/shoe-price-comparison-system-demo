package kr.system.reselling.shoes.service.integration.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.*;

@Getter
@SuperBuilder
public class Integration extends AggregateRoot<IntegrationId> {

    private @NonNull TrackingId trackingId;

    private @NonNull ObservationId observationId;

    private long revision;

    private @NonNull ProductMarketId marketId;

    private @NonNull TradeType tradeType;

    private List<IntegrationLine> lines;

    private @NonNull Instant validUntil;

    private @NonNull Instant observedAt;

    private @Nullable IntegrationStatus status;

    private @Nullable Instant createdAt;

    private @Nullable List<String> failureMessages;

    public void bindLines(final @NonNull List<IntegrationLine> lines) {
        this.lines = List.copyOf(lines);
    }

    public void initialize(final @NonNull Instant createdAt) {
        setId(new IntegrationId(UUID.randomUUID()));
        this.status = IntegrationStatus.PENDING;
        this.createdAt = createdAt;
        this.failureMessages = new ArrayList<>();
        getLines().forEach(IntegrationLine::initialize);
    }

    public void approve() { transition(IntegrationStatus.APPROVED); }
    public void contribute() { transition(IntegrationStatus.CONTRIBUTED); }

    public void initCancellation(final @NonNull List<String> failureMessages) {
        transition(IntegrationStatus.CANCELLING);
        updateFailureMessages(failureMessages);
    }

    public void cancel(final @NonNull List<String> failureMessages) {
        transition(IntegrationStatus.CANCELLED);
        updateFailureMessages(failureMessages);
    }

    public List<IntegrationLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public List<String> getFailureMessages() {
        return Collections.unmodifiableList(failureMessages);
    }

    private void transition(final @NonNull IntegrationStatus next) {
        status = next;
    }

    private void updateFailureMessages(final @NonNull List<String> failureMessages) {
        final List<String> updated = new ArrayList<>(this.failureMessages);
        updated.addAll(failureMessages.stream()
                .filter(message -> !message.isBlank())
                .toList());
        this.failureMessages = updated;
    }

}
