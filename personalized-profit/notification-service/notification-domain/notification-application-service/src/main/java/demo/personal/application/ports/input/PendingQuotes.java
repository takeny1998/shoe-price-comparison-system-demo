package demo.personal.application.ports.input;

import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.Notification;
import demo.personal.domain.QuoteRequest;

import lombok.Builder;

import java.util.List;

public interface PendingQuotes {
    @Builder
    record Evaluation(QuoteRequest request, Notification notification) {}

    List<Evaluation> processPending();

    List<Evaluation> processPending(PurchaseOffer currentOffer);
}
