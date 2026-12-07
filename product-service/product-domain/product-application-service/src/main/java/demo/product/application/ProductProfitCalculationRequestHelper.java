package demo.product.application;

import demo.common.domain.valueobject.MembershipGrade;
import demo.product.application.exception.QuoteReferenceMismatchException;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import demo.product.domain.event.ProfitCalculationEvent;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductProfitCalculationRequestHelper {
    private final ObservationRepository observations;
    private final ProductDomainService domain;
    private final MemberOutboxHelper outbox;
    private final ProductTransaction transaction;
    private final ProductDataMapper mapper = new ProductDataMapper();

    public void calculateProfit(final ProfitCalculationRequest request, final MembershipGrade grade) {
        transaction.execute(() -> {
            final Optional<Observation> buying = observations.findById(request.buyingObservationId());
            final Optional<Observation> selling = observations.findById(request.sellingObservationId());
            if (buying.filter(observation -> !observation.productId().equals(request.buyingProductId())
                    || !observation.observedPrice().equals(request.buyingPrice())).isPresent()
                    || selling.filter(observation -> !observation.productId().equals(request.sellingProductId())
                    || !observation.observedPrice().equals(request.sellingPrice())).isPresent()) {
                throw new QuoteReferenceMismatchException("견적 상품 또는 가격이 관측 사실과 일치하지 않습니다. 견적 ID=" + request.profitId());
            }
            if (outbox.replayProfitResponse(request.sagaId())) {
                return;
            }
            final ProfitCalculationEvent calculation = domain.calculateProfit(
                    buying.map(Observation::observedPrice), selling.map(Observation::observedPrice), grade);
            outbox.saveResponseOutboxMessage(mapper.toProfitResponse(request, calculation));
        });
    }
}
