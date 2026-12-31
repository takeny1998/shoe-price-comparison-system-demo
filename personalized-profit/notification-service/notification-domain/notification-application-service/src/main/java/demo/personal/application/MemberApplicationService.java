package demo.personal.application;

import demo.personal.application.ports.input.MemberSettings;
import demo.personal.application.ports.input.QuoteRequestHandler;
import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.MemberRepository.Subscriber;
import demo.personal.application.ports.output.OpportunityRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;

import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Validated
public class MemberApplicationService implements QuoteRequestHandler, MemberSettings {
    private final MemberRepository members;

    private final OpportunityRepository opportunities;

    private final QuoteRequestOutbox requests;

    public MemberApplicationService(MemberRepository members, OpportunityRepository opportunities,
                                    QuoteRequestOutbox requests) {
        this.members = members;
        this.opportunities = opportunities;
        this.requests = requests;
    }

    @Override
    public void update(Change change) {
        members.save(
                Member.builder()
                        .id(change.memberId())
                        .subscribed(change.subscribed())
                        .discountWon(change.discountWon())
                        .minimumProfitWon(change.minimumProfitWon())
                        .deliveryAvailable(change.deliveryAvailable())
                        .build());
    }

    @Override
    public Optional<Submission> request(MarketPrices prices) {
        Opportunity opportunity =
                Opportunity.builder()
                        .id(prices.opportunityId())
                        .buyingWon(prices.buyingWon())
                        .sellingWon(prices.sellingWon())
                        .build();
        Optional<Opportunity> previous = opportunities.find(opportunity.id());
        previous.ifPresent(saved -> saved.requireSamePrices(opportunity));
        if (!opportunity.hasPositiveSpread()) {
            return Optional.empty();
        }

        if (previous.isEmpty()) {
            opportunities.save(opportunity);
        }

        ArrayList<QuoteRequest> accepted = new ArrayList<QuoteRequest>();
        for (Subscriber subscriber : members.findUnrequestedSubscribers(opportunity.id())) {
            QuoteRequest request =
                    QuoteRequest.builder()
                            .opportunity(opportunity)
                            .memberId(subscriber.memberId())
                            .discountWon(subscriber.discountWon())
                            .build();
            requests.enqueue(request);
            accepted.add(request);
        }

        return Optional.of(Submission.builder().opportunity(opportunity).requests(List.copyOf(accepted)).build());
    }
}
