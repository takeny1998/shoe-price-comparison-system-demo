package demo.replacement.container;

import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.replacement.application.ReplacementApplicationServiceImpl;
import demo.replacement.application.ReplacementApprovalSaga;
import demo.replacement.application.ReplacementMessageListenerImpl;
import demo.replacement.application.ReplacementSagaHelper;
import demo.replacement.application.ReplacementUpdateSaga;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxScheduler;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxScheduler;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.dataaccess.adapter.CollectionOutboxRepositoryImpl;
import demo.replacement.dataaccess.adapter.MarketOutboxRepositoryImpl;
import demo.replacement.dataaccess.adapter.ReplacementRepositoryImpl;
import demo.replacement.dataaccess.mapper.CollectionOutboxDataAccessMapper;
import demo.replacement.dataaccess.mapper.MarketOutboxDataAccessMapper;
import demo.replacement.dataaccess.mapper.ReplacementDataAccessMapper;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.messaging.listener.memory.CollectionApprovalResponseMemoryListener;
import demo.replacement.messaging.listener.memory.ReplacementRequestMemoryListener;
import demo.replacement.messaging.listener.memory.UpdateResponseMemoryListener;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import demo.replacement.messaging.publisher.memory.CollectionRequestMemoryPublisher;
import demo.replacement.messaging.publisher.memory.MarketRequestMemoryPublisher;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import demo.replacement.dataaccess.repository.CollectionOutboxJpaRepository;
import demo.replacement.dataaccess.repository.MarketOutboxJpaRepository;
import demo.replacement.dataaccess.repository.ReplacementFlowJpaRepository;
import demo.replacement.dataaccess.repository.ReplacementJpaRepository;
import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement(proxyTargetClass = true)
@EnableJpaRepositories(basePackageClasses = ReplacementJpaRepository.class)
public class ReplacementConfiguration {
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
        factory.setPackagesToScan("demo.replacement.dataaccess.entity");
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
    ReplacementRepositoryImpl replacements(final ReplacementJpaRepository repository, final ReplacementFlowJpaRepository flows, final ReplacementDataAccessMapper mapper) {
        return new ReplacementRepositoryImpl(repository, flows, mapper);
    }

    @Bean
    MarketOutboxRepositoryImpl replacementMarketOutbox(final MarketOutboxJpaRepository repository, final MarketOutboxDataAccessMapper mapper) {
        return new MarketOutboxRepositoryImpl(repository, mapper);
    }

    @Bean
    CollectionOutboxRepositoryImpl replacementCollectionOutbox(final CollectionOutboxJpaRepository repository,
                                                               final CollectionOutboxDataAccessMapper mapper) {
        return new CollectionOutboxRepositoryImpl(repository, mapper);
    }

    @Bean
    ReplacementDomainServiceImpl replacementDomain(final Clock clock) {
        return new ReplacementDomainServiceImpl(clock);
    }

    @Bean
    ReplacementDataMapper replacementMapper() {
        return new ReplacementDataMapper();
    }

    @Bean
    MarketOutboxHelper replacementMarketHelper(final MarketOutboxRepositoryImpl repository) {
        return new MarketOutboxHelper(repository);
    }

    @Bean
    CollectionOutboxHelper replacementCollectionHelper(final CollectionOutboxRepositoryImpl repository) {
        return new CollectionOutboxHelper(repository);
    }

    @Bean
    ReplacementSagaHelper replacementSagaHelper(final ReplacementRepositoryImpl repository) {
        return new ReplacementSagaHelper(repository);
    }

    @Bean
    ReplacementUpdateSaga replacementUpdateSaga(final ReplacementRepositoryImpl repository, final MarketOutboxHelper market,
            final CollectionOutboxHelper collection, final ReplacementDomainServiceImpl domain,
            final ReplacementDataMapper mapper, final ReplacementSagaHelper sagaHelper) {
        return new ReplacementUpdateSaga(repository, market, collection, domain, mapper, sagaHelper);
    }

    @Bean
    ReplacementApprovalSaga replacementApprovalSaga(final ReplacementRepositoryImpl repository, final MarketOutboxHelper market,
            final CollectionOutboxHelper collection, final ReplacementDomainServiceImpl domain,
            final ReplacementDataMapper mapper, final ReplacementSagaHelper sagaHelper) {
        return new ReplacementApprovalSaga(repository, market, collection, domain, mapper, sagaHelper);
    }

    @Bean
    ReplacementMessageListenerImpl replacementListener(final ReplacementRepositoryImpl repository,
            final ReplacementDomainServiceImpl domain, final ReplacementDataMapper mapper, final MarketOutboxHelper market,
            final ReplacementUpdateSaga update, final ReplacementApprovalSaga approval) {
        return new ReplacementMessageListenerImpl(repository, domain, mapper, market, update, approval);
    }

    @Bean
    ReplacementRequestMemoryListener replacementRequestListener(final ReplacementMessageListener listener,
                                                               final ReplacementMessagingDataMapper mapper) {
        return new ReplacementRequestMemoryListener(listener, mapper);
    }

    @Bean
    UpdateResponseMemoryListener replacementUpdateResponseListener(final ReplacementMessageListener listener,
                                                                 final ReplacementMessagingDataMapper mapper) {
        return new UpdateResponseMemoryListener(listener, mapper);
    }

    @Bean
    CollectionApprovalResponseMemoryListener replacementApprovalResponseListener(final ReplacementMessageListener listener,
                                                                                final ReplacementMessagingDataMapper mapper) {
        return new CollectionApprovalResponseMemoryListener(listener, mapper);
    }

    @Bean
    MarketRequestMemoryPublisher replacementMarketPublisher(final MessageBus bus, final ReplacementMessagingDataMapper mapper) {
        return new MarketRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    CollectionRequestMemoryPublisher replacementCollectionPublisher(final MessageBus bus, final ReplacementMessagingDataMapper mapper) {
        return new CollectionRequestMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    MarketOutboxScheduler replacementMarketOutbound(final MarketOutboxHelper helper, final MarketRequestMemoryPublisher publisher) {
        return new MarketOutboxScheduler(helper, publisher);
    }

    @Bean
    CollectionOutboxScheduler replacementCollectionOutbound(final CollectionOutboxHelper helper, final CollectionRequestMemoryPublisher publisher) {
        return new CollectionOutboxScheduler(helper, publisher);
    }

    @Bean
    ReplacementApplicationServiceImpl replacementApplication(final ReplacementRepositoryImpl repository, final ReplacementDataMapper mapper) {
        return new ReplacementApplicationServiceImpl(repository, mapper);
    }

    @Bean
    SmartInitializingSingleton replacementSubscriptions(final MessageBus bus, final ReplacementRequestMemoryListener requests,
            final UpdateResponseMemoryListener updates, final CollectionApprovalResponseMemoryListener approvals) {
        return () -> {
            bus.subscribe(CollectionMessages.ReplacementRequest.class, requests::receive);
            bus.subscribe(MarketMessages.UpdateResponse.class, updates::receive);
            bus.subscribe(CollectionMessages.ApprovalResponse.class, approvals::receive);
        };
    }

    @Bean
    MarketOutboxDataAccessMapper replacementMarketDataAccessMapper() {
        return new MarketOutboxDataAccessMapper();
    }

    @Bean
    CollectionOutboxDataAccessMapper replacementCollectionDataAccessMapper() {
        return new CollectionOutboxDataAccessMapper();
    }

    @Bean
    ReplacementDataAccessMapper replacementDataAccessMapper() {
        return new ReplacementDataAccessMapper();
    }

    @Bean
    ReplacementMessagingDataMapper replacementMessagingDataMapper() {
        return new ReplacementMessagingDataMapper();
    }
}
