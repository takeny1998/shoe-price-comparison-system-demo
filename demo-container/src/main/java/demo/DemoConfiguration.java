package demo;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.Validation;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.dataaccess.MemoryCatalogEntryRepository;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.CatalogInterpretationPublisher;
import demo.common.domain.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.IntegrationApprovalSaga;
import demo.integration.application.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.IntegrationDataMapper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.dataaccess.MemoryIntegrationRepository;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.IntegrationCreateResponsePublisher;
import demo.integration.messaging.IntegrationCreateResponsePublisher.CreationResponseMessage;
import demo.integration.messaging.IntegrationInboundAdapter;
import demo.integration.messaging.IntegrationOutboundAdapter;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.MemberProfitCalculationSaga;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationQueryService;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.ports.output.MemberDeliveryOutbox.Delivery;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import demo.member.dataaccess.MemoryMemberRepository;
import demo.member.dataaccess.MemoryNotificationRepository;
import demo.member.domain.MemberDomainServiceImpl;
import demo.member.domain.NotificationDomainServiceImpl;
import demo.member.messaging.MemberDeliveryPublisherAdapter;
import demo.member.messaging.MemberNotificationMessageAdapter;
import demo.member.messaging.MemberOutboundAdapter;
import demo.member.messaging.MemberProfitResponseMessageAdapter;
import demo.opportunity.application.ContributionMessageListenerImpl;
import demo.opportunity.application.ProfitApplicationService;
import demo.opportunity.dataaccess.MemoryOpportunityStore;
import demo.opportunity.domain.ContributionDomainServiceImpl;
import demo.opportunity.domain.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.OpportunityInboundAdapter;
import demo.opportunity.messaging.OpportunityOutboundAdapter;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductMessageListenerImpl;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.dataaccess.MemoryIntegrationApprovalRepository;
import demo.product.dataaccess.MemoryObservationRepository;
import demo.product.dataaccess.MemoryProductRepository;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.dataaccess.MemoryProductOutbox;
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
        final MemoryCatalogEntryRepository catalogRepository = new MemoryCatalogEntryRepository();
        final CatalogApplicationServiceImpl catalog = new CatalogApplicationServiceImpl(catalogRepository, catalogRepository, catalogRepository, catalogRepository,
                new CatalogDomainServiceImpl(clock), new CatalogEntryDataMapper(), VALIDATION.getValidator());
        final CatalogInterpretationPublisher interpretation = new CatalogInterpretationPublisher(catalogRepository, bus::enqueue);

        final MemoryProductOutbox productOutbox = new MemoryProductOutbox();
        final ProductOutboundAdapter productOutbound = new ProductOutboundAdapter(productOutbox, bus::enqueue);
        final MemoryProductRepository productRepository = new MemoryProductRepository();
        final MemoryObservationRepository observations = new MemoryObservationRepository();
        final MemoryIntegrationApprovalRepository approvals = new MemoryIntegrationApprovalRepository();
        final ProductDomainServiceImpl productDomain = new ProductDomainServiceImpl(clock);
        final ProductDataMapper productMapper = new ProductDataMapper();
        final ProductApplicationServiceImpl product = new ProductApplicationServiceImpl(productRepository, observations, productDomain, productMapper, VALIDATION.getValidator());
        final ProductMessageListenerImpl productListener = new ProductMessageListenerImpl(
                new ProductApprovalRequestHelper(productRepository, observations, approvals, productDomain, productOutbox),
                new ProductProfitCalculationRequestHelper(observations, productDomain, productOutbox),
                new ResolutionMessageListenerImpl(observations, productRepository, productMapper, productOutbox),
                VALIDATION.getValidator());
        final ProductInboundAdapter productInbound = new ProductInboundAdapter(productListener);

        final MemoryIntegrationRepository integrations = new MemoryIntegrationRepository();
        final IntegrationDomainServiceImpl integrationDomain = new IntegrationDomainServiceImpl(clock);
        final IntegrationDataMapper integrationMapper = new IntegrationDataMapper();
        final IntegrationMessageListenerImpl integrationListener = new IntegrationMessageListenerImpl(integrations,
                new IntegrationCreateHelper(integrations, integrations, integrationDomain, integrationMapper),
                new IntegrationContributionSaga(integrations, integrations, integrations, integrations, integrationMapper),
                new IntegrationApprovalSaga(integrations, integrations, integrations, integrations, integrationDomain, integrationMapper),
                VALIDATION.getValidator(), integrations, integrations, integrationMapper);
        final IntegrationInboundAdapter integrationInbound = new IntegrationInboundAdapter(integrationListener);
        final IntegrationOutboundAdapter integrationOutbound = new IntegrationOutboundAdapter(integrations, bus::enqueue);
        final IntegrationCreateResponsePublisher integrationResponsesPublisher =
                new IntegrationCreateResponsePublisher(integrations, integrationResponses);

        final MemoryOpportunityStore opportunities = new MemoryOpportunityStore();
        final ContributionDomainServiceImpl contributionDomain = new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl());
        final ContributionMessageListenerImpl contribution = new ContributionMessageListenerImpl(
                opportunities, opportunities, opportunities, contributionDomain, opportunities, opportunities, opportunities, VALIDATION.getValidator());
        final OpportunityInboundAdapter opportunityInbound = new OpportunityInboundAdapter(contribution);
        final OpportunityOutboundAdapter opportunityOutbound = new OpportunityOutboundAdapter(opportunities, opportunities, bus::enqueue);
        final ProfitApplicationService profits = new ProfitApplicationService(opportunities);

        final MemoryMemberRepository memberRepository = new MemoryMemberRepository();
        final MemoryNotificationRepository notificationRepository = new MemoryNotificationRepository();
        final MemberApplicationServiceImpl members = new MemberApplicationServiceImpl(memberRepository, new MemberDomainServiceImpl(clock), VALIDATION.getValidator());
        final Set<MemberId> deliveryTargets = new HashSet<>();
        final MemberProfitCalculationSaga memberSaga = new MemberProfitCalculationSaga(memberRepository, notificationRepository, notificationRepository,
                notificationRepository, notificationRepository, notificationRepository, new NotificationDomainServiceImpl(clock), deliveryTargets::contains, VALIDATION.getValidator());
        final NotificationMessageListenerImpl notifications = new NotificationMessageListenerImpl(
                new NotificationProfitCalculationRequestHelper(memberRepository, notificationRepository, notificationRepository), memberSaga);
        final MemberNotificationMessageAdapter memberInbound = new MemberNotificationMessageAdapter(notifications, bus::enqueue);
        final MemberProfitResponseMessageAdapter memberResponses = new MemberProfitResponseMessageAdapter(notifications);
        final MemberOutboundAdapter memberOutbound = new MemberOutboundAdapter(notificationRepository, notificationRepository, bus::enqueue, receipts);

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

        return new DemoRuntime(catalog, product, integrations, opportunities, profits, members, new NotificationQueryService(notificationRepository),
                notificationRepository, bus, memberInbound, deliveryTargets,
                new MemberDeliveryPublisherAdapter(notificationRepository, send),
                List.of(interpretation::publishPending, productOutbound::publishPending,
                        integrationOutbound::publishPending, integrationResponsesPublisher::publishPending, opportunityOutbound::publishPending,
                        memberOutbound::publishPending));
    }

}
