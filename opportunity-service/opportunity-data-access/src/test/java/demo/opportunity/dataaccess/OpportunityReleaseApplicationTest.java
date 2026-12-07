package demo.opportunity.dataaccess;

import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.MessageEnvelope;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.mapper.ProfitDataMapper;
import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ReleaseRequest;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ProfitRepositoryImpl;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper;
import demo.opportunity.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.NotificationOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import demo.opportunity.messaging.publisher.memory.ProfitNotificationMemoryPublisher;
import demo.outbox.OutboxStatus;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpportunityReleaseApplicationTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    private static final Instant NOW = Instant.parse("2026-12-05T04:00:00Z");
    private final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());

    @Test
    void eachFailureBeforeTheStateSwapLeavesReleaseProfitAndNoticeAbsent() {
        for (final boolean beforeMapping : List.of(true, false)) {
            final AtomicBoolean fail = new AtomicBoolean(false);
            final Runnable check = () -> {
                if (fail.get()) {
                    throw new IllegalStateException("확정 전 실패");
                }
            };
            final Runnable pass = () -> {};
            final OpportunityMemoryTransaction transaction = new OpportunityMemoryTransaction(beforeMapping ? pass : check);
            final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(transaction, new ContributionDataAccessMapper());
            final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(transaction, new OpportunityDataAccessMapper());
            final IntegrationOutboxRepositoryImpl contributionResponses = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
            final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(transaction, beforeMapping ? check : pass, new ProfitDataAccessMapper());
            final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(transaction, new NotificationOutboxDataAccessMapper());
            final ContributionMessageListenerImpl listener = listener(contributions, opportunities, contributionResponses, profitRepository, profitNotices, transaction);
            final ReleaseRequest request = seed(listener);
            final ProfitApplicationService query = new ProfitApplicationService(profitRepository, new ProfitDataMapper());
            fail.set(true);

            assertTrue(query.find(new ProfitQuery(entry)).isEmpty());
            assertThrows(IllegalStateException.class, () -> listener.releaseProfits(request));
            assertTrue(contributions.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isEmpty());
            assertTrue(query.find(new ProfitQuery(entry)).isEmpty());
            assertTrue(profitNotices.findNoticesByOutboxStatus(OutboxStatus.STARTED).isEmpty());

            fail.set(false);
            listener.releaseProfits(request);
            listener.releaseProfits(request);
            assertTrue(contributions.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isPresent());
            assertEquals(1, query.find(new ProfitQuery(entry)).size());
            assertEquals(1, profitNotices.findNoticesByOutboxStatus(OutboxStatus.STARTED).size());
        }
    }

    @Test
    void transportFailureKeepsReleasedStateAndRetriesTheSameNotice() {
        final OpportunityMemoryTransaction transaction = new OpportunityMemoryTransaction();
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(transaction, new ContributionDataAccessMapper());
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(transaction, new OpportunityDataAccessMapper());
        final IntegrationOutboxRepositoryImpl contributionResponses = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(transaction, new ProfitDataAccessMapper());
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(transaction, new NotificationOutboxDataAccessMapper());
        final ContributionMessageListenerImpl listener = listener(contributions, opportunities, contributionResponses, profitRepository, profitNotices, transaction);
        final ReleaseRequest request = seed(listener);
        listener.releaseProfits(request);
        final MemoryTransactionManager manager = new MemoryTransactionManager(transaction);
        final TransactionTemplate boundary = new TransactionTemplate(manager);
        boundary.executeWithoutResult(status -> contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED)
                .forEach(response -> contributionResponses.updateResponseStatus(response, OutboxStatus.COMPLETED)));
        final UUID noticeId = profitNotices.findNoticesByOutboxStatus(OutboxStatus.STARTED).getFirst().messageId();
        final NotificationOutboxScheduler failed = publisher(manager, profitNotices, message -> {
            throw new IllegalStateException("전달 실패");
        });
        failed.processOutboxMessage();
        final NotificationOutboxMessage failedNotice = profitNotices.findNoticesByOutboxStatus(OutboxStatus.FAILED).getFirst();
        assertEquals(noticeId, failedNotice.messageId());
        assertTrue(profitNotices.findNoticesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        assertTrue(contributions.findByIntegrationId(request.integrationId()).orElseThrow().releasedAt().isPresent());
        assertEquals(1, new ProfitApplicationService(profitRepository, new ProfitDataMapper()).find(new ProfitQuery(entry)).size());

        final List<MessageEnvelope<?>> published = new ArrayList<>();
        final NotificationOutboxScheduler recovery = publisher(manager, profitNotices, published::add);
        recovery.processOutboxMessage();
        assertTrue(published.isEmpty());
        boundary.executeWithoutResult(status -> profitNotices.saveNotice(failedNotice));
        recovery.processOutboxMessage();
        assertEquals(noticeId, published.getFirst().messageId());
        assertTrue(profitNotices.findNoticesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
    }

    private ContributionMessageListenerImpl listener(final ContributionRepositoryImpl contributions, final OpportunityRepositoryImpl opportunities,
            final IntegrationOutboxRepositoryImpl contributionResponses, final ProfitRepositoryImpl profitRepository,
            final NotificationOutboxRepositoryImpl profitNotices, final OpportunityMemoryTransaction transaction) {
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(
                contributions, opportunities, new IntegrationOutboxHelper(contributionResponses), domain,
                profitRepository, new NotificationOutboxHelper(profitNotices), VALIDATION.getValidator(),
                new ContributionDataMapper(), new ProfitDataMapper());
        return transactional(listener, ContributionMessageListenerImpl.class, new MemoryTransactionManager(transaction));
    }

    private ReleaseRequest seed(final ContributionMessageListenerImpl listener) {
        final ContributionRequest buy = contribution(false, "BUY-A", 10);
        final ContributionRequest sell = contribution(true, "SELL-B", 15);
        listener.createContribution(buy);
        listener.createContribution(sell);
        return new ReleaseRequest(sell.flowId(), sell.sagaId(), sell.integrationId());
    }

    private ContributionRequest contribution(final boolean selling, final String market, final long price) {
        final Money money = new Money(BigDecimal.valueOf(price));
        return new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1,
                new ProductMarketId(market, "001"), entry, selling ? money : null, selling ? null : money,
                NOW.minusSeconds(30), NOW.minusSeconds(10), NOW.plusSeconds(90));
    }

    private NotificationOutboxScheduler publisher(final MemoryTransactionManager manager, final NotificationOutboxRepositoryImpl notices,
                                                 final Consumer<MessageEnvelope<?>> transport) {
        return new NotificationOutboxScheduler(transactional(new NotificationOutboxHelper(notices), NotificationOutboxHelper.class, manager), new ProfitNotificationMemoryPublisher(transport, new OpportunityMessagingDataMapper()));
    }

    private static <T> T transactional(final T target, final Class<T> type, final MemoryTransactionManager manager) {
        final ProxyFactory proxy = new ProxyFactory(target);
        proxy.setProxyTargetClass(true);
        proxy.addAdvisor(TransactionAdvisors.forTypes(manager, type));
        return type.cast(proxy.getProxy());
    }
}
