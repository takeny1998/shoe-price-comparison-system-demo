package demo.product.application;

import demo.common.domain.Money;
import demo.product.application.ports.input.ProductMessageListener.ProfitCalculationRequest;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductOutbox;
import demo.product.application.ports.output.ProductOutbox.ProfitResponse;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import java.util.List;
import java.util.Optional;

public final class ProductProfitCalculationRequestHelper {
    private final ObservationRepository observations;
    private final ProductDomainService domain;
    private final ProductOutbox outbox;

    public ProductProfitCalculationRequestHelper(final ObservationRepository observations,
                                                final ProductDomainService domain, final ProductOutbox outbox) {
        this.observations = observations;
        this.domain = domain;
        this.outbox = outbox;
    }

    public void calculateProfit(final ProfitCalculationRequest request) {
        final var previous = outbox.findProfitResponse(request.sagaId());
        if (previous.isPresent()) {
            outbox.queue(previous.get());
            return;
        }
        final Optional<Observation> buying = observations.findById(request.buyingObservationId())
                .filter(observation -> observation.productId().equals(request.buyingProductId())
                        && observation.observedPrice().equals(request.buyingPrice()));
        final Optional<Observation> selling = observations.findById(request.sellingObservationId())
                .filter(observation -> observation.productId().equals(request.sellingProductId())
                        && observation.observedPrice().equals(request.sellingPrice()));
        if (buying.isEmpty() || selling.isEmpty()) {
            outbox.saveProfitResponse(new ProfitResponse(request.flowId(), request.sagaId(), request.profitId(),
                    request.memberId(), null, List.of("견적 근거가 되는 관측을 찾을 수 없습니다.")));
            return;
        }
        final Money profit = domain.calculateProfit(
                buying.get().observedPrice(), selling.get().observedPrice(), request.grade());
        outbox.saveProfitResponse(new ProfitResponse(request.flowId(), request.sagaId(), request.profitId(),
                request.memberId(), profit, List.of()));
    }
}
