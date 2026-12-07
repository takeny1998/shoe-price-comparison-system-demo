package demo.opportunity.container;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

final class OpportunityReleaseTransactionTest {
    private static final Instant NOW = Instant.parse("2026-12-05T04:00:00Z");

    @Test
    void rollsBackReleaseProfitAndNoticeWhenSavingTheContributionFails() {
        try (ValidatorFactory validation = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(Clock.class, () -> Clock.fixed(NOW, ZoneOffset.UTC));
            context.registerBean(Validator.class, validation::getValidator);
            context.registerBean(MessageBus.class, MemoryMessageBus::new);
            context.getBeanFactory().addBeanPostProcessor(new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(final Object bean, final String beanName) {
                    return bean instanceof ContributionRepositoryImpl ? spy(bean) : bean;
                }
            });
            context.register(OpportunityConfiguration.class);
            context.refresh();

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
