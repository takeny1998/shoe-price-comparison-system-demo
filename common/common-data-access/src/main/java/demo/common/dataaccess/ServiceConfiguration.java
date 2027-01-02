package demo.common.dataaccess;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.util.Map;

import javax.sql.DataSource;

/** 네 서비스가 똑같이 쓰는 기술 설정. 서비스마다 상속해 DB를 따로 만든다. */
@EnableTransactionManagement(proxyTargetClass = true)
@RequiredArgsConstructor
public abstract class ServiceConfiguration {
    private final String entityPackage;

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
        factory.setPackagesToScan(entityPackage);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop",
                "jakarta.persistence.validation.factory", validatorFactory));
        return factory;
    }

    @Bean
    PlatformTransactionManager transactionManager(final EntityManagerFactory factory) {
        return new JpaTransactionManager(factory);
    }

    @Bean(destroyMethod = "close")
    ValidatorFactory validatorFactory() {
        return Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();
    }

    @Bean
    Validator validator(final ValidatorFactory factory) {
        return factory.getValidator();
    }

    @Bean
    static MethodValidationPostProcessor methodValidation(final ObjectProvider<Validator> validator) {
        final MethodValidationPostProcessor processor = new MethodValidationPostProcessor();
        processor.setValidatorProvider(validator);
        processor.setProxyTargetClass(true);
        return processor;
    }
}
