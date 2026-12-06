package demo;

import demo.member.dataaccess.DeliveryOutboxRepositoryImpl;
import demo.member.dataaccess.MemberMemoryTransaction;
import demo.member.dataaccess.NotificationRepositoryImpl;
import demo.member.dataaccess.OpportunityOutboxRepositoryImpl;
import demo.opportunity.dataaccess.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.NotificationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.ProfitRepositoryImpl;
import demo.integration.dataaccess.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.ObservationOutboxRepositoryImpl;
import demo.integration.dataaccess.IntegrationMemoryTransaction;
import demo.integration.dataaccess.IntegrationOutboxDispatchRepositoryImpl;
import demo.integration.dataaccess.IntegrationRepositoryImpl;
import demo.product.dataaccess.IntegrationApprovalRepositoryImpl;
import demo.product.dataaccess.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.MemberOutboxRepositoryImpl;
import demo.product.dataaccess.ObservationRepositoryImpl;
import demo.product.dataaccess.ProductMemoryTransaction;
import demo.product.dataaccess.ProductOutboxDispatchRepositoryImpl;
import demo.product.dataaccess.ProductRepositoryImpl;
import demo.catalog.dataaccess.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.CatalogMemoryTransaction;
import demo.catalog.dataaccess.ProductOutboxRepositoryImpl;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.Validation;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.CatalogInterpretationPublisher;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.IntegrationApplicationServiceImpl;
import demo.integration.application.saga.IntegrationApprovalSaga;
import demo.integration.application.saga.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.IntegrationCreateResponsePublisher;
import demo.integration.messaging.IntegrationCreateResponsePublisher.CreationResponseMessage;
import demo.integration.messaging.IntegrationInboundAdapter;
import demo.integration.messaging.IntegrationOutboundAdapter;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.saga.MemberProfitCalculationSaga;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationQueryService;
import demo.member.application.helper.NotificationProfitCalculationRequestHelper;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.dataaccess.MemberRepositoryImpl;
import demo.member.dataaccess.DeliveryTargetRepositoryImpl;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.MemberDeliveryPublisherAdapter;
import demo.member.messaging.MemberNotificationMessageAdapter;
import demo.member.messaging.MemberOutboundAdapter;
import demo.member.messaging.MemberProfitResponseMessageAdapter;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ContributionQueryService;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.OpportunityInboundAdapter;
import demo.opportunity.messaging.OpportunityOutboundAdapter;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.helper.ProductApprovalRequestHelper;
import demo.product.application.ProductMessageListenerImpl;
import demo.product.application.helper.ProductProfitCalculationRequestHelper;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.messaging.ProductOutboundAdapter;
import demo.product.messaging.ProductInboundAdapter;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoConfiguration {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory();

    public static DemoRuntime assemble(final Clock clock, final Predicate<Delivery> send,
                                       final Consumer<Receipt> receipts) {
        return assemble(clock, send, receipts, ignored -> {});
    }

    public static DemoRuntime assemble(final Clock clock, final Predicate<Delivery> send, final Consumer<Receipt> receipts,
                                       final Consumer<CreationResponseMessage> integrationResponses) {
        final MemoryMessageBus bus = new MemoryMessageBus();
        final CatalogMemoryTransaction catalogTransaction = new CatalogMemoryTransaction();
        final CatalogEntryRepositoryImpl catalogRepository = new CatalogEntryRepositoryImpl(catalogTransaction);
        final CatalogBindingReferenceRepositoryImpl bindingReferences = new CatalogBindingReferenceRepositoryImpl(catalogTransaction);
        final ProductOutboxRepositoryImpl interpretations = new ProductOutboxRepositoryImpl(catalogTransaction);
        final CatalogApplicationServiceImpl catalog = new CatalogApplicationServiceImpl(catalogRepository, bindingReferences, interpretations, catalogTransaction,
                new CatalogDomainServiceImpl(clock), new CatalogEntryDataMapper(), VALIDATION.getValidator());
        final CatalogInterpretationPublisher interpretation = new CatalogInterpretationPublisher(interpretations, bus::enqueue);

        final ProductMemoryTransaction productTransaction = new ProductMemoryTransaction();
        final ProductRepositoryImpl products = new ProductRepositoryImpl(productTransaction);
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(productTransaction);
        final IntegrationApprovalRepositoryImpl approvals = new IntegrationApprovalRepositoryImpl(productTransaction);
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(productTransaction);
        final MemberOutboxRepositoryImpl productMemberOutbox = new MemberOutboxRepositoryImpl(productTransaction);
        final ProductOutboxDispatchRepositoryImpl productDispatch = new ProductOutboxDispatchRepositoryImpl(productTransaction);
        final ProductOutboundAdapter productOutbound = new ProductOutboundAdapter(productDispatch, bus::enqueue);
        final ProductDomainServiceImpl productDomain = new ProductDomainServiceImpl(clock);
        final ProductDataMapper productMapper = new ProductDataMapper();
        final ProductApplicationServiceImpl product = new ProductApplicationServiceImpl(
                products, observations, productDomain, productMapper, VALIDATION.getValidator(), productTransaction);
        final ProductMessageListenerImpl productListener = new ProductMessageListenerImpl(
                new ProductApprovalRequestHelper(products, observations, approvals, productDomain, productIntegrationOutbox, productTransaction),
                new ProductProfitCalculationRequestHelper(observations, productDomain, productMemberOutbox, productTransaction),
                new ResolutionMessageListenerImpl(observations, products, productMapper, productIntegrationOutbox, productTransaction),
                VALIDATION.getValidator());
        final ProductInboundAdapter productInbound = new ProductInboundAdapter(productListener);

        final IntegrationMemoryTransaction integrationTransaction = new IntegrationMemoryTransaction();
        final IntegrationRepositoryImpl integrations = new IntegrationRepositoryImpl(integrationTransaction);
        final IntegrationContributionOutboxRepositoryImpl integrationContributions = new IntegrationContributionOutboxRepositoryImpl(integrationTransaction);
        final ObservationOutboxRepositoryImpl integrationObservations = new ObservationOutboxRepositoryImpl(integrationTransaction);
        final IntegrationOutboxDispatchRepositoryImpl integrationDispatch = new IntegrationOutboxDispatchRepositoryImpl(integrationTransaction);
        final IntegrationDomainServiceImpl integrationDomain = new IntegrationDomainServiceImpl(clock);
        final IntegrationDataMapper integrationMapper = new IntegrationDataMapper();
        final IntegrationMessageListenerImpl integrationListener = new IntegrationMessageListenerImpl(integrations,
                new IntegrationCreateHelper(integrations, integrationContributions, integrationDomain, integrationMapper),
                new IntegrationContributionSaga(integrations, integrationContributions, integrationObservations, integrationTransaction, integrationMapper),
                new IntegrationApprovalSaga(integrations, integrationContributions, integrationObservations, integrationTransaction, integrationDomain, integrationMapper),
                VALIDATION.getValidator(), integrationObservations, integrationTransaction, integrationMapper);
        final IntegrationInboundAdapter integrationInbound = new IntegrationInboundAdapter(integrationListener);
        final IntegrationOutboundAdapter integrationOutbound = new IntegrationOutboundAdapter(integrationDispatch, bus::enqueue);
        final IntegrationCreateResponsePublisher integrationResponsesPublisher =
                new IntegrationCreateResponsePublisher(integrationObservations, integrationResponses);

        final OpportunityMemoryTransaction opportunityTransaction = new OpportunityMemoryTransaction();
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(opportunityTransaction);
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(opportunityTransaction);
        final demo.opportunity.dataaccess.IntegrationOutboxRepositoryImpl contributionResponses = new demo.opportunity.dataaccess.IntegrationOutboxRepositoryImpl(opportunityTransaction);
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(opportunityTransaction);
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(opportunityTransaction);
        final ContributionDomainServiceImpl contributionDomain = new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl contribution = new ContributionMessageListenerImpl(
                contributions, opportunities, contributionResponses, contributionDomain, profitRepository, profitNotices, opportunityTransaction, VALIDATION.getValidator());
        final OpportunityInboundAdapter opportunityInbound = new OpportunityInboundAdapter(contribution);
        final OpportunityOutboundAdapter opportunityOutbound = new OpportunityOutboundAdapter(contributionResponses, profitNotices, bus::enqueue);
        final ProfitApplicationService profits = new ProfitApplicationService(profitRepository);

        final MemberRepositoryImpl memberRepository = new MemberRepositoryImpl();
        final MemberMemoryTransaction memberTransaction = new MemberMemoryTransaction();
        final NotificationRepositoryImpl notificationRepository = new NotificationRepositoryImpl(memberTransaction);
        final demo.member.dataaccess.ProductOutboxRepositoryImpl memberCalculations = new demo.member.dataaccess.ProductOutboxRepositoryImpl(memberTransaction);
        final OpportunityOutboxRepositoryImpl memberReceipts = new OpportunityOutboxRepositoryImpl(memberTransaction);
        final DeliveryOutboxRepositoryImpl memberDeliveries = new DeliveryOutboxRepositoryImpl(memberTransaction);
        final MemberApplicationServiceImpl members = new MemberApplicationServiceImpl(memberRepository, new MemberDomainServiceImpl(clock), VALIDATION.getValidator());
        final Set<MemberId> deliveryTargets = new HashSet<>();
        final MemberProfitCalculationSaga memberSaga = new MemberProfitCalculationSaga(memberRepository, notificationRepository, memberCalculations,
                memberReceipts, memberDeliveries, memberTransaction, new NotificationDomainServiceImpl(clock), new DeliveryTargetRepositoryImpl(deliveryTargets), VALIDATION.getValidator());
        final NotificationMessageListenerImpl notifications = new NotificationMessageListenerImpl(
                new NotificationProfitCalculationRequestHelper(memberRepository, memberCalculations, memberReceipts, memberTransaction), memberSaga);
        final MemberNotificationMessageAdapter memberInbound = new MemberNotificationMessageAdapter(notifications, bus::enqueue);
        final MemberProfitResponseMessageAdapter memberResponses = new MemberProfitResponseMessageAdapter(notifications);
        final MemberOutboundAdapter memberOutbound = new MemberOutboundAdapter(memberCalculations, memberReceipts, bus::enqueue, receipts);

        bus.subscribe(ProductMessages.CatalogInterpretation.class, productInbound::receiveInterpretation);
        bus.subscribe(ProductMessages.IntegrationCreation.class, integrationInbound::receiveCreation);
        bus.subscribe(OpportunityMessages.ContributionRequest.class, opportunityInbound::receiveContribution);
        bus.subscribe(OpportunityMessages.ContributionResponse.class, integrationInbound::receiveContribution);
        bus.subscribe(ProductMessages.ApprovalRequest.class, productInbound::receiveApproval);
        bus.subscribe(ProductMessages.ApprovalResponse.class, integrationInbound::receiveApproval);
        bus.subscribe(OpportunityMessages.CancellationRequest.class, opportunityInbound::receiveCancellation);
        bus.subscribe(OpportunityMessages.ReleaseRequest.class, opportunityInbound::receiveRelease);
        bus.subscribe(OpportunityMessages.ProfitNotice.class, memberInbound::routeProfit);
        bus.subscribe(NotificationCandidate.class, memberInbound::receiveCandidate);
        bus.subscribe(ProductMessages.ProfitCalculationRequest.class, productInbound::receiveCalculation);
        bus.subscribe(ProductMessages.ProfitCalculationResponse.class, memberResponses::receive);

        return new DemoRuntime(catalog, product, new IntegrationApplicationServiceImpl(integrations, integrationMapper),
                new ContributionQueryService(contributions), profits, members, new NotificationQueryService(notificationRepository),
                memberDeliveries, bus, memberInbound, deliveryTargets,
                new MemberDeliveryPublisherAdapter(memberDeliveries, send),
                List.of(interpretation::publishPending, productOutbound::publishPending,
                        integrationOutbound::publishPending, integrationResponsesPublisher::publishPending, opportunityOutbound::publishPending,
                        memberOutbound::publishPending));
    }

}
