package demo.notification.messaging.publisher;

import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.domain.valueobject.Quote;

import java.io.PrintStream;

public final class SimulatedDeliveryPublisher implements DeliveryMessagePublisher {
    private final PrintStream output;

    private boolean failFirstDeliveryToA;

    public SimulatedDeliveryPublisher(final PrintStream output, final boolean failFirstDeliveryToA) {
        this.output = output;
        this.failFirstDeliveryToA = failFirstDeliveryToA;
    }

    @Override
    public boolean send(final Quote.Calculated quote) {
        final String member = quote.key().memberId();
        if (failFirstDeliveryToA && member.equals("A")) {
            failFirstDeliveryToA = false;
            output.println("회원 A 모의 전달 실패");
            return false;
        }

        output.printf("회원 %s 모의 전달 완료%n", member);
        return true;
    }
}
