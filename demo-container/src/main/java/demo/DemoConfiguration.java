package demo;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.dataaccess.MemoryCatalogEntryRepository;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.catalog.messaging.CatalogInterpretationPublisher;
import demo.common.domain.MemberId;
import demo.common.messaging.MemberMessages.NotificationCandidate;
import demo.common.messaging.MemoryMessageBus;
import demo.common.messaging.MemoryOutbox;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.integration.application.IntegrationApprovalSaga;
import demo.integration.application.IntegrationContributionSaga;
import demo.integration.application.IntegrationCreateHelper;
import demo.integration.application.IntegrationDataMapper;
import demo.integration.application.IntegrationMessageListenerImpl;
import demo.integration.dataaccess.MemoryIntegrationRepository;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.messaging.IntegrationInboundAdapter;
import demo.integration.messaging.IntegrationOutboundAdapter;
import demo.member.application.MemberApplicationServiceImpl;
import demo.member.application.MemberProfitCalculationSaga;
import demo.member.application.NotificationMessageListenerImpl;
import demo.member.application.NotificationProfitCalculationRequestHelper;
import demo.member.application.ports.output.MemberNotificationStore.Delivery;
import demo.member.application.ports.output.MemberNotificationStore.Receipt;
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
import demo.product.messaging.MemoryProductOutbox;
import demo.product.messaging.ProductInboundAdapter;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class DemoConfiguration {
    private DemoConfiguration() {}

    public static DemoRuntime assemble(final Clock clock, final Predicate<Delivery> send,
                                       final Consumer<Receipt> receipts) {
        final var bus = new MemoryMessageBus();
        final var catalogOutbox = new MemoryOutbox();
        final var catalog = new CatalogApplicationServiceImpl(new MemoryCatalogEntryRepository(),
                new CatalogDomainServiceImpl(clock), new CatalogEntryDataMapper());
        final var interpretation = new CatalogInterpretationPublisher(catalogOutbox);

        final var productMessages = new MemoryOutbox();
        final var productOutbox = new MemoryProductOutbox(productMessages);
        final var productRepository = new MemoryProductRepository();
        final var observations = new MemoryObservationRepository();
        final var approvals = new MemoryIntegrationApprovalRepository();
        final var productDomain = new ProductDomainServiceImpl(clock);
        final var productMapper = new ProductDataMapper();
        final var product = new ProductApplicationServiceImpl(productRepository, observations, productDomain, productMapper);
        final var productListener = new ProductMessageListenerImpl(
                new ProductApprovalRequestHelper(productRepository, observations, approvals, productDomain, productOutbox),
                new ProductProfitCalculationRequestHelper(observations, productDomain, productOutbox),
                new ResolutionMessageListenerImpl(observations, productRepository, productMapper, productOutbox));
        final var productInbound = new ProductInboundAdapter(productListener);

        final var integrations = new MemoryIntegrationRepository();
        final var integrationDomain = new IntegrationDomainServiceImpl(clock);
        final var integrationMapper = new IntegrationDataMapper();
        final var integrationListener = new IntegrationMessageListenerImpl(integrations,
                new IntegrationCreateHelper(integrations, integrationDomain, integrationMapper),
                new IntegrationContributionSaga(integrations, integrations, integrationMapper),
                new IntegrationApprovalSaga(integrations, integrations, integrationDomain, integrationMapper));
        final var integrationInbound = new IntegrationInboundAdapter(integrationListener);
        final var integrationOutbound = new IntegrationOutboundAdapter(integrations, bus::enqueue);

        final var opportunities = new MemoryOpportunityStore();
        final var contributionDomain = new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl());
        final var contribution = new ContributionMessageListenerImpl(
                opportunities, opportunities, opportunities, contributionDomain, opportunities);
        final var opportunityInbound = new OpportunityInboundAdapter(contribution);
        final var opportunityOutbound = new OpportunityOutboundAdapter(opportunities, opportunities, bus::enqueue);
        final var profits = new ProfitApplicationService(opportunities);

        final var memberRepository = new MemoryMemberRepository();
        final var notificationRepository = new MemoryNotificationRepository();
        final var members = new MemberApplicationServiceImpl(memberRepository, new MemberDomainServiceImpl(clock));
        final Set<MemberId> deliveryTargets = new HashSet<>();
        final var memberSaga = new MemberProfitCalculationSaga(memberRepository, notificationRepository,
                new NotificationDomainServiceImpl(clock), deliveryTargets::contains);
        final var notifications = new NotificationMessageListenerImpl(
                new NotificationProfitCalculationRequestHelper(memberRepository, notificationRepository), memberSaga);
        final var memberInbound = new MemberNotificationMessageAdapter(notifications, bus::enqueue);
        final var memberResponses = new MemberProfitResponseMessageAdapter(notifications);
        final var memberOutbound = new MemberOutboundAdapter(notificationRepository, bus::enqueue, receipts);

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

        return new DemoRuntime(catalog, product, integrations, opportunities, profits, members, notificationRepository,
                bus, interpretation, memberInbound, deliveryTargets,
                new MemberDeliveryPublisherAdapter(notificationRepository, send),
                List.of(() -> publish(catalogOutbox, bus), () -> publish(productMessages, bus),
                        integrationOutbound::publishPending, opportunityOutbound::publishPending,
                        memberOutbound::publishPending));
    }

    private static void publish(final MemoryOutbox outbox, final MemoryMessageBus bus) {
        for (final var message : outbox.pending()) {
            bus.enqueue(message);
            outbox.markPublished(message.messageId());
        }
    }
}
