package demo.opportunity.application;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.mapper.ContributionDataMapper;
import demo.opportunity.application.mapper.ProfitDataMapper;
import demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.CancellationRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener.ContributionRequest;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.domain.exception.OpportunityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

final class ContributionInputContractTest {
    private static final Instant NOW = Instant.EPOCH;
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    private final ContributionRepository contributions = mock(ContributionRepository.class);
    private final OpportunityRepository opportunities = mock(OpportunityRepository.class);
    private final IntegrationOutboxRepository responses = mock(IntegrationOutboxRepository.class);
    private final ContributionMessageListenerImpl listener = new ContributionMessageListenerImpl(contributions, opportunities,
            new IntegrationOutboxHelper(responses),
            new ContributionDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC), new OpportunityDomainServiceImpl()),
            mock(ProfitRepository.class), new NotificationOutboxHelper(mock(NotificationOutboxRepository.class)),
            VALIDATION.getValidator(), new ContributionDataMapper(), new ProfitDataMapper());

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    @Test
    void validatesContributionPricesBeforeLookingUpAnyReplay() {
        final IntegrationId integration = new IntegrationId(UUID.randomUUID());
        final UUID saga = UUID.randomUUID();
        final Money positive = new Money(BigDecimal.TEN);
        for (final Money invalid : new Money[] {null, new Money(BigDecimal.ZERO), new Money(BigDecimal.ONE.negate())}) {
            assertThrows(ConstraintViolationException.class,
                    () -> listener.createContribution(request(integration, saga, null, invalid)));
        }
        verifyNoInteractions(contributions, opportunities, responses);

        listener.createContribution(request(integration, saga, positive, positive));
        verify(contributions).save(any());
        verify(responses).findResponse(saga, List.of(ContributionStatus.COMPLETED, ContributionStatus.FAILED));
        verify(responses).saveResponse(argThat(response -> response.sagaId().equals(saga)
                && response.payload().status() == ContributionStatus.COMPLETED));
        assertThrows(ConstraintViolationException.class,
                () -> listener.createContribution(request(integration, saga, null, null)));
        verifyNoMoreInteractions(responses);
    }

    @Test
    void missingCancellationTargetDoesNotCreateAResponse() {
        final IntegrationId missing = new IntegrationId(UUID.randomUUID());
        final UUID saga = UUID.randomUUID();
        final OpportunityNotFoundException failure = assertThrows(OpportunityNotFoundException.class,
                () -> listener.cancelContribution(new CancellationRequest(UUID.randomUUID(), saga, missing)));
        assertTrue(failure.getMessage().contains(missing.toString()));
        verify(contributions).findByIntegrationId(missing);
        verify(responses).findResponse(saga, List.of(ContributionStatus.CANCELLED));
        verifyNoMoreInteractions(contributions, responses);
        verifyNoInteractions(opportunities);
    }

    private ContributionRequest request(final IntegrationId integration, final UUID saga,
                                        final Money selling, final Money buying) {
        return new ContributionRequest(UUID.randomUUID(), saga, integration, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), 1, new ProductMarketId("BUY-A", "001"),
                new CatalogEntryId(UUID.randomUUID()), selling, buying, NOW, NOW, NOW.plusSeconds(90));
    }
}
