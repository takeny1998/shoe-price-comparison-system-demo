package demo.collection.container;

import demo.collection.domain.CollectionDomainService;
import demo.collection.domain.CollectionDomainServiceImpl;
import demo.collection.messaging.listener.memory.CollectionApprovalRequestMemoryListener;
import demo.common.dataaccess.ServiceConfiguration;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageBus;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ComponentScan("demo.collection")
@EnableJpaRepositories("demo.collection.dataaccess.repository")
public class CollectionConfiguration extends ServiceConfiguration {
    public CollectionConfiguration() {
        super("demo.collection.dataaccess.entity");
    }

    // 도메인은 Spring을 모르므로 도메인 서비스만 여기서 빈으로 등록한다.
    @Bean
    CollectionDomainService collectionDomainService(final Clock clock) {
        return new CollectionDomainServiceImpl(clock);
    }

    @Bean
    SmartInitializingSingleton subscriptions(
            final MessageBus bus,
            final CollectionApprovalRequestMemoryListener approvals) {
        return () -> {
            bus.subscribe(CollectionMessages.ApprovalRequest.class, approvals::receive);
        };
    }
}
