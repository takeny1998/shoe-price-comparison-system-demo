package demo.product.application.ports.output;

import demo.product.application.ports.output.ProductPublicationOutbox.ProfitResponse;
import demo.product.application.ports.output.ProductPublicationOutbox.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface ProductMemberOutbox {
    Optional<Transmission> findProfitResponse(UUID sagaId);

    void saveProfitResponse(ProfitResponse response);

    void queue(Transmission transmission);
}
