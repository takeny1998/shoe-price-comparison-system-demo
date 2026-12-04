package demo.shoes.product.application;

import demo.shoes.product.application.port.ObservationInput;
import demo.shoes.product.application.port.ObservationRepository;
import demo.shoes.product.application.port.PublicationRequestPublisher;
import demo.shoes.product.domain.Observation;
import demo.shoes.product.domain.Observation.Listing;

import java.util.Optional;

public final class ObservationService implements ObservationInput {
    private final ObservationRepository observations;
    private final PublicationRequestPublisher requests;

    public ObservationService(ObservationRepository observations, PublicationRequestPublisher requests) {
        this.observations = observations;
        this.requests = requests;
    }

    @Override
    public Recorded record(Input input) {
        var observation = new Observation(input.eventId(), input.listing(), input.amount(), input.currency(),
                input.observedAt(), input.sourceSequence());
        var existing = observations.findById(observation.id());
        if (existing.isPresent()) {
            return toRecorded(existing.get());
        }

        var current = observations.current(input.listing());
        observations.append(observation, current.map(observation::follows).orElse(true));
        requests.observationRecorded(observation.id());
        return toRecorded(observation);
    }

    @Override
    public ObservationInput.Authority reinterpret(String observationId, String resolvedIdentity) {
        observations.findById(observationId).orElseThrow(() ->
                new IllegalArgumentException("등록되지 않은 관측입니다."));
        var interpreted = observations.interpretation(observationId).reinterpret(resolvedIdentity);
        observations.updateInterpretation(observationId, interpreted);
        return new ObservationInput.Authority(observationId, interpreted.revision());
    }

    @Override
    public ObservationInput.Authority authority(String observationId) {
        observations.findById(observationId).orElseThrow(() ->
                new IllegalArgumentException("등록되지 않은 관측입니다."));
        return new ObservationInput.Authority(observationId,
                observations.interpretation(observationId).revision());
    }

    @Override
    public ObservationInput.ApprovalDecision approve(String observationId, long revision) {
        var observed = observations.findById(observationId);
        if (observed.isEmpty() || observations.current(observed.get().listing())
                .filter(current -> observationId.equals(current.id())).isEmpty()) {
            return ObservationInput.ApprovalDecision.STALE_OBSERVATION;
        }
        return observations.interpretation(observationId).revision() == revision
                ? ObservationInput.ApprovalDecision.APPROVED
                : ObservationInput.ApprovalDecision.STALE_REVISION;
    }

    @Override
    public Optional<Recorded> findById(String observationId) {
        return observations.findById(observationId).map(ObservationService::toRecorded);
    }

    @Override
    public Optional<Recorded> current(Listing listing) {
        return observations.current(listing).map(ObservationService::toRecorded);
    }

    private static Recorded toRecorded(Observation observation) {
        return new Recorded(observation.id(), observation.eventId(), observation.listing(), observation.amount(),
                observation.currency(), observation.observedAt(), observation.sourceSequence());
    }
}
