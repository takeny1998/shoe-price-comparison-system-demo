package demo.opportunity.container;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.CancellationRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.domain.entity.Opportunity;
import demo.outbox.OutboxStatus;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MessageBus;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import jakarta.validation.Validator;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpportunityCompensationWiringTest {
    @Test
    void cancelsTheExactStoredRoundAndReplaysTheSameCancellationResponse() {
        final Instant integratedAt = Instant.parse("2026-12-05T04:00:00Z");
        try (ValidatorFactory validation = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
             AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(Clock.class, () -> Clock.fixed(integratedAt, ZoneOffset.UTC));
            context.registerBean(Validator.class, validation::getValidator);
            context.registerBean(MessageBus.class, MemoryMessageBus::new);
            context.register(OpportunityConfiguration.class);
            context.refresh();
            final OpportunityMessageListener listener = context.getBean(OpportunityMessageListener.class);
            final OpportunityRepositoryImpl opportunities = context.getBean(OpportunityRepositoryImpl.class);
            final IntegrationOutboxRepositoryImpl contributionResponses = context.getBean(IntegrationOutboxRepositoryImpl.class);
            final ProductMarketId market = new ProductMarketId("BUY-A", "001");
            final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
            final ProductId productId = new ProductId(UUID.randomUUID());
            final ObservationId observationId = new ObservationId(UUID.randomUUID());
            final ContributionRequest first = new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                    productId, observationId, 1, market, entry, null, new Money(BigDecimal.TEN),
                    integratedAt, integratedAt, integratedAt.plusSeconds(90));
            final ContributionRequest second = new ContributionRequest(UUID.randomUUID(), UUID.randomUUID(), new IntegrationId(UUID.randomUUID()),
                    productId, observationId, 2, market, entry, null, new Money(BigDecimal.TEN),
                    integratedAt, integratedAt, integratedAt.plusSeconds(90));
            listener.createContribution(first);
            listener.createContribution(second);

            listener.cancelContribution(new CancellationRequest(first.flowId(), first.sagaId(), first.integrationId()));
            final Opportunity active = opportunities.findAllByMarket(market).getFirst();
            assertTrue(active.isActive());
            assertEquals(second.integrationId(), active.state().orElseThrow().integrationId());

            final CancellationRequest cancel = new CancellationRequest(second.flowId(), second.sagaId(), second.integrationId());
            listener.cancelContribution(cancel);
            assertFalse(opportunities.findAllByMarket(market).getFirst().isActive());

            final IntegrationOutboxMessage response = contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).stream()
                    .filter(message -> message.payload().integrationId().equals(second.integrationId()))
                    .filter(message -> message.payload().status() == ContributionStatus.CANCELLED)
                    .findFirst().orElseThrow();
            context.getBean(IntegrationOutboxHelper.class).updateOutboxMessage(response, OutboxStatus.COMPLETED);
            listener.cancelContribution(cancel);
            assertTrue(contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).contains(response));
        }
    }
}
