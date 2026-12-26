package demo.market.application;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.mapper.ComparisonDataMapper;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.application.ports.output.repository.UpdateRepository;
import demo.market.domain.ComparisonDomainService;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.event.ComparisonEvent;
import demo.market.domain.event.ComparisonFailedEvent;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ComparisonMessageListenerImpl implements ComparisonMessageListener {
    private static final System.Logger LOGGER = System.getLogger(ComparisonMessageListenerImpl.class.getName());
    private final UpdateRepository updates;
    private final ItemRepository items;
    private final ComparisonRepository comparisons;
    private final ComparisonDomainService domain;
    private final ComparisonDataMapper mapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void compare(final ComparisonRequest request) {
        final Update update = updates.getById(request.updateId());
        final Set<ItemId> affected = new LinkedHashSet<>();
        affected.add(update.item().itemId());
        for (final ItemHistory history : update.histories()) {
            affected.add(history.itemId());
        }
        final List<ItemId> itemIds = List.copyOf(affected);
        final Comparison comparison = mapper.toComparison(update, itemIds);
        final ComparisonEvent event = domain.compare(comparison, items.findAllByItemIds(itemIds));
        if (event instanceof ComparisonFailedEvent) {
            LOGGER.log(System.Logger.Level.WARNING, "비교 초기화 실패: {0}", event.failureMessages());
            return;
        }
        comparisons.save(event.comparison());
    }
}
