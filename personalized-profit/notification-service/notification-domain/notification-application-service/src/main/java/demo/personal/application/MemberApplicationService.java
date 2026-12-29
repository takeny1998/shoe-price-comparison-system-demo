package demo.personal.application;

import demo.personal.application.ports.input.MemberSettings;
import demo.personal.application.ports.input.QuoteRequestHandler;
import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.OpportunityRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.validation.annotation.Validated;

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
        members.save(new Member(change.memberId(), change.subscribed(), change.discountWon(),
                change.minimumProfitWon(), change.deliveryAvailable()));
    }

    @Override
    public Optional<Submission> request(MarketPrices prices) {
        var opportunity = new Opportunity(prices.opportunityId(), prices.buyingWon(), prices.sellingWon());
        var previous = opportunities.find(opportunity.id());
        previous.ifPresent(saved -> saved.requireSamePrices(opportunity));
        if (!opportunity.hasPositiveSpread()) {
            return Optional.empty();
        }
        if (previous.isEmpty()) {
            opportunities.save(opportunity);
        }
        var accepted = new ArrayList<QuoteRequest>();
        for (var subscriber : members.findUnrequestedSubscribers(opportunity.id())) {
            var request = new QuoteRequest(opportunity, subscriber.memberId(), subscriber.discountWon());
            requests.enqueue(request);
            accepted.add(request);
        }
        return Optional.of(new Submission(opportunity, List.copyOf(accepted)));
    }
}
