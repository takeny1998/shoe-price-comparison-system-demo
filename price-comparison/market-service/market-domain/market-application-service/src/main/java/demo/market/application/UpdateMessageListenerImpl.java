package demo.market.application;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.mapper.UpdateDataMapper;
import demo.market.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.MarketDomainService;
import demo.market.domain.UpdateDomainService;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.event.UpdateConfirmedEvent;
import demo.market.domain.event.UpdateEvent;
import demo.market.domain.event.UpdateFailedEvent;
import demo.market.domain.exception.MarketNotFoundException;
import demo.market.domain.valueobject.UpdateId;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class UpdateMessageListenerImpl implements MarketMessageListener {
    private final UpdateRepository updates;
    private final ItemRepository items;
    private final ReplacementOutboxHelper responses;
    private final UpdateDomainService domain;
    private final MarketDomainService marketDomain;
    private final ProfitRepository profits;
    private final Validator validator;
    private final UpdateDataMapper mapper;

    @Override
    @Transactional
    public void createUpdate(final UpdateRequest request) {
        final Set<ConstraintViolation<UpdateRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        if (responses.replayResponse(request.sagaId(), false)) {
            return;
        }
        final Update update = mapper.toUpdate(request);
        final UpdateEvent event = domain.createUpdate(update, items.findAllByProductId(request.productId()));
        if (event instanceof UpdateFailedEvent failed) {
            if (failed.updateId() != null) {
                updates.save(event.update());
            }
        } else {
            updates.save(event.update());
            items.saveAll(event.changedItems());
        }
        responses.saveResponseOutboxMessage(request.flowId(), request.sagaId(), mapper.toResponsePayload(event), event.createdAt());
    }

    @Override
    @Transactional
    public void cancelUpdate(final CancellationRequest request) {
        if (responses.replayResponse(request.sagaId(), true)) {
            return;
        }
        final Update update = updates.findByReplacementId(request.replacementId()).orElseThrow(
                () -> new MarketNotFoundException("변경을 찾을 수 없습니다. 교체 ID=" + request.replacementId()));
        final List<UpdateId> predecessorIds = new ArrayList<>();
        for (final ItemHistory history : update.histories()) {
            if (history.active() && !predecessorIds.contains(history.previousUpdateId())) {
                predecessorIds.add(history.previousUpdateId());
            }
        }
        final Map<UpdateId, UpdateStatus> statuses = updates.findStatusesByIds(predecessorIds);
        final UpdateEvent event = domain.cancelUpdate(update, items.findAllByProductId(update.productId()), statuses);
        items.saveAll(event.changedItems());
        updates.save(event.update());
        responses.saveResponseOutboxMessage(request.flowId(), request.sagaId(), mapper.toResponsePayload(event), event.createdAt());
    }

    @Override
    @Transactional
    public void confirmUpdate(final ConfirmRequest request) {
        final Update update = updates.findByReplacementId(request.replacementId()).orElseThrow(
                () -> new MarketNotFoundException("변경을 찾을 수 없습니다. 교체 ID=" + request.replacementId()));
        final UpdateConfirmedEvent event = domain.confirmUpdate(update);
        if (event == null) {
            return;
        }
        final Set<ItemId> affected = new LinkedHashSet<>();
        affected.add(update.item().itemId());
        for (final ItemHistory history : update.histories()) {
            affected.add(history.itemId());
        }
        profits.saveProfits(marketDomain.releaseProfits(items.findAllByItemIds(List.copyOf(affected)), event.createdAt()));
        updates.save(event.update());
    }
}
