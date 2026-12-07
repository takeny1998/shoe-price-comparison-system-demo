package demo.opportunity.dataaccess;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.mapper.ProfitDataMapper;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.CancellationRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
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
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import demo.outbox.OutboxStatus;
import demo.transaction.memory.MemoryTransactionManager;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OpportunityCompensationApplicationTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    @Test
    void validatesContributionPricesBeforeSavingOrReplaying() {
        final Instant now = Instant.parse("2026-12-05T04:00:00Z");
        final OpportunityMemoryTransaction transaction = new OpportunityMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(transaction, new ContributionDataAccessMapper());
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(transaction, new OpportunityDataAccessMapper());
        final IntegrationOutboxRepositoryImpl contributionResponses = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(transaction, new ProfitDataAccessMapper());
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(transaction, new NotificationOutboxDataAccessMapper());
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(
                Clock.fixed(now, ZoneOffset.UTC), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(
                contributions, opportunities, new IntegrationOutboxHelper(contributionResponses), domain, profitRepository, new NotificationOutboxHelper(profitNotices), VALIDATION.getValidator(), new ContributionDataMapper(), new ProfitDataMapper());
        final ProductMarketId market = new ProductMarketId("BUY-A", "001");
        final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final UUID sagaId = UUID.randomUUID();
        final IntegrationId integrationId = new IntegrationId(UUID.randomUUID());
        for (final Money invalid : new Money[] {null, new Money(BigDecimal.ZERO), new Money(BigDecimal.ONE.negate())}) {
            final ContributionRequest request = new ContributionRequest(UUID.randomUUID(), sagaId, integrationId,
                    productId, observationId, 1, market, entry, null, invalid, now, now, now.plusSeconds(90));
            assertThrows(ConstraintViolationException.class, () -> boundary.executeWithoutResult(status -> listener.createContribution(request)));
            assertTrue(contributions.findByIntegrationId(integrationId).isEmpty());
            assertTrue(opportunities.findAllByMarket(market).isEmpty());
            assertTrue(contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        }
        final Money positive = new Money(BigDecimal.TEN);
        boundary.executeWithoutResult(status -> listener.createContribution(new ContributionRequest(
                UUID.randomUUID(), sagaId, integrationId, productId, observationId, 1, market, entry,
                positive, positive, now, now, now.plusSeconds(90))));
        final IntegrationOutboxMessage response = contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).getFirst();
        assertEquals(ContributionStatus.COMPLETED, response.payload().status());
        boundary.executeWithoutResult(status -> contributionResponses.updateResponseStatus(response, OutboxStatus.COMPLETED));
        final ContributionRequest invalidReplay = new ContributionRequest(UUID.randomUUID(), sagaId, integrationId,
                productId, observationId, 1, market, entry, null, null, now, now, now.plusSeconds(90));
        assertThrows(ConstraintViolationException.class, () -> boundary.executeWithoutResult(status -> listener.createContribution(invalidReplay)));
        assertTrue(contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void missingCancellationTargetDoesNotCreateAResponse() {
        final OpportunityMemoryTransaction transaction = new OpportunityMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(transaction, new ContributionDataAccessMapper());
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(transaction, new OpportunityDataAccessMapper());
        final IntegrationOutboxRepositoryImpl contributionResponses = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(transaction, new ProfitDataAccessMapper());
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(transaction, new NotificationOutboxDataAccessMapper());
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(
                Clock.systemUTC(), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(contributions, opportunities, new IntegrationOutboxHelper(contributionResponses), domain, profitRepository, new NotificationOutboxHelper(profitNotices), VALIDATION.getValidator(), new ContributionDataMapper(), new ProfitDataMapper());
        final IntegrationId missing = new IntegrationId(UUID.randomUUID());
        final CancellationRequest request = new CancellationRequest(UUID.randomUUID(), UUID.randomUUID(), missing);
        final OpportunityNotFoundException failure = assertThrows(OpportunityNotFoundException.class,
                () -> boundary.executeWithoutResult(status -> listener.cancelContribution(request)));
        assertTrue(failure.getMessage().contains(missing.toString()));
        assertTrue(contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void storedRoundIdentityDistinguishesRevisionsWithTheSameObservationAndTimestamp() {
        final Instant integratedAt = Instant.parse("2026-12-05T04:00:00Z");
        final OpportunityMemoryTransaction transaction = new OpportunityMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(transaction, new ContributionDataAccessMapper());
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(transaction, new OpportunityDataAccessMapper());
        final IntegrationOutboxRepositoryImpl contributionResponses = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(transaction, new ProfitDataAccessMapper());
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(transaction, new NotificationOutboxDataAccessMapper());
        final ContributionDomainServiceImpl domain = new ContributionDomainServiceImpl(
                Clock.fixed(integratedAt, ZoneOffset.UTC), new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(contributions, opportunities, new IntegrationOutboxHelper(contributionResponses), domain, profitRepository, new NotificationOutboxHelper(profitNotices), VALIDATION.getValidator(), new ContributionDataMapper(), new ProfitDataMapper());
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
        boundary.executeWithoutResult(status -> listener.createContribution(first));
        boundary.executeWithoutResult(status -> listener.createContribution(second));

        boundary.executeWithoutResult(status -> listener.cancelContribution(new CancellationRequest(first.flowId(), first.sagaId(), first.integrationId())));
        final Opportunity active = opportunities.findAllByMarket(market).getFirst();
        assertTrue(active.isActive());
        assertEquals(second.integrationId(), active.state().orElseThrow().integrationId());

        final CancellationRequest cancel = new CancellationRequest(second.flowId(), second.sagaId(), second.integrationId());
        boundary.executeWithoutResult(status -> listener.cancelContribution(cancel));
        assertFalse(opportunities.findAllByMarket(market).getFirst().isActive());
        assertEquals(ContributionStatus.CANCELLED, contributions.findByIntegrationId(first.integrationId()).orElseThrow().status());
        assertEquals(ContributionStatus.CANCELLED, contributions.findByIntegrationId(second.integrationId()).orElseThrow().status());

        final IntegrationOutboxMessage response = contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).stream()
                .filter(message -> message.payload().integrationId().equals(second.integrationId()))
                .filter(message -> message.payload().status() == ContributionStatus.CANCELLED)
                .findFirst().orElseThrow();
        boundary.executeWithoutResult(status -> contributionResponses.updateResponseStatus(response, OutboxStatus.COMPLETED));
        boundary.executeWithoutResult(status -> listener.cancelContribution(cancel));
        assertTrue(contributionResponses.findResponsesByOutboxStatus(OutboxStatus.STARTED).contains(response));
        assertEquals(second.integrationId(), opportunities.findAllByMarket(market).getFirst().state().orElseThrow().integrationId());
    }
}
