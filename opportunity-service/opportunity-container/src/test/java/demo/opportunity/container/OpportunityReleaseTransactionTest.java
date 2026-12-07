package demo.opportunity.container;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.common.messaging.OpportunityMessages.ProfitNotice;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ReleaseRequest;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.outbox.OutboxStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.spy;

final class OpportunityReleaseTransactionTest {
    private static final Instant NOW = Instant.parse("2026-12-05T04:00:00Z");

    private final MemoryMessageBus bus = spy(new MemoryMessageBus());
    private final ValidatorFactory validation = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

    @BeforeEach
    void start() {
        context.registerBean(Clock.class, () -> Clock.fixed(NOW, ZoneOffset.UTC));
        context.registerBean(Validator.class, validation::getValidator);
        context.registerBean(MessageBus.class, () -> bus);
        context.getBeanFactory().addBeanPostProcessor(new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(final Object bean, final String beanName) {
                return bean instanceof ContributionRepositoryImpl ? spy(bean) : bean;
            }
        });
        context.register(OpportunityConfiguration.class);
        context.refresh();
    }

    @AfterEach
    void close() {
        context.close();
        validation.close();
    }

    @Test
    void rollsBackReleaseProfitAndNoticeWhenSavingTheContributionFails() {
        final OpportunityMessageListener listener = context.getBean(OpportunityMessageListener.class);
        final ContributionRepositoryImpl contributions = context.getBean(ContributionRepositoryImpl.class);
        final NotificationOutboxRepositoryImpl notices = context.getBean(NotificationOutboxRepositoryImpl.class);
        final ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
        final ProfitQuery query = new ProfitQuery(entry);
        listener.createContribution(contribution(entry, false, "BUY-A", 100_000));
        final ContributionRequest selling = contribution(entry, true, "SELL-B", 150_000);
        listener.createContribution(selling);
        final ReleaseRequest release = new ReleaseRequest(selling.flowId(), selling.sagaId(), selling.integrationId());

        final IllegalStateException failure = new IllegalStateException("공개 시각을 저장한 뒤 실패");
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw failure;
        }).doCallRealMethod().when(contributions).save(argThat(contribution ->
                contribution.integrationId().equals(release.integrationId()) && contribution.releasedAt().isPresent()));

        assertSame(failure, assertThrows(IllegalStateException.class, () -> listener.releaseProfits(release)));
        assertTrue(contributions.findByIntegrationId(release.integrationId()).orElseThrow().releasedAt().isEmpty());
        assertTrue(profits.find(query).isEmpty());
        for (final OutboxStatus status : OutboxStatus.values()) {
            assertTrue(notices.findNoticesByOutboxStatus(status).isEmpty());
        }

        listener.releaseProfits(release);
        assertEquals(1, profits.find(query).size());
        final ProfitFindResult profit = profits.find(query).getFirst();
        final List<NotificationOutboxMessage> committedNotices = notices.findNoticesByOutboxStatus(OutboxStatus.STARTED);
        assertEquals(1, committedNotices.size());
        assertEquals(new Money(BigDecimal.valueOf(50_000)), profit.amount());
        assertEquals(Optional.of(NOW), contributions.findByIntegrationId(release.integrationId()).orElseThrow().releasedAt());

        listener.releaseProfits(release);
        assertEquals(List.of(profit), profits.find(query));
        assertEquals(committedNotices, notices.findNoticesByOutboxStatus(OutboxStatus.STARTED));
        assertEquals(Optional.of(NOW), contributions.findByIntegrationId(release.integrationId()).orElseThrow().releasedAt());
    }

    @Test
    void publicationFailurePreservesTheReleasedProfitAndFailedNotice() {
        final OpportunityMessageListener listener = context.getBean(OpportunityMessageListener.class);
        final ContributionRepositoryImpl contributions = context.getBean(ContributionRepositoryImpl.class);
        final NotificationOutboxRepositoryImpl notices = context.getBean(NotificationOutboxRepositoryImpl.class);
        final NotificationOutboxScheduler publisher = context.getBean(NotificationOutboxScheduler.class);
        final ProfitQueryHandler profits = context.getBean(ProfitQueryHandler.class);
        final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
        listener.createContribution(contribution(entry, false, "BUY-A", 100_000));
        final ContributionRequest selling = contribution(entry, true, "SELL-B", 150_000);
        listener.createContribution(selling);
        listener.releaseProfits(new ReleaseRequest(selling.flowId(), selling.sagaId(), selling.integrationId()));

        final ProfitQuery query = new ProfitQuery(entry);
        final List<ProfitFindResult> published = profits.find(query);
        assertEquals(1, published.size());
        final List<NotificationOutboxMessage> expected = notices.findNoticesByOutboxStatus(OutboxStatus.STARTED);
        assertEquals(1, expected.size());
        final UUID noticeId = expected.getFirst().messageId();
        doThrow(new IllegalStateException("전달 실패")).when(bus)
                .enqueue(argThat(message -> message.messageId().equals(noticeId)));

        publisher.processOutboxMessage();
        assertEquals(Optional.of(NOW), contributions.findByIntegrationId(selling.integrationId()).orElseThrow().releasedAt());
        assertEquals(published, profits.find(query));
        assertEquals(expected, notices.findNoticesByOutboxStatus(OutboxStatus.FAILED));
        assertTrue(notices.findNoticesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        assertTrue(notices.findNoticesByOutboxStatus(OutboxStatus.COMPLETED).isEmpty());

        publisher.processOutboxMessage();
        verify(bus).enqueue(argThat(message -> message.messageId().equals(noticeId)
                && message.payload() instanceof ProfitNotice));
        assertTrue(bus.poll().isEmpty());
    }

    private ContributionRequest contribution(final CatalogEntryId entry, final boolean selling,
                                             final String market, final int price) {
        final Money money = new Money(BigDecimal.valueOf(price));
        return new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1,
                new ProductMarketId(market, "001"), entry, selling ? money : null, selling ? null : money,
                NOW.minusSeconds(30), NOW.minusSeconds(10), NOW.plusSeconds(90));
    }
}
