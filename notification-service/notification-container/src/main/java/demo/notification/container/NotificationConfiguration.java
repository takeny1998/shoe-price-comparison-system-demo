package demo.notification.container;

import demo.common.dataaccess.ServiceConfiguration;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageBus;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.NotificationDomainServiceImpl;
import demo.notification.messaging.listener.memory.ProfitFoundMemoryListener;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@ComponentScan("demo.notification")
@EnableJpaRepositories("demo.notification.dataaccess.repository")
public class NotificationConfiguration extends ServiceConfiguration {
    public NotificationConfiguration() {
        super("demo.notification.dataaccess.entity");
    }

    // 도메인은 Spring을 모르므로 도메인 서비스만 여기서 빈으로 등록한다.
    @Bean
    NotificationDomainService notificationDomainService(final Clock clock) {
        return new NotificationDomainServiceImpl(clock);
    }

    @Bean
    SmartInitializingSingleton subscriptions(
            final MessageBus bus,
            final ProfitFoundMemoryListener profits) {
        return () -> {
            bus.subscribe(MarketMessages.ProfitFound.class, profits::receive);
        };
    }
}
