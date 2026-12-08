package demo.transaction.memory;

import org.springframework.core.type.AnnotationMetadata;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.aop.framework.autoproxy.DefaultAdvisorAutoProxyCreator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@Import(MemoryTransactionConfiguration.ProxyRegistrar.class)
public class MemoryTransactionConfiguration {
    @Bean
    TransactionAdvisors transactionAdvisors() {
        return new TransactionAdvisors();
    }

    static final class ProxyRegistrar implements ImportBeanDefinitionRegistrar {
        @Override
        public void registerBeanDefinitions(final AnnotationMetadata metadata, final BeanDefinitionRegistry registry) {
            final RootBeanDefinition definition = new RootBeanDefinition(DefaultAdvisorAutoProxyCreator.class);
            definition.getPropertyValues().add("proxyTargetClass", true);
            registry.registerBeanDefinition("memoryTransactionProxyCreator", definition);
        }
    }
}
