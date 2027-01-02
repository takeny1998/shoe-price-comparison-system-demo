package demo.collection.application;

import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.application.ports.output.repository.ReplacementApprovalRepository;
import demo.collection.domain.CollectionDomainService;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.entity.ReplacementApproval;
import demo.collection.domain.event.ReplacementApprovalEvent;
import demo.collection.domain.exception.CollectionNotFoundException;
import demo.common.domain.valueobject.ReplacementApprovalStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class CollectionMessageListenerImpl implements CollectionMessageListener {
    private final ProductRepository products;

    private final CollectionRepository collections;

    private final ReplacementApprovalRepository approvals;

    private final CollectionDomainService domain;

    private final ReplacementOutboxHelper outbox;

    private final CollectionDataMapper mapper;

    private final Clock clock;

    @Override
    @Transactional
    public void approveReplacement(final ApprovalRequest request) {
        if (outbox.replayApprovalResponse(request.sagaId(), false)) {
            return;
        }

        final Optional<Collection> requested = collections.findById(request.collectionId());
        if (requested.isEmpty()) {
            outbox.saveResponseOutboxMessage(
                    mapper.toApprovalResponse(
                            request,
                            ReplacementApprovalStatus.FAILED,
                            false,
                            List.of("수집을 찾을 수 없습니다.")),
                    request.flowId(),
                    request.sagaId(),
                    clock.instant());
            return;
        }

        final Collection collection = requested.get();
        final Product product =
                products.findById(collection.productId())
                        .orElseThrow(
                                () ->
                                        new CollectionNotFoundException(
                                                "수집의 상품을 찾을 수 없습니다. ID=" + collection.productId()));
        final ReplacementApprovalEvent event =
                domain.approveReplacement(
                        product, collection, request.replacementId(), request.revision());
        approvals.save(event.approval());
        outbox.saveResponseOutboxMessage(mapper.toApprovalResponse(request, event.approval().status(), false,
                event.failureMessages()), request.flowId(), request.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void cancelReplacement(final ApprovalRequest request) {
        if (outbox.replayApprovalResponse(request.sagaId(), true)) {
            return;
        }

        final ReplacementApproval approval = approvals.findById(request.replacementId())
                .orElseThrow(() -> new CollectionNotFoundException(
                        "교체 승인 기록을 찾을 수 없습니다. ID=" + request.replacementId()));

        final ReplacementApprovalEvent event = domain.cancelReplacement(
                approval, request.collectionId(), request.revision());

        approvals.save(event.approval());
        outbox.saveResponseOutboxMessage(mapper.toApprovalResponse(request, event.approval().status(), true,
                event.failureMessages()), request.flowId(), request.sagaId(), event.createdAt());
    }
}
