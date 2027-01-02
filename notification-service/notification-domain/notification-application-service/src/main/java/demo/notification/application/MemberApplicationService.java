package demo.notification.application;

import demo.notification.application.ports.input.service.MemberSettings;
import demo.notification.application.ports.input.service.QuoteRequestHandler;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.Subscriber;
import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutbox;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Validated
@Service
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
