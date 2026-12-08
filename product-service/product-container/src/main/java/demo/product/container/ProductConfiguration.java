package demo.product.container;

import demo.transaction.memory.MemoryTransactionConfiguration;
import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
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
import demo.product.dataaccess.mapper.IntegrationApprovalDataAccessMapper;
import demo.product.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.MemberOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.messaging.listener.memory.ProductApprovalRequestMemoryListener;
import demo.product.messaging.listener.memory.ProfitCalculationRequestMemoryListener;
import demo.product.messaging.listener.memory.ReintegrationRequestMemoryListener;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import demo.product.messaging.mapper.ReintegrationRequestMessagingDataMapper;
import demo.product.messaging.publisher.memory.IntegrationRequestMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductApprovalResponseMemoryPublisher;
import demo.product.messaging.publisher.memory.ProductProfitCalculationResponseMemoryPublisher;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.class)
public class ProductConfiguration {

    @Bean
    TransactionManager productTransactionManager(final ProductMemoryTransaction productTransaction) {
        return new MemoryTransactionManager(productTransaction);
    }

    @Bean
    BeanFactoryTransactionAttributeSourceAdvisor productTransactionAdvisor(
            @Qualifier("productTransactionManager") final TransactionManager manager, final TransactionAdvisors advisors) {
        return advisors.constructAdvisor(manager,
                IntegrationOutboxHelper.class,
                MemberOutboxHelper.class,
                ProductApplicationServiceImpl.class,
                ProductApprovalRequestHelper.class,
                ProductProfitCalculationRequestHelper.class,
                ResolutionMessageListenerImpl.class);
    }

    @Bean
    ProductMemoryTransaction productTransaction() {
        return new ProductMemoryTransaction();
    }

    @Bean
    ProductRepositoryImpl productProducts(
            final ProductMemoryTransaction productTransaction,
            final ProductDataAccessMapper productDataAccessMapper) {
        return new ProductRepositoryImpl(productTransaction, productDataAccessMapper);
    }

    @Bean
    ObservationRepositoryImpl productObservations(
            final ProductMemoryTransaction productTransaction,
            final ObservationDataAccessMapper observationDataAccessMapper) {
        return new ObservationRepositoryImpl(productTransaction, observationDataAccessMapper);
    }

    @Bean
    IntegrationApprovalRepositoryImpl productApprovals(
            final ProductMemoryTransaction productTransaction,
            final IntegrationApprovalDataAccessMapper integrationApprovalDataAccessMapper) {
        return new IntegrationApprovalRepositoryImpl(productTransaction, integrationApprovalDataAccessMapper);
    }

    @Bean
    IntegrationOutboxRepositoryImpl productIntegrationOutbox(
            final ProductMemoryTransaction productTransaction,
            final IntegrationOutboxDataAccessMapper integrationOutboxDataAccessMapper) {
        return new IntegrationOutboxRepositoryImpl(productTransaction, integrationOutboxDataAccessMapper);
    }

    @Bean
    MemberOutboxRepositoryImpl productMemberOutbox(
            final ProductMemoryTransaction productTransaction,
            final MemberOutboxDataAccessMapper memberOutboxDataAccessMapper) {
        return new MemberOutboxRepositoryImpl(productTransaction, memberOutboxDataAccessMapper);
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
    IntegrationRequestMemoryPublisher productIntegrationRequestMemoryPublisher(
            final MessageBus bus,
            final ProductMessagingDataMapper productMessagingDataMapper) {
        return new IntegrationRequestMemoryPublisher(bus::enqueue, productMessagingDataMapper);
    }

    @Bean
    ProductApprovalResponseMemoryPublisher productApprovalResponseMemoryPublisher(
            final MessageBus bus,
            final ProductMessagingDataMapper productMessagingDataMapper) {
        return new ProductApprovalResponseMemoryPublisher(bus::enqueue, productMessagingDataMapper);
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
    ProductProfitCalculationResponseMemoryPublisher productProfitCalculationResponseMemoryPublisher(
            final MessageBus bus,
            final ProductMessagingDataMapper productMessagingDataMapper) {
        return new ProductProfitCalculationResponseMemoryPublisher(bus::enqueue, productMessagingDataMapper);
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
            final Validator validator) {
        return new ProductApplicationServiceImpl(
                products, observations, productDomain, productMapper, validator);
    }

    @Bean
    ProductApprovalRequestHelper productApprovalRequestHelper(
            final ProductRepositoryImpl products,
            final ObservationRepositoryImpl observations,
            final IntegrationApprovalRepositoryImpl approvals,
            final ProductDomainServiceImpl productDomain,
            final IntegrationOutboxHelper productIntegrationHelper,
            final ProductDataMapper productDataMapper) {
        return new ProductApprovalRequestHelper(
                products, observations, approvals, productDomain, productIntegrationHelper, productDataMapper);
    }

    @Bean
    ProductProfitCalculationRequestHelper productProfitCalculationRequestHelper(
            final ObservationRepositoryImpl observations,
            final ProductDomainServiceImpl productDomain,
            final MemberOutboxHelper productMemberHelper,
            final ProductDataMapper productDataMapper) {
        return new ProductProfitCalculationRequestHelper(
                observations, productDomain, productMemberHelper, productDataMapper);
    }

    @Bean
    ResolutionMessageListenerImpl productResolutionMessageListenerImpl(
            final ObservationRepositoryImpl observations,
            final ProductRepositoryImpl products,
            final ProductDataMapper productMapper,
            final IntegrationOutboxHelper productIntegrationHelper) {
        return new ResolutionMessageListenerImpl(
                observations, products, productMapper, productIntegrationHelper);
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
    ReintegrationRequestMemoryListener productInterpretationListener(
            final ProductMessageListenerImpl productListener,
            final ReintegrationRequestMessagingDataMapper reintegrationRequestMessagingDataMapper) {
        return new ReintegrationRequestMemoryListener(productListener, reintegrationRequestMessagingDataMapper);
    }

    @Bean
    ProductApprovalRequestMemoryListener productApprovalListener(
            final ProductMessageListenerImpl productListener,
            final ProductMessagingDataMapper productMessagingDataMapper) {
        return new ProductApprovalRequestMemoryListener(productListener, productMessagingDataMapper);
    }

    @Bean
    ProfitCalculationRequestMemoryListener productProfitCalculationListener(
            final ProductMessageListenerImpl productListener,
            final ProductMessagingDataMapper productMessagingDataMapper) {
        return new ProfitCalculationRequestMemoryListener(productListener, productMessagingDataMapper);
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

    @Bean
    IntegrationApprovalDataAccessMapper productIntegrationApprovalDataAccessMapper() {
        return new IntegrationApprovalDataAccessMapper();
    }

    @Bean
    IntegrationOutboxDataAccessMapper productIntegrationOutboxDataAccessMapper() {
        return new IntegrationOutboxDataAccessMapper();
    }

    @Bean
    MemberOutboxDataAccessMapper productMemberOutboxDataAccessMapper() {
        return new MemberOutboxDataAccessMapper();
    }

    @Bean
    ObservationDataAccessMapper productObservationDataAccessMapper() {
        return new ObservationDataAccessMapper();
    }

    @Bean
    ProductDataAccessMapper productDataAccessMapper() {
        return new ProductDataAccessMapper();
    }

    @Bean
    ProductMessagingDataMapper productMessagingDataMapper() {
        return new ProductMessagingDataMapper();
    }

    @Bean
    ReintegrationRequestMessagingDataMapper productReintegrationRequestMessagingDataMapper() {
        return new ReintegrationRequestMessagingDataMapper();
    }
}
