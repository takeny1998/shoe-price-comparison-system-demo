package demo.shoes.opportunity.domain;

import demo.shoes.opportunity.domain.MarketQuote.Price;
import demo.shoes.opportunity.domain.MarketQuote.Side;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Release 시점에 내부 상태로부터 구성한 합성 수익 후보. 운영 혜택·수수료·수익 공식은 포함하지 않는다. */
public record OpportunitySnapshot(List<Price> prices) {
    public OpportunitySnapshot { prices = List.copyOf(prices); }

    public enum Status { CANDIDATE, MISSING_MARKET_SIDE, MIXED_CURRENCY, NON_POSITIVE }
    public record Candidate(Price buying, Price selling, long grossDifference) {}
    public record Evaluation(List<Price> prices, Status status, Optional<Candidate> candidate) {}

    public OpportunitySnapshot at(Instant time) {
        return new OpportunitySnapshot(prices.stream().filter(price -> price.isValidAt(time)).toList());
    }

    public Evaluation evaluate() {
        var buying = prices.stream().filter(p -> p.slot().side() == Side.BUY)
                .min(Comparator.comparingLong(Price::amount));
        var selling = prices.stream().filter(p -> p.slot().side() == Side.SELL)
                .max(Comparator.comparingLong(Price::amount));
        if (buying.isEmpty() || selling.isEmpty()) {
            return new Evaluation(prices, Status.MISSING_MARKET_SIDE, Optional.empty());
        }
        if (!prices.stream().allMatch(p -> p.currency().equals(buying.get().currency()))) {
            return new Evaluation(prices, Status.MIXED_CURRENCY, Optional.empty());
        }
        long spread = selling.get().amount() - buying.get().amount();
        if (spread <= 0) {
            return new Evaluation(prices, Status.NON_POSITIVE, Optional.empty());
        }
        return new Evaluation(prices, Status.CANDIDATE,
                Optional.of(new Candidate(buying.get(), selling.get(), spread)));
    }
}
