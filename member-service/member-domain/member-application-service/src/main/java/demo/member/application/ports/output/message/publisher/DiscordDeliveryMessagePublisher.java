package demo.member.application.ports.output.message.publisher;

import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;

public interface DiscordDeliveryMessagePublisher {
    boolean publish(Delivery delivery);
}
