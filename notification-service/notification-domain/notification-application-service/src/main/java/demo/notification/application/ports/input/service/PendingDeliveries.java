package demo.notification.application.ports.input.service;

import demo.notification.domain.entity.QuoteRequest.Key;

import java.util.List;

public interface PendingDeliveries {
    List<Key> deliverPending();
}
