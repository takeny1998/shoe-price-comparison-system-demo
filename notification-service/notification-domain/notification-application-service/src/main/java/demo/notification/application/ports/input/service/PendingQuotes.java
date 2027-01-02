package demo.notification.application.ports.input.service;

import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.PurchaseOffer;

import lombok.Builder;

import java.util.List;

public interface PendingQuotes {
    @Builder
    record Evaluation(QuoteRequest request, Notification notification) {}

    List<Evaluation> processPending();

    List<Evaluation> processPending(PurchaseOffer currentOffer);
}
