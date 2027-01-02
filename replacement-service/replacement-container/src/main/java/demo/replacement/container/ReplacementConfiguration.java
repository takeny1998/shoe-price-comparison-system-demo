package demo.replacement.container;

import demo.common.dataaccess.ServiceConfiguration;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.messaging.listener.memory.CollectionApprovalResponseMemoryListener;
import demo.replacement.messaging.listener.memory.ReplacementRequestMemoryListener;
import demo.replacement.messaging.listener.memory.UpdateResponseMemoryListener;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ComponentScan("demo.replacement")
@EnableJpaRepositories("demo.replacement.dataaccess.repository")
public class ReplacementConfiguration extends ServiceConfiguration {
    public ReplacementConfiguration() {
        super("demo.replacement.dataaccess.entity");
    }

    // 도메인은 Spring을 모르므로 도메인 서비스만 여기서 빈으로 등록한다.
    @Bean
    ReplacementDomainService replacementDomainService(final Clock clock) {
        return new ReplacementDomainServiceImpl(clock);
    }

    @Bean
    SmartInitializingSingleton subscriptions(
            final MessageBus bus,
            final ReplacementRequestMemoryListener requests,
            final UpdateResponseMemoryListener updates,
            final CollectionApprovalResponseMemoryListener approvals) {
        return () -> {
            bus.subscribe(CollectionMessages.ReplacementRequest.class, requests::receive);
            bus.subscribe(MarketMessages.UpdateResponse.class, updates::receive);
            bus.subscribe(CollectionMessages.ApprovalResponse.class, approvals::receive);
        };
    }
}
