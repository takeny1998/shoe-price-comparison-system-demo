package demo.product.application.helper;

import demo.product.application.exception.QuoteReferenceMismatchException;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductProfitCalculationRequestHelper {
    private final ObservationRepository observations;
    private final ProductDomainService domain;
    private final MemberOutboxRepository outbox;
    private final ProductTransaction transaction;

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
            final Optional<Transmission> previous = outbox.findProfitResponse(request.sagaId());
            if (previous.isPresent()) {
                outbox.queue(previous.get());
                return;
            }
            if (buying.isEmpty() || selling.isEmpty()) {
                outbox.saveProfitResponse(new ProfitResponse(request.flowId(), request.sagaId(), request.profitId(),
                        request.memberId(), ProfitCalculationStatus.FAILED, Optional.empty(), List.of("견적 근거가 되는 관측을 찾을 수 없습니다.")));
                return;
            }
            final Money profit = domain.calculateProfit(
                    buying.get().observedPrice(), selling.get().observedPrice(), grade);
            outbox.saveProfitResponse(new ProfitResponse(request.flowId(), request.sagaId(), request.profitId(),
                    request.memberId(), ProfitCalculationStatus.COMPLETED, Optional.of(profit), List.of()));
        });
    }
}
