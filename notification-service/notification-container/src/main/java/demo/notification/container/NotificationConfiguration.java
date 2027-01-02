package demo.notification.container;

import demo.notification.application.MemberApplicationService;
import demo.notification.application.NotificationApplicationService;
import demo.notification.application.outbox.scheduler.DeliveryOutboxScheduler;
import demo.notification.application.outbox.scheduler.QuoteRequestScheduler;
import demo.notification.application.ports.output.message.publisher.DeliveryPublisher;
import demo.notification.dataaccess.adapter.JdbcDeliveryOutbox;
import demo.notification.dataaccess.adapter.JdbcMemberRepository;
import demo.notification.dataaccess.adapter.JdbcNotificationRepository;
import demo.notification.dataaccess.adapter.JdbcOpportunityRepository;
import demo.notification.dataaccess.adapter.JdbcQuoteRequestOutbox;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.NotificationDomainServiceImpl;
import demo.notification.messaging.publisher.SimulatedDeliveryPublisher;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.io.PrintStream;
import java.time.Clock;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement(proxyTargetClass = true)
@Import({
    JdbcMemberRepository.class,
    JdbcOpportunityRepository.class,
    JdbcQuoteRequestOutbox.class,
    JdbcNotificationRepository.class,
    JdbcDeliveryOutbox.class,
    MemberApplicationService.class,
    NotificationApplicationService.class,
    QuoteRequestScheduler.class,
    DeliveryOutboxScheduler.class
})
public class NotificationConfiguration {
    public static AnnotationConfigApplicationContext start(PrintStream output, boolean failFirstDeliveryToA) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(DeliveryPublisher.class,
                () -> new SimulatedDeliveryPublisher(output, failFirstDeliveryToA));
        context.register(NotificationConfiguration.class);
        context.refresh();
        return context;
    }

    @Bean
    NotificationDomainService notificationDomainService() {
        return new NotificationDomainServiceImpl(Clock.systemUTC());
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
        return new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2)
                .addScript("classpath:notification.sql").build();
    }

    @Bean
    JdbcTemplate jdbcTemplate(DataSource source) {
        return new JdbcTemplate(source);
    }

    @Bean
    PlatformTransactionManager transactionManager(DataSource source) {
        return new DataSourceTransactionManager(source);
    }
}
