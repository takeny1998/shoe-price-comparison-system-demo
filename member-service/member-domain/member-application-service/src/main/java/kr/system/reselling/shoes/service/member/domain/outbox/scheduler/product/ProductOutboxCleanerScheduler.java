package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductOutboxCleanerScheduler {
    private final ProductOutboxHelper helper;

    @Scheduled(cron = "@midnight")
    public void clean() {
        helper.deleteCompletedTerminalMessages();
    }
}
