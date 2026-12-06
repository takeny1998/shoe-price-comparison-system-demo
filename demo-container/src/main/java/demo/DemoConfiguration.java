package demo;

import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.opportunity.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.member.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.member.application.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.dataaccess.adapter.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction;
import demo.catalog.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.publisher.memory.ProductReintegrationRequestMemoryPublisher;
import demo.common.domain.valueobject.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.IntegrationApplicationServiceImpl;
import demo.integration.application.IntegrationApprovalSaga;
import demo.integration.application.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.scheduler.IntegrationCreateResponseOutboxScheduler;
import demo.integration.application.outbox.scheduler.IntegrationOutboxScheduler;
import demo.integration.dataaccess.adapter.IntegrationContributionOutboxRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationMemoryTransaction;
import demo.integration.dataaccess.adapter.IntegrationOutboxDispatchRepositoryImpl;
import demo.integration.dataaccess.adapter.IntegrationRepositoryImpl;
import demo.integration.dataaccess.adapter.ObservationOutboxRepositoryImpl;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.listener.memory.ContributionResponseMemoryListener;
import demo.integration.messaging.listener.memory.IntegrationRequestMemoryListener;
import demo.integration.messaging.listener.memory.ProductApprovalResponseMemoryListener;
import demo.integration.messaging.message.CreationResponseMessage;
import demo.integration.messaging.publisher.memory.ContributionCancellationRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.IntegrationContributionRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.IntegrationCreateResponseMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProductApprovalRequestMemoryPublisher;
import demo.integration.messaging.publisher.memory.ProfitReleaseRequestMemoryPublisher;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.NotificationQueryService;
import demo.member.application.outbox.scheduler.DiscordDeliveryOutboxScheduler;
import demo.member.application.outbox.scheduler.MemberOutboxScheduler;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.application.saga.MemberProfitCalculationSaga;
import demo.member.dataaccess.adapter.DeliveryOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.DeliveryTargetRepositoryImpl;
import demo.member.dataaccess.adapter.MemberMemoryTransaction;
import demo.member.dataaccess.adapter.MemberRepositoryImpl;
import demo.member.dataaccess.adapter.NotificationRepositoryImpl;
import demo.member.dataaccess.adapter.OpportunityOutboxRepositoryImpl;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.ProfitNoticeRouter;
import demo.member.messaging.listener.memory.NotificationCreationRequestMemoryListener;
import demo.member.messaging.listener.memory.ProfitCalculationResponseMemoryListener;
import demo.member.messaging.publisher.memory.DiscordDeliveryMemoryPublisher;
import demo.member.messaging.publisher.memory.OpportunityResponseMemoryPublisher;
import demo.member.messaging.publisher.memory.ProfitCalculationRequestMemoryPublisher;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ContributionQueryService;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.application.outbox.scheduler.OpportunityOutboxScheduler;
import demo.opportunity.dataaccess.adapter.ContributionRepositoryImpl;
import demo.opportunity.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction;
import demo.opportunity.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.opportunity.dataaccess.adapter.ProfitRepositoryImpl;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.listener.memory.ContributionCancellationRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ContributionRequestMemoryListener;
import demo.opportunity.messaging.listener.memory.ProfitReleaseRequestMemoryListener;
import demo.opportunity.messaging.publisher.memory.ContributionResponseMemoryPublisher;
import demo.opportunity.messaging.publisher.memory.ProfitNotificationMemoryPublisher;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductMessageListenerImpl;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.ProductOutboxScheduler;
import demo.product.dataaccess.adapter.IntegrationApprovalRepositoryImpl;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.MemberOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.ObservationRepositoryImpl;
import demo.product.dataaccess.adapter.ProductMemoryTransaction;
import demo.product.dataaccess.adapter.ProductOutboxDispatchRepositoryImpl;
import demo.product.dataaccess.adapter.ProductRepositoryImpl;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.messaging.listener.memory.ProductApprovalRequestMemoryListener;
import demo.product.messaging.listener.memory.ProfitCalculationRequestMemoryListener;
import demo.product.messaging.listener.memory.ReintegrationRequestMemoryListener;
import demo.product.messaging.publisher.memory.IntegrationRequestMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductApprovalResponseMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductProfitCalculationResponseMemoryPublisher;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;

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
        final demo.catalog.application.outbox.scheduler.ProductOutboxScheduler interpretation = new demo.catalog.application.outbox.scheduler.ProductOutboxScheduler(new demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper(interpretations), new ProductReintegrationRequestMemoryPublisher(bus::enqueue));

        final ProductMemoryTransaction productTransaction = new ProductMemoryTransaction();
        final ProductRepositoryImpl products = new ProductRepositoryImpl(productTransaction);
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(productTransaction);
        final IntegrationApprovalRepositoryImpl approvals = new IntegrationApprovalRepositoryImpl(productTransaction);
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(productTransaction);
        final MemberOutboxRepositoryImpl productMemberOutbox = new MemberOutboxRepositoryImpl(productTransaction);
        final ProductOutboxDispatchRepositoryImpl productDispatch = new ProductOutboxDispatchRepositoryImpl(productTransaction);
        final ProductOutboxScheduler productOutbound = new ProductOutboxScheduler(productDispatch, new IntegrationRequestMemoryPublisher(bus::enqueue),
                new ProductApprovalResponseMemoryPublisher(bus::enqueue), new ProductProfitCalculationResponseMemoryPublisher(bus::enqueue),
                new IntegrationOutboxHelper(productDispatch), new MemberOutboxHelper(productDispatch));
        final ProductDomainServiceImpl productDomain = new ProductDomainServiceImpl(clock);
        final ProductDataMapper productMapper = new ProductDataMapper();
        final ProductApplicationServiceImpl product = new ProductApplicationServiceImpl(
                products, observations, productDomain, productMapper, VALIDATION.getValidator(), productTransaction);
        final ProductMessageListenerImpl productListener = new ProductMessageListenerImpl(
                new ProductApprovalRequestHelper(products, observations, approvals, productDomain, productIntegrationOutbox, productTransaction),
                new ProductProfitCalculationRequestHelper(observations, productDomain, productMemberOutbox, productTransaction),
                new ResolutionMessageListenerImpl(observations, products, productMapper, productIntegrationOutbox, productTransaction),
                VALIDATION.getValidator());
        final ReintegrationRequestMemoryListener interpretationListener = new ReintegrationRequestMemoryListener(productListener);
        final ProductApprovalRequestMemoryListener productApprovalListener = new ProductApprovalRequestMemoryListener(productListener);
        final ProfitCalculationRequestMemoryListener profitCalculationListener = new ProfitCalculationRequestMemoryListener(productListener);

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
        final IntegrationRequestMemoryListener integrationRequestListener = new IntegrationRequestMemoryListener(integrationListener);
        final ContributionResponseMemoryListener contributionResponseListener = new ContributionResponseMemoryListener(integrationListener);
        final ProductApprovalResponseMemoryListener approvalResponseListener = new ProductApprovalResponseMemoryListener(integrationListener);
        final IntegrationOutboxScheduler integrationOutbound = new IntegrationOutboxScheduler(integrationDispatch, new IntegrationContributionRequestMemoryPublisher(bus::enqueue),
                new ProductApprovalRequestMemoryPublisher(bus::enqueue), new ContributionCancellationRequestMemoryPublisher(bus::enqueue),
                new ProfitReleaseRequestMemoryPublisher(bus::enqueue),
                new IntegrationContributionOutboxHelper(integrationDispatch), new ObservationOutboxHelper(integrationObservations, integrationDispatch));
        final IntegrationCreateResponseOutboxScheduler integrationResponsesPublisher =
                new IntegrationCreateResponseOutboxScheduler(new ObservationOutboxHelper(integrationObservations, integrationDispatch), new IntegrationCreateResponseMemoryPublisher(integrationResponses));

        final OpportunityMemoryTransaction opportunityTransaction = new OpportunityMemoryTransaction();
        final ContributionRepositoryImpl contributions = new ContributionRepositoryImpl(opportunityTransaction);
        final OpportunityRepositoryImpl opportunities = new OpportunityRepositoryImpl(opportunityTransaction);
        final demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl contributionResponses = new demo.opportunity.dataaccess.adapter.IntegrationOutboxRepositoryImpl(opportunityTransaction);
        final ProfitRepositoryImpl profitRepository = new ProfitRepositoryImpl(opportunityTransaction);
        final NotificationOutboxRepositoryImpl profitNotices = new NotificationOutboxRepositoryImpl(opportunityTransaction);
        final ContributionDomainServiceImpl contributionDomain = new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl contribution = new ContributionMessageListenerImpl(
                contributions, opportunities, contributionResponses, contributionDomain, profitRepository, profitNotices, opportunityTransaction, VALIDATION.getValidator());
        final ContributionRequestMemoryListener contributionRequestListener = new ContributionRequestMemoryListener(contribution);
        final ContributionCancellationRequestMemoryListener contributionCancellationListener = new ContributionCancellationRequestMemoryListener(contribution);
        final ProfitReleaseRequestMemoryListener profitReleaseListener = new ProfitReleaseRequestMemoryListener(contribution);
        final OpportunityOutboxScheduler opportunityOutbound = new OpportunityOutboxScheduler(new demo.opportunity.application.outbox.scheduler.integration.IntegrationOutboxHelper(contributionResponses),
                new ContributionResponseMemoryPublisher(bus::enqueue), new NotificationOutboxHelper(profitNotices), new ProfitNotificationMemoryPublisher(bus::enqueue));
        final ProfitApplicationService profits = new ProfitApplicationService(profitRepository);

        final MemberRepositoryImpl memberRepository = new MemberRepositoryImpl();
        final MemberMemoryTransaction memberTransaction = new MemberMemoryTransaction();
        final NotificationRepositoryImpl notificationRepository = new NotificationRepositoryImpl(memberTransaction);
        final demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl memberCalculations = new demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl(memberTransaction);
        final OpportunityOutboxRepositoryImpl memberReceipts = new OpportunityOutboxRepositoryImpl(memberTransaction);
        final DeliveryOutboxRepositoryImpl memberDeliveries = new DeliveryOutboxRepositoryImpl(memberTransaction);
        final MemberApplicationServiceImpl members = new MemberApplicationServiceImpl(memberRepository, new MemberDomainServiceImpl(clock), VALIDATION.getValidator());
        final Set<MemberId> deliveryTargets = new HashSet<>();
        final MemberProfitCalculationSaga memberSaga = new MemberProfitCalculationSaga(memberRepository, notificationRepository, memberCalculations,
                memberReceipts, memberDeliveries, memberTransaction, new NotificationDomainServiceImpl(clock), new DeliveryTargetRepositoryImpl(deliveryTargets), VALIDATION.getValidator());
        final NotificationMessageListenerImpl notifications = new NotificationMessageListenerImpl(
                new NotificationProfitCalculationRequestHelper(memberRepository, memberCalculations, memberReceipts, memberTransaction), memberSaga);
        final ProfitNoticeRouter memberInbound = new ProfitNoticeRouter(bus::enqueue);
        final NotificationCreationRequestMemoryListener notificationCreationListener = new NotificationCreationRequestMemoryListener(notifications);
        final ProfitCalculationResponseMemoryListener memberResponses = new ProfitCalculationResponseMemoryListener(notifications);
        final MemberOutboxScheduler memberOutbound = new MemberOutboxScheduler(new ProductOutboxHelper(memberCalculations), new ProfitCalculationRequestMemoryPublisher(bus::enqueue),
                new OpportunityOutboxHelper(memberReceipts), new OpportunityResponseMemoryPublisher(receipts));

        bus.subscribe(ProductMessages.CatalogInterpretation.class, interpretationListener::receive);
        bus.subscribe(ProductMessages.IntegrationCreation.class, integrationRequestListener::receive);
        bus.subscribe(OpportunityMessages.ContributionRequest.class, contributionRequestListener::receive);
        bus.subscribe(OpportunityMessages.ContributionResponse.class, contributionResponseListener::receive);
        bus.subscribe(ProductMessages.ApprovalRequest.class, productApprovalListener::receive);
        bus.subscribe(ProductMessages.ApprovalResponse.class, approvalResponseListener::receive);
        bus.subscribe(OpportunityMessages.CancellationRequest.class, contributionCancellationListener::receive);
        bus.subscribe(OpportunityMessages.ReleaseRequest.class, profitReleaseListener::receive);
        bus.subscribe(OpportunityMessages.ProfitNotice.class, memberInbound::routeProfit);
        bus.subscribe(NotificationCandidate.class, notificationCreationListener::receive);
        bus.subscribe(ProductMessages.ProfitCalculationRequest.class, profitCalculationListener::receive);
        bus.subscribe(ProductMessages.ProfitCalculationResponse.class, memberResponses::receive);

        return new DemoRuntime(catalog, product, new IntegrationApplicationServiceImpl(integrations, integrationMapper),
                new ContributionQueryService(contributions), profits, members, new NotificationQueryService(notificationRepository),
                memberDeliveries, bus, memberInbound, deliveryTargets,
                new DiscordDeliveryOutboxScheduler(new DeliveryOutboxHelper(memberDeliveries), new DiscordDeliveryMemoryPublisher(send)),
                List.of(interpretation, productOutbound,
                        integrationOutbound, integrationResponsesPublisher, opportunityOutbound,
                        memberOutbound));
    }

}
