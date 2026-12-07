package demo.product.container;

import demo.common.messaging.MessageBus;
import demo.common.messaging.ProductMessages;
import demo.outbox.OutboxScheduler;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductMessageListenerImpl;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxScheduler;
import demo.product.application.outbox.scheduler.member.MemberOutboxScheduler;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.dataaccess.adapter.IntegrationApprovalRepositoryImpl;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.MemberOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.ObservationRepositoryImpl;
import demo.product.dataaccess.adapter.ProductMemoryTransaction;
import demo.product.dataaccess.adapter.ProductRepositoryImpl;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.messaging.listener.memory.ProductApprovalRequestMemoryListener;
import demo.product.messaging.listener.memory.ProfitCalculationRequestMemoryListener;
import demo.product.messaging.listener.memory.ReintegrationRequestMemoryListener;
import demo.product.messaging.publisher.memory.IntegrationRequestMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductApprovalResponseMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductProfitCalculationResponseMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;

public final class ProductConfiguration {
    private ProductConfiguration() {}

    public static Components assemble(final Clock clock, final Validator validator, final MessageBus bus) {
        final ProductMemoryTransaction productTransaction = new ProductMemoryTransaction();
        final ProductRepositoryImpl products = new ProductRepositoryImpl(productTransaction);
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(productTransaction);
        final IntegrationApprovalRepositoryImpl approvals = new IntegrationApprovalRepositoryImpl(productTransaction);
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(productTransaction);
        final MemberOutboxRepositoryImpl productMemberOutbox = new MemberOutboxRepositoryImpl(productTransaction);
        final IntegrationOutboxHelper productIntegrationHelper = new IntegrationOutboxHelper(productIntegrationOutbox);
        final MemberOutboxHelper productMemberHelper = new MemberOutboxHelper(productMemberOutbox);
        final IntegrationOutboxScheduler integrationOutbound = new IntegrationOutboxScheduler(productIntegrationHelper,
                new IntegrationRequestMemoryPublisher(bus::enqueue), new ProductApprovalResponseMemoryPublisher(bus::enqueue));
        final MemberOutboxScheduler memberOutbound = new MemberOutboxScheduler(
                productMemberHelper, new ProductProfitCalculationResponseMemoryPublisher(bus::enqueue));
        final ProductDomainServiceImpl productDomain = new ProductDomainServiceImpl(clock);
        final ProductDataMapper productMapper = new ProductDataMapper();
        final ProductApplicationServiceImpl product = new ProductApplicationServiceImpl(
                products, observations, productDomain, productMapper, validator, productTransaction);
        final ProductMessageListenerImpl productListener = new ProductMessageListenerImpl(
                new ProductApprovalRequestHelper(products, observations, approvals, productDomain, productIntegrationHelper, productTransaction),
                new ProductProfitCalculationRequestHelper(observations, productDomain, productMemberHelper, productTransaction),
                new ResolutionMessageListenerImpl(observations, products, productMapper, productIntegrationHelper, productTransaction),
                validator);
        final ReintegrationRequestMemoryListener interpretationListener = new ReintegrationRequestMemoryListener(productListener);
        final ProductApprovalRequestMemoryListener productApprovalListener = new ProductApprovalRequestMemoryListener(productListener);
        final ProfitCalculationRequestMemoryListener profitCalculationListener = new ProfitCalculationRequestMemoryListener(productListener);
        bus.subscribe(ProductMessages.CatalogInterpretation.class, interpretationListener::receive);
        bus.subscribe(ProductMessages.ApprovalRequest.class, productApprovalListener::receive);
        bus.subscribe(ProductMessages.ProfitCalculationRequest.class, profitCalculationListener::receive);
        return new Components(product, integrationOutbound, memberOutbound);
    }

    public record Components(ProductApplicationService application, OutboxScheduler integrationOutbox, OutboxScheduler memberOutbox) {}
}
