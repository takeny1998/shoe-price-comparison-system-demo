package demo.personal.application.ports.input;

import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Builder;

import java.util.List;
import java.util.Optional;

public interface QuoteRequestHandler {
    @Builder
    record MarketPrices(@NotBlank String opportunityId, @Positive long buyingWon, @Positive long sellingWon) {}

    @Builder
    record Submission(Opportunity opportunity, List<QuoteRequest> requests) {}

    Optional<Submission> request(@NotNull @Valid MarketPrices prices);
}
