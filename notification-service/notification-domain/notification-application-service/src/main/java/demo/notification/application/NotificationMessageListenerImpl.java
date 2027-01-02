package demo.notification.application;

import demo.notification.application.mapper.NotificationDataMapper;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.Subscriber;
import demo.notification.application.ports.output.repository.OpportunityRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class NotificationMessageListenerImpl implements NotificationMessageListener {
    private final MemberRepository members;

    private final OpportunityRepository opportunities;

    private final QuoteRequestOutboxRepository requests;

    private final NotificationDataMapper mapper;

    @Override
    public Optional<Submission> request(final MarketPrices prices) {
        final Opportunity opportunity = mapper.toOpportunity(prices);
        final Optional<Opportunity> previous = opportunities.find(opportunity.id());
        previous.ifPresent(saved -> saved.requireSamePrices(opportunity));
        if (!opportunity.hasPositiveSpread()) {
            return Optional.empty();
        }

        if (previous.isEmpty()) {
            opportunities.save(opportunity);
        }

        final List<QuoteRequest> accepted = new ArrayList<>();
        for (final Subscriber subscriber : members.findUnrequestedSubscribers(opportunity.id())) {
            final QuoteRequest request = mapper.toQuoteRequest(opportunity, subscriber);
            requests.enqueue(request);
            accepted.add(request);
        }

        return Optional.of(Submission.builder().opportunity(opportunity).requests(List.copyOf(accepted)).build());
    }
}
