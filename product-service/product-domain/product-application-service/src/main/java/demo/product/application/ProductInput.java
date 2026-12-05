package demo.product.application;

import demo.product.domain.Observation;
import demo.product.domain.Observation.Identity;
import demo.product.domain.Observation.Raw;
import demo.product.domain.Observation.Rejection;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

public interface ProductInput {
    record ApprovalCheck(String listing, String eventId, long revision) {}
    record QuoteRequest(String candidateId, String memberId, String condition) {}

    Observation record(Raw raw);
    Observation reinterpret(String listing, Identity identity);
    Optional<Identity> contributionIdentity(Observation observation);
    Set<Rejection> approve(ApprovalCheck check);
    OptionalInt quote(QuoteRequest request);
}
