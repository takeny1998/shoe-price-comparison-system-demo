package demo.personal.application.ports.input;

import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Optional;

public interface QuoteRequestHandler {
    record MarketPrices(@NotBlank String opportunityId, @Positive long buyingWon, @Positive long sellingWon) {}

    record Submission(Opportunity opportunity, List<QuoteRequest> requests) {}

    Optional<Submission> request(@NotNull @Valid MarketPrices prices);
}
