package demo.notification.container;

import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.notification.application.MemberApplicationService;
import demo.notification.application.NotificationApplicationService;
import demo.notification.application.outbox.scheduler.DeliveryOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestScheduler;
import demo.notification.application.ports.input.service.QuoteRequestHandler;
import demo.notification.application.ports.output.message.publisher.DeliveryPublisher;
import demo.notification.dataaccess.adapter.DeliveryOutboxImpl;
import demo.notification.dataaccess.adapter.MemberRepositoryImpl;
import demo.notification.dataaccess.adapter.NotificationRepositoryImpl;
import demo.notification.dataaccess.adapter.OpportunityRepositoryImpl;
import demo.notification.dataaccess.adapter.QuoteRequestOutboxImpl;
import demo.notification.dataaccess.mapper.MemberDataAccessMapper;
import demo.notification.dataaccess.mapper.NotificationDataAccessMapper;
import demo.notification.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.notification.dataaccess.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.repository.MemberJpaRepository;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.NotificationDomainServiceImpl;
import demo.notification.messaging.listener.memory.ProfitFoundMemoryListener;
import demo.notification.messaging.mapper.NotificationMessagingDataMapper;
import demo.notification.messaging.publisher.SimulatedDeliveryPublisher;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.io.PrintStream;
import java.time.Clock;
import java.util.Map;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement(proxyTargetClass = true)
@EnableJpaRepositories(basePackageClasses = MemberJpaRepository.class)
@Import({
    MemberRepositoryImpl.class,
    OpportunityRepositoryImpl.class,
    QuoteRequestOutboxImpl.class,
    NotificationRepositoryImpl.class,
    DeliveryOutboxImpl.class,
    MemberDataAccessMapper.class,
    OpportunityDataAccessMapper.class,
    QuoteRequestDataAccessMapper.class,
    NotificationDataAccessMapper.class,
    MemberApplicationService.class,
    NotificationApplicationService.class,
    QuoteRequestScheduler.class,
    DeliveryOutboxScheduler.class
})
public class NotificationConfiguration {
    public static AnnotationConfigApplicationContext start(
            PrintStream output, boolean failFirstDeliveryToA, MessageBus bus) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(DeliveryPublisher.class,
                () -> new SimulatedDeliveryPublisher(output, failFirstDeliveryToA));
        context.registerBean(MessageBus.class, () -> bus);
        context.register(NotificationConfiguration.class);
        context.refresh();
        return context;
    }

    @Bean
    NotificationDomainService notificationDomainService() {
        return new NotificationDomainServiceImpl(Clock.systemUTC());
    }

    @Bean
    NotificationMessagingDataMapper notificationMessagingDataMapper() {
        return new NotificationMessagingDataMapper();
    }

    @Bean
    ProfitFoundMemoryListener notificationProfitFoundListener(
            QuoteRequestHandler requests, NotificationMessagingDataMapper mapper) {
        return new ProfitFoundMemoryListener(requests, mapper);
    }

    @Bean
    SmartInitializingSingleton notificationSubscriptions(MessageBus bus, ProfitFoundMemoryListener listener) {
        return () -> bus.subscribe(MarketMessages.ProfitFound.class, listener::receive);
    }

    @Bean
    static MethodValidationPostProcessor methodValidation(ObjectProvider<Validator> validator) {
        MethodValidationPostProcessor processor = new MethodValidationPostProcessor();
        processor.setValidatorProvider(validator);
        processor.setProxyTargetClass(true);
        return processor;
    }

    @Bean(destroyMethod = "close")
    ValidatorFactory validatorFactory() {
        return Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    }

    @Bean
    Validator validator(ValidatorFactory factory) {
        return factory.getValidator();
    }

    @Bean(destroyMethod = "shutdown")
    EmbeddedDatabase dataSource() {
        return new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
    }

    @Bean
    JdbcTemplate jdbcTemplate(DataSource source) {
        return new JdbcTemplate(source);
    }

    @Bean
    LocalContainerEntityManagerFactoryBean entityManagerFactory(
            DataSource source, ValidatorFactory validatorFactory) {
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(source);
        factory.setPackagesToScan("demo.notification.dataaccess.entity");
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop",
                "jakarta.persistence.validation.factory", validatorFactory));
        return factory;
    }

    @Bean
    PlatformTransactionManager transactionManager(EntityManagerFactory factory) {
        return new JpaTransactionManager(factory);
    }
}
