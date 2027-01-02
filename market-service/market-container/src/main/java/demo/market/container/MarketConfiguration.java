package demo.market.container;

import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.market.application.ComparisonMessageListenerImpl;
import demo.market.application.ItemQueryService;
import demo.market.application.ProfitApplicationService;
import demo.market.application.UpdateMessageListenerImpl;
import demo.market.application.UpdateQueryService;
import demo.market.application.mapper.ComparisonDataMapper;
import demo.market.application.mapper.UpdateDataMapper;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxHelper;
import demo.market.application.outbox.scheduler.comparison.ComparisonOutboxScheduler;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxHelper;
import demo.market.application.outbox.scheduler.notification.NotificationOutboxScheduler;
import demo.market.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.market.application.outbox.scheduler.replacement.ReplacementOutboxScheduler;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.dataaccess.adapter.ComparisonOutboxRepositoryImpl;
import demo.market.dataaccess.adapter.ComparisonRepositoryImpl;
import demo.market.dataaccess.adapter.ItemRepositoryImpl;
import demo.market.dataaccess.adapter.NotificationOutboxRepositoryImpl;
import demo.market.dataaccess.adapter.ProfitRepositoryImpl;
import demo.market.dataaccess.adapter.ReplacementOutboxRepositoryImpl;
import demo.market.dataaccess.adapter.UpdateRepositoryImpl;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.dataaccess.mapper.ComparisonOutboxDataAccessMapper;
import demo.market.dataaccess.mapper.ItemDataAccessMapper;
import demo.market.dataaccess.mapper.NotificationOutboxDataAccessMapper;
import demo.market.dataaccess.mapper.ProfitDataAccessMapper;
import demo.market.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.market.dataaccess.mapper.UpdateDataAccessMapper;
import demo.market.dataaccess.repository.ComparisonJpaRepository;
import demo.market.dataaccess.repository.ComparisonOutboxJpaRepository;
import demo.market.dataaccess.repository.ItemJpaRepository;
import demo.market.dataaccess.repository.NotificationOutboxJpaRepository;
import demo.market.dataaccess.repository.ReplacementOutboxJpaRepository;
import demo.market.dataaccess.repository.UpdateJpaRepository;
import demo.market.domain.ComparisonDomainServiceImpl;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.messaging.listener.memory.UpdateConfirmMemoryListener;
import demo.market.messaging.listener.memory.UpdateRequestMemoryListener;
import demo.market.messaging.mapper.MarketMessagingDataMapper;
import demo.market.messaging.mapper.UpdateMessagingDataMapper;
import demo.market.messaging.publisher.memory.ProfitFoundMemoryPublisher;
import demo.market.messaging.publisher.memory.UpdateResponseMemoryPublisher;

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
@EnableJpaRepositories(basePackageClasses = UpdateJpaRepository.class)
public class MarketConfiguration {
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
        factory.setPackagesToScan("demo.market.dataaccess.entity");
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
    UpdateRepositoryImpl marketUpdates(
            final UpdateJpaRepository repository,
            final UpdateDataAccessMapper updateDataAccessMapper) {
        return new UpdateRepositoryImpl(repository, updateDataAccessMapper);
    }

    @Bean
    ItemRepositoryImpl marketItems(
            final ItemJpaRepository repository,
            final ItemDataAccessMapper itemDataAccessMapper) {
        return new ItemRepositoryImpl(repository, itemDataAccessMapper);
    }

    @Bean
    ReplacementOutboxRepositoryImpl marketUpdateResponses(
            final ReplacementOutboxJpaRepository repository,
            final ReplacementOutboxDataAccessMapper replacementOutboxDataAccessMapper) {
        return new ReplacementOutboxRepositoryImpl(repository, replacementOutboxDataAccessMapper);
    }

    @Bean
    ProfitRepositoryImpl marketProfitRepository(final ComparisonJpaRepository repository) {
        return new ProfitRepositoryImpl(repository);
    }

    @Bean
    ComparisonRepositoryImpl marketComparisonRepository(
            final ComparisonJpaRepository repository, final ComparisonDataAccessMapper mapper) {
        return new ComparisonRepositoryImpl(repository, mapper);
    }

    @Bean
    ComparisonDomainServiceImpl marketComparisonDomain(final Clock clock) {
        return new ComparisonDomainServiceImpl(clock);
    }

    @Bean
    ComparisonMessageListenerImpl marketComparison(
            final UpdateRepositoryImpl updates, final ItemRepositoryImpl items,
            final ComparisonRepositoryImpl comparisons, final ComparisonDomainServiceImpl domain,
            final ComparisonDataMapper mapper, final ComparisonOutboxHelper outbox,
            final NotificationOutboxHelper notificationOutbox) {
        return new ComparisonMessageListenerImpl(
                updates, items, comparisons, domain, mapper, outbox, notificationOutbox);
    }

    @Bean
    ComparisonOutboxDataAccessMapper marketComparisonOutboxDataAccessMapper() {
        return new ComparisonOutboxDataAccessMapper();
    }

    @Bean
    ComparisonOutboxRepositoryImpl marketComparisonOutboxRepository(
            final ComparisonOutboxJpaRepository repository, final ComparisonOutboxDataAccessMapper mapper) {
        return new ComparisonOutboxRepositoryImpl(repository, mapper);
    }

    @Bean
    ComparisonOutboxHelper marketComparisonOutbox(final ComparisonOutboxRepositoryImpl repository) {
        return new ComparisonOutboxHelper(repository);
    }

    @Bean
    ComparisonOutboxScheduler marketComparisonOutbound(
            final ComparisonOutboxHelper outbox, final ComparisonMessageListener comparisons) {
        return new ComparisonOutboxScheduler(outbox, comparisons);
    }

    @Bean
    NotificationOutboxDataAccessMapper marketNotificationOutboxDataAccessMapper() {
        return new NotificationOutboxDataAccessMapper();
    }

    @Bean
    NotificationOutboxRepositoryImpl marketNotificationOutboxRepository(
            final NotificationOutboxJpaRepository repository, final NotificationOutboxDataAccessMapper mapper) {
        return new NotificationOutboxRepositoryImpl(repository, mapper);
    }

    @Bean
    NotificationOutboxHelper marketNotificationOutbox(final NotificationOutboxRepositoryImpl repository) {
        return new NotificationOutboxHelper(repository);
    }

    @Bean
    ProfitFoundMemoryPublisher marketProfitFoundMemoryPublisher(
            final MessageBus bus, final MarketMessagingDataMapper mapper) {
        return new ProfitFoundMemoryPublisher(bus::enqueue, mapper);
    }

    @Bean
    NotificationOutboxScheduler marketNotificationOutbound(
            final NotificationOutboxHelper outbox, final ProfitFoundMemoryPublisher publisher) {
        return new NotificationOutboxScheduler(outbox, publisher);
    }

    @Bean
    ComparisonDataMapper marketComparisonDataMapper() {
        return new ComparisonDataMapper();
    }

    @Bean
    ComparisonDataAccessMapper marketComparisonDataAccessMapper(final ProfitDataAccessMapper mapper) {
        return new ComparisonDataAccessMapper(mapper);
    }

    @Bean
    UpdateDomainServiceImpl marketUpdateDomain(final Clock clock) {
        return new UpdateDomainServiceImpl(clock);
    }

    @Bean
    ReplacementOutboxHelper marketUpdateOutbox(
            final ReplacementOutboxRepositoryImpl updateResponses) {
        return new ReplacementOutboxHelper(
                updateResponses);
    }

    @Bean
    UpdateMessageListenerImpl marketUpdate(
            final UpdateRepositoryImpl updates,
            final ItemRepositoryImpl items,
            final ReplacementOutboxHelper updateOutbox,
            final UpdateDomainServiceImpl updateDomain,
            final ComparisonOutboxHelper comparisonOutbox,
            final UpdateDataMapper updateDataMapper) {
        return new UpdateMessageListenerImpl(
                updates, items, updateOutbox, updateDomain, comparisonOutbox,
                updateDataMapper);
    }

    @Bean
    UpdateRequestMemoryListener marketUpdateRequestListener(
            final MarketMessageListener update,
            final UpdateMessagingDataMapper updateMessagingDataMapper) {
        return new UpdateRequestMemoryListener(update, updateMessagingDataMapper);
    }

    @Bean
    UpdateConfirmMemoryListener marketUpdateConfirmListener(
            final MarketMessageListener update,
            final MarketMessagingDataMapper marketMessagingDataMapper) {
        return new UpdateConfirmMemoryListener(update, marketMessagingDataMapper);
    }

    @Bean
    UpdateResponseMemoryPublisher marketUpdateResponseMemoryPublisher(
            final MessageBus bus,
            final MarketMessagingDataMapper marketMessagingDataMapper) {
        return new UpdateResponseMemoryPublisher(bus::enqueue, marketMessagingDataMapper);
    }

    @Bean
    ReplacementOutboxScheduler marketUpdateOutbound(
            final ReplacementOutboxHelper updateOutbox,
            final UpdateResponseMemoryPublisher updateResponseMemoryPublisher) {
        return new ReplacementOutboxScheduler(
                updateOutbox, updateResponseMemoryPublisher);
    }

    @Bean
    ProfitApplicationService marketProfits(final ProfitRepositoryImpl profitRepository) {
        return new ProfitApplicationService(profitRepository);
    }

    @Bean
    ItemQueryService marketItemQueries(final ItemRepositoryImpl items) {
        return new ItemQueryService(items);
    }

    @Bean
    UpdateQueryService marketUpdateQueries(final UpdateRepositoryImpl updates) {
        return new UpdateQueryService(updates);
    }

    @Bean
    SmartInitializingSingleton marketSubscriptions(
            final MessageBus bus,
            final UpdateRequestMemoryListener updateRequestListener,
            final UpdateConfirmMemoryListener updateConfirmListener) {
        return () -> {
            bus.subscribe(MarketMessages.UpdateRequest.class, updateRequestListener::receive);
            bus.subscribe(MarketMessages.CancellationRequest.class, updateRequestListener::cancel);
            bus.subscribe(MarketMessages.ConfirmRequest.class, updateConfirmListener::receive);
        };
    }

    @Bean
    UpdateDataAccessMapper marketUpdateDataAccessMapper() {
        return new UpdateDataAccessMapper();
    }

    @Bean
    UpdateDataMapper marketUpdateDataMapper() {
        return new UpdateDataMapper();
    }

    @Bean
    UpdateMessagingDataMapper marketUpdateMessagingDataMapper() {
        return new UpdateMessagingDataMapper();
    }

    @Bean
    ReplacementOutboxDataAccessMapper marketReplacementOutboxDataAccessMapper() {
        return new ReplacementOutboxDataAccessMapper();
    }

    @Bean
    ItemDataAccessMapper itemDataAccessMapper() {
        return new ItemDataAccessMapper();
    }

    @Bean
    MarketMessagingDataMapper marketMessagingDataMapper() {
        return new MarketMessagingDataMapper();
    }

    @Bean
    ProfitDataAccessMapper marketProfitDataAccessMapper() {
        return new ProfitDataAccessMapper();
    }
}
