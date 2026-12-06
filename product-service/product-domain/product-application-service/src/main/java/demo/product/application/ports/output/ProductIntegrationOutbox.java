package demo.product.application.ports.output;

import demo.product.application.ports.output.ProductPublicationOutbox.ApprovalResponse;
import demo.product.application.ports.output.ProductPublicationOutbox.IntegrationRequest;
import demo.product.application.ports.output.ProductPublicationOutbox.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface ProductIntegrationOutbox {
    void saveIntegrationRequest(IntegrationRequest request);

    Optional<Transmission> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(ApprovalResponse response);

    void queue(Transmission transmission);
}
