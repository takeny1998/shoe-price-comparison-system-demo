package demo.product.application.ports.output.repository;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface MemberOutboxRepository {
    Optional<Transmission<?>> findProfitResponse(UUID sagaId);

    void saveProfitResponse(ProfitResponse response);

    void queue(Transmission<?> transmission);
}
