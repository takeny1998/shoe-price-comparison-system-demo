package demo.collection.container;

import demo.collection.application.CollectionApplicationServiceImpl;
import demo.collection.application.CollectionMessageListenerImpl;
import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxScheduler;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.dataaccess.adapter.CollectionRepositoryImpl;
import demo.collection.dataaccess.adapter.ProductRepositoryImpl;
import demo.collection.dataaccess.adapter.ReplacementApprovalRepositoryImpl;
import demo.collection.dataaccess.adapter.ReplacementOutboxRepositoryImpl;
import demo.collection.dataaccess.mapper.CollectionDataAccessMapper;
import demo.collection.dataaccess.mapper.ProductDataAccessMapper;
import demo.collection.dataaccess.mapper.ReplacementApprovalDataAccessMapper;
import demo.collection.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.collection.dataaccess.repository.CollectionJpaRepository;
import demo.collection.dataaccess.repository.ProductJpaRepository;
import demo.collection.dataaccess.repository.ReplacementApprovalJpaRepository;
import demo.collection.dataaccess.repository.ReplacementOutboxJpaRepository;
import demo.collection.domain.CollectionDomainServiceImpl;
import demo.collection.messaging.listener.memory.CollectionApprovalRequestMemoryListener;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.collection.messaging.publisher.memory.ReplacementApprovalResponseMemoryPublisher;
import demo.collection.messaging.publisher.memory.ReplacementRequestMemoryPublisher;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageBus;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.time.Clock;
import java.util.Map;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement(proxyTargetClass = true)
@EnableJpaRepositories(basePackageClasses = ProductJpaRepository.class)
public class CollectionConfiguration {
    @Bean
    static MethodValidationPostProcessor methodValidation(final ObjectProvider<Validator> validator) {
        final MethodValidationPostProcessor processor = new MethodValidationPostProcessor();
        processor.setValidatorProvider(validator);
        processor.setProxyTargetClass(true);
        return processor;
    }

    @Bean(destroyMethod = "shutdown")
    EmbeddedDatabase dataSource() {
        return new EmbeddedDatabaseBuilder().generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2).build();
    }

    @Bean
    LocalContainerEntityManagerFactoryBean entityManagerFactory(final DataSource dataSource,
            final ValidatorFactory validatorFactory) {
        final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setPackagesToScan("demo.collection.dataaccess.entity");
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop",
                "jakarta.persistence.validation.factory", validatorFactory));
        return factory;
    }

    @Bean
    PlatformTransactionManager transactionManager(final EntityManagerFactory factory) {
        return new JpaTransactionManager(factory);
    }

    @Bean
    ProductRepositoryImpl collectionProducts(
            final ProductJpaRepository repository, final ProductDataAccessMapper mapper) {
        return new ProductRepositoryImpl(repository, mapper);
    }

    @Bean
    CollectionRepositoryImpl collections(
            final CollectionJpaRepository repository, final CollectionDataAccessMapper mapper) {
        return new CollectionRepositoryImpl(repository, mapper);
    }

    @Bean
    ReplacementApprovalRepositoryImpl collectionApprovals(final ReplacementApprovalJpaRepository repository,
                                                          final ReplacementApprovalDataAccessMapper mapper) {
        return new ReplacementApprovalRepositoryImpl(repository, mapper);
    }

    @Bean
    ReplacementOutboxRepositoryImpl collectionReplacementOutbox(final ReplacementOutboxJpaRepository repository,
                                                                final ReplacementOutboxDataAccessMapper mapper) {
        return new ReplacementOutboxRepositoryImpl(repository, mapper);
    }

    @Bean
    ReplacementOutboxHelper collectionReplacementHelper(final ReplacementOutboxRepositoryImpl repository) {
        return new ReplacementOutboxHelper(repository);
    }

    @Bean
    ReplacementRequestMemoryPublisher collectionReplacementRequestMemoryPublisher(
            final MessageBus bus, final CollectionMessagingDataMapper mapper) {
        return new ReplacementRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    ReplacementApprovalResponseMemoryPublisher collectionApprovalResponseMemoryPublisher(
            final MessageBus bus, final CollectionMessagingDataMapper mapper) {
        return new ReplacementApprovalResponseMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    ReplacementOutboxScheduler collectionReplacementOutbound(
            final ReplacementOutboxHelper helper,
            final ReplacementRequestMemoryPublisher requests,
            final ReplacementApprovalResponseMemoryPublisher approvals) {
        return new ReplacementOutboxScheduler(helper, requests, approvals);
    }

    @Bean
    CollectionDomainServiceImpl collectionDomain(final Clock clock) {
        return new CollectionDomainServiceImpl(clock);
    }

    @Bean
    CollectionApplicationServiceImpl collectionService(final ProductRepositoryImpl products,
            final CollectionRepositoryImpl collections, final CollectionDomainServiceImpl domain,
            final CollectionDataMapper mapper, final ReplacementOutboxHelper outbox) {
        return new CollectionApplicationServiceImpl(products, collections, domain, mapper, outbox);
    }

    @Bean
    CollectionMessageListenerImpl collectionListener(final ProductRepositoryImpl products,
            final CollectionRepositoryImpl collections, final ReplacementApprovalRepositoryImpl approvals,
            final CollectionDomainServiceImpl domain, final ReplacementOutboxHelper outbox,
            final CollectionDataMapper mapper, final Clock clock) {
        return new CollectionMessageListenerImpl(products, collections, approvals, domain, outbox, mapper, clock);
    }

    @Bean
    CollectionApprovalRequestMemoryListener collectionApprovalListener(
            final CollectionMessageListener listener, final CollectionMessagingDataMapper mapper) {
        return new CollectionApprovalRequestMemoryListener(listener, mapper);
    }

    @Bean
    SmartInitializingSingleton collectionSubscriptions(final MessageBus bus,
            final CollectionApprovalRequestMemoryListener listener) {
        return () -> bus.subscribe(CollectionMessages.ApprovalRequest.class, listener::receive);
    }

    @Bean
    ReplacementApprovalDataAccessMapper collectionApprovalDataAccessMapper() {
        return new ReplacementApprovalDataAccessMapper();
    }

    @Bean
    ReplacementOutboxDataAccessMapper collectionReplacementOutboxDataAccessMapper() {
        return new ReplacementOutboxDataAccessMapper();
    }

    @Bean
    CollectionDataAccessMapper collectionDataAccessMapper() {
        return new CollectionDataAccessMapper();
    }

    @Bean
    ProductDataAccessMapper productDataAccessMapper() {
        return new ProductDataAccessMapper();
    }

    @Bean
    CollectionDataMapper collectionMapper() {
        return new CollectionDataMapper();
    }

    @Bean
    CollectionMessagingDataMapper collectionMessagingDataMapper() {
        return new CollectionMessagingDataMapper();
    }
}
