package demo.market.container;

import demo.common.dataaccess.ServiceConfiguration;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.market.domain.ComparisonDomainService;
import demo.market.domain.ComparisonDomainServiceImpl;
import demo.market.domain.UpdateDomainService;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.messaging.listener.memory.UpdateConfirmMemoryListener;
import demo.market.messaging.listener.memory.UpdateRequestMemoryListener;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ComponentScan("demo.market")
@EnableJpaRepositories("demo.market.dataaccess.repository")
public class MarketConfiguration extends ServiceConfiguration {
    public MarketConfiguration() {
        super("demo.market.dataaccess.entity");
    }

    // 도메인은 Spring을 모르므로 도메인 서비스만 여기서 빈으로 등록한다.
    @Bean
    UpdateDomainService updateDomainService(final Clock clock) {
        return new UpdateDomainServiceImpl(clock);
    }

    @Bean
    ComparisonDomainService comparisonDomainService(final Clock clock) {
        return new ComparisonDomainServiceImpl(clock);
    }

    @Bean
    SmartInitializingSingleton subscriptions(
            final MessageBus bus,
            final UpdateRequestMemoryListener updates,
            final UpdateConfirmMemoryListener confirms) {
        return () -> {
            bus.subscribe(MarketMessages.UpdateRequest.class, updates::receive);
            bus.subscribe(MarketMessages.CancellationRequest.class, updates::cancel);
            bus.subscribe(MarketMessages.ConfirmRequest.class, confirms::receive);
        };
    }
}
