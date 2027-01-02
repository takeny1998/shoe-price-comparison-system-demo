package demo.market.application;

import demo.market.application.mapper.ComparisonDataMapper;
import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.ComparisonDomainService;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Profit;
import demo.market.domain.entity.Update;
import demo.market.domain.event.ComparisonEvent;
import demo.market.domain.event.ComparisonFailedEvent;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Validated
@RequiredArgsConstructor
@Service
public class ComparisonMessageListenerImpl implements ComparisonMessageListener {
    private static final System.Logger LOGGER = System.getLogger(ComparisonMessageListenerImpl.class.getName());
    private final UpdateRepository updates;

    private final ItemRepository items;

    private final ComparisonRepository comparisons;

    private final ComparisonDomainService domain;

    private final ComparisonDataMapper mapper;

    private final ComparisonOutboxHelper outbox;

    private final NotificationOutboxHelper notificationOutbox;

    @Override
    @Transactional
    public void compare(final ComparisonRequest request) {
        final ComparisonOutboxMessage message = outbox.getComparisonOutboxMessageByUpdateId(request.updateId());
        if (message.outboxStatus() != OutboxStatus.STARTED) {
            return;
        }

        final Update update = updates.getById(request.updateId());
        final Comparison comparison = mapper.toComparison(update);

        final ComparisonEvent event = domain.compare(comparison, items.findComparisonCandidates(comparison.itemIds()));
        if (event instanceof ComparisonFailedEvent) {
            LOGGER.log(System.Logger.Level.ERROR, "비교 초기화 실패. 변경 ID={0}, 실패 사유={1}",
                    request.updateId(), event.failureMessages());
            outbox.updateOutboxStatus(message, OutboxStatus.FAILED);
            return;
        }

        comparisons.save(event.comparison());
        for (final Profit profit : event.comparison().profits()) {
            notificationOutbox.saveNotificationOutboxMessage(
                    mapper.toProfitFoundEventPayload(profit), event.createdAt());
        }

        outbox.updateOutboxStatus(message, OutboxStatus.COMPLETED);
    }
}
