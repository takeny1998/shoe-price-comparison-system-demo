package demo.notification.messaging.publisher;

import demo.notification.application.ports.output.message.publisher.DeliveryPublisher;
import demo.notification.domain.valueobject.Quote;

import java.io.PrintStream;

public final class SimulatedDeliveryPublisher implements DeliveryPublisher {
    private final PrintStream output;

    private boolean failFirstDeliveryToA;

    public SimulatedDeliveryPublisher(PrintStream output, boolean failFirstDeliveryToA) {
        this.output = output;
        this.failFirstDeliveryToA = failFirstDeliveryToA;
    }

    @Override
    public boolean send(Quote.Calculated quote) {
        String member = quote.key().memberId();
        if (failFirstDeliveryToA && member.equals("A")) {
            failFirstDeliveryToA = false;
            output.println("회원 A 모의 전달 실패");
            return false;
        }

        output.printf("회원 %s 모의 전달 완료%n", member);
        return true;
    }
}
