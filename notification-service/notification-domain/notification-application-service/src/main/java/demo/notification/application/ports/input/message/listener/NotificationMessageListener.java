package demo.notification.application.ports.input.message.listener;

import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;

import lombok.Builder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.Optional;

public interface NotificationMessageListener {
    @Builder
    record MarketPrices(@NotBlank String opportunityId, @Positive long buyingWon, @Positive long sellingWon) {}

    @Builder
    record Submission(Opportunity opportunity, List<QuoteRequest> requests) {}

    Optional<Submission> request(@NotNull @Valid MarketPrices prices);
}
