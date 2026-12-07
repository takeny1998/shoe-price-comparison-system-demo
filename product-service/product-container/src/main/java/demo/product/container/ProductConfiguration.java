package demo.product.container;

import demo.common.messaging.MessageBus;
import demo.common.messaging.ProductMessages;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.ProductApprovalRequestHelper;
import demo.product.application.ProductMessageListenerImpl;
import demo.product.application.ProductProfitCalculationRequestHelper;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxScheduler;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.application.outbox.scheduler.member.MemberOutboxScheduler;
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
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ProductConfiguration {

    @Bean
    ProductMemoryTransaction productTransaction() {
        return new ProductMemoryTransaction();
    }

    @Bean
    ProductRepositoryImpl productProducts(final ProductMemoryTransaction productTransaction) {
        return new ProductRepositoryImpl(productTransaction);
    }

    @Bean
    ObservationRepositoryImpl productObservations(final ProductMemoryTransaction productTransaction) {
        return new ObservationRepositoryImpl(productTransaction);
    }

    @Bean
    IntegrationApprovalRepositoryImpl productApprovals(final ProductMemoryTransaction productTransaction) {
        return new IntegrationApprovalRepositoryImpl(productTransaction);
    }

    @Bean
    IntegrationOutboxRepositoryImpl productIntegrationOutbox(final ProductMemoryTransaction productTransaction) {
        return new IntegrationOutboxRepositoryImpl(productTransaction);
    }

    @Bean
    MemberOutboxRepositoryImpl productMemberOutbox(final ProductMemoryTransaction productTransaction) {
        return new MemberOutboxRepositoryImpl(productTransaction);
    }

    @Bean
    IntegrationOutboxHelper productIntegrationHelper(final IntegrationOutboxRepositoryImpl productIntegrationOutbox) {
        return new IntegrationOutboxHelper(productIntegrationOutbox);
    }

    @Bean
    MemberOutboxHelper productMemberHelper(final MemberOutboxRepositoryImpl productMemberOutbox) {
        return new MemberOutboxHelper(productMemberOutbox);
    }

    @Bean
    IntegrationRequestMemoryPublisher productIntegrationRequestMemoryPublisher(final MessageBus bus) {
        return new IntegrationRequestMemoryPublisher(bus::enqueue);
    }

    @Bean
    ProductApprovalResponseMemoryPublisher productApprovalResponseMemoryPublisher(final MessageBus bus) {
        return new ProductApprovalResponseMemoryPublisher(bus::enqueue);
    }

    @Bean
    IntegrationOutboxScheduler productIntegrationOutbound(
            final IntegrationOutboxHelper productIntegrationHelper,
            final IntegrationRequestMemoryPublisher integrationRequestMemoryPublisher,
            final ProductApprovalResponseMemoryPublisher productApprovalResponseMemoryPublisher) {
        return new IntegrationOutboxScheduler(
                productIntegrationHelper, integrationRequestMemoryPublisher,
                productApprovalResponseMemoryPublisher);
    }

    @Bean
    ProductProfitCalculationResponseMemoryPublisher productProfitCalculationResponseMemoryPublisher(final MessageBus bus) {
        return new ProductProfitCalculationResponseMemoryPublisher(bus::enqueue);
    }

    @Bean
    MemberOutboxScheduler productMemberOutbound(
            final MemberOutboxHelper productMemberHelper,
            final ProductProfitCalculationResponseMemoryPublisher productProfitCalculationResponseMemoryPublisher) {
        return new MemberOutboxScheduler(productMemberHelper, productProfitCalculationResponseMemoryPublisher);
    }

    @Bean
    ProductDomainServiceImpl productDomain(final Clock clock) {
        return new ProductDomainServiceImpl(clock);
    }

    @Bean
    ProductDataMapper productMapper() {
        return new ProductDataMapper();
    }

    @Bean
    ProductApplicationServiceImpl productProduct(
            final ProductRepositoryImpl products,
            final ObservationRepositoryImpl observations,
            final ProductDomainServiceImpl productDomain,
            final ProductDataMapper productMapper,
            final Validator validator,
            final ProductMemoryTransaction productTransaction) {
        return new ProductApplicationServiceImpl(
                products, observations, productDomain, productMapper, validator, productTransaction);
    }

    @Bean
    ProductApprovalRequestHelper productApprovalRequestHelper(
            final ProductRepositoryImpl products,
            final ObservationRepositoryImpl observations,
            final IntegrationApprovalRepositoryImpl approvals,
            final ProductDomainServiceImpl productDomain,
            final IntegrationOutboxHelper productIntegrationHelper,
            final ProductMemoryTransaction productTransaction) {
        return new ProductApprovalRequestHelper(
                products, observations, approvals, productDomain, productIntegrationHelper, productTransaction);
    }

    @Bean
    ProductProfitCalculationRequestHelper productProfitCalculationRequestHelper(
            final ObservationRepositoryImpl observations,
            final ProductDomainServiceImpl productDomain,
            final MemberOutboxHelper productMemberHelper,
            final ProductMemoryTransaction productTransaction) {
        return new ProductProfitCalculationRequestHelper(
                observations, productDomain, productMemberHelper, productTransaction);
    }

    @Bean
    ResolutionMessageListenerImpl productResolutionMessageListenerImpl(
            final ObservationRepositoryImpl observations,
            final ProductRepositoryImpl products,
            final ProductDataMapper productMapper,
            final IntegrationOutboxHelper productIntegrationHelper,
            final ProductMemoryTransaction productTransaction) {
        return new ResolutionMessageListenerImpl(
                observations, products, productMapper, productIntegrationHelper, productTransaction);
    }

    @Bean
    ProductMessageListenerImpl productListener(
            final ProductApprovalRequestHelper productApprovalRequestHelper,
            final ProductProfitCalculationRequestHelper productProfitCalculationRequestHelper,
            final ResolutionMessageListenerImpl resolutionMessageListenerImpl,
            final Validator validator) {
        return new ProductMessageListenerImpl(
                productApprovalRequestHelper, productProfitCalculationRequestHelper,
                resolutionMessageListenerImpl, validator);
    }

    @Bean
    ReintegrationRequestMemoryListener productInterpretationListener(final ProductMessageListenerImpl productListener) {
        return new ReintegrationRequestMemoryListener(productListener);
    }

    @Bean
    ProductApprovalRequestMemoryListener productApprovalListener(final ProductMessageListenerImpl productListener) {
        return new ProductApprovalRequestMemoryListener(productListener);
    }

    @Bean
    ProfitCalculationRequestMemoryListener productProfitCalculationListener(final ProductMessageListenerImpl productListener) {
        return new ProfitCalculationRequestMemoryListener(productListener);
    }

    @Bean
    SmartInitializingSingleton productSubscriptions(
            final MessageBus bus,
            final ReintegrationRequestMemoryListener interpretationListener,
            final ProductApprovalRequestMemoryListener productApprovalListener,
            final ProfitCalculationRequestMemoryListener profitCalculationListener) {
        return () -> {
            bus.subscribe(ProductMessages.CatalogInterpretation.class, interpretationListener::receive);
            bus.subscribe(ProductMessages.ApprovalRequest.class, productApprovalListener::receive);
            bus.subscribe(ProductMessages.ProfitCalculationRequest.class, profitCalculationListener::receive);
        };
    }
}
