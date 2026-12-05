package demo.runner;

import demo.catalog.application.CatalogInput;
import demo.catalog.application.CatalogService;
import demo.catalog.domain.CatalogBinding;
import demo.integration.application.PublicationInput;
import demo.integration.application.PublicationService;
import demo.integration.domain.PublicationRound;
import demo.member.application.MemberInput;
import demo.member.application.MemberService;
import demo.member.application.MemberService.DeliveryIntent;
import demo.member.application.MemberInput.Key;
import demo.member.domain.MemberNotification;
import demo.member.domain.MemberNotification.Rule;
import demo.opportunity.application.CatalogIdentityLookup;
import demo.opportunity.application.OpportunityInput;
import demo.opportunity.application.OpportunityCommands;
import demo.opportunity.application.OpportunityInput.ReleaseResult;
import demo.opportunity.application.OpportunityQuery;
import demo.opportunity.domain.MarketBook.ListingIdentity;
import demo.opportunity.domain.MarketBook.MarketQuote;
import demo.opportunity.domain.MarketBook.Status;
import demo.product.application.ProductInput;
import demo.product.application.ProductService;
import demo.product.domain.Observation;
import demo.product.domain.Observation.Rejection;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

final class DemoRuntime {
    private record Step(String name, String key, Runnable deliver) {}

    private final ArrayDeque<Step> queue = new ArrayDeque<>();
    private final Map<String, CatalogBinding> bindings = new LinkedHashMap<>();
    private final Map<String, Observation> observations = new LinkedHashMap<>();
    private final Map<String, String> currentObservations = new LinkedHashMap<>();
    private final Map<String, PublicationRound> rounds = new LinkedHashMap<>();
    private final Map<Key, MemberNotification> notifications = new LinkedHashMap<>();

    final Map<String, Set<Rejection>> approvals = new LinkedHashMap<>();
    final Map<String, ReleaseResult> releaseResults = new LinkedHashMap<>();
    final List<DeliveryIntent> sends = new ArrayList<>();
    final MemoryOpportunityStore market = new MemoryOpportunityStore();

    boolean failNextNotice;
    boolean failFirstDeliveryToA;

    final CatalogInput catalog = new CatalogService(new CatalogService.Store() {
        public Optional<CatalogBinding> find(String listing) {
            return Optional.ofNullable(bindings.get(listing));
        }

        public void save(String listing, CatalogBinding binding) {
            bindings.put(listing, binding);
        }
    });

    private final CatalogIdentityLookup catalogIdentities = listing -> catalog.resolve(listing)
            .map(binding -> new ListingIdentity(binding.variant(), binding.generation()));

    final ProductInput product = new ProductService(new ProductService.Store() {
        public Optional<Observation> find(String eventId) {
            return Optional.ofNullable(observations.get(eventId));
        }

        public Optional<Observation> current(String listing) {
            return find(currentObservations.get(listing));
        }

        public void save(Observation observation, boolean makeCurrent) {
            var raw = observation.raw();
            observations.put(raw.eventId(), observation);
            if (makeCurrent) {
                currentObservations.put(raw.listing(), raw.eventId());
            }
        }
    }, request -> switch (request.condition()) {
        case "가상-높음" -> OptionalInt.of(7000);
        case "가상-낮음" -> OptionalInt.of(2000);
        default -> OptionalInt.empty();
    });

    final PublicationInput publication = new PublicationService(new PublicationService.Store() {
        public Optional<PublicationRound> find(String roundId) {
            return Optional.ofNullable(rounds.get(roundId));
        }

        public void commit(PublicationRound round, Optional<PublicationService.Request> request) {
            rounds.put(round.input().roundId(), round);
            request.ifPresent(DemoRuntime.this::queuePublication);
        }
    });

    private final OpportunityInput opportunities;
    final OpportunityQuery query;
    final MemberInput member;

    DemoRuntime(Clock clock, List<Rule> rules) {
        opportunities = new OpportunityCommands(market, catalogIdentities, clock);
        query = new OpportunityQuery(market, catalogIdentities, clock);
        var members = List.copyOf(rules);
        member = new MemberService(new MemberService.Store() {
            public List<Rule> members() {
                return members;
            }

            public Optional<MemberNotification> find(Key key) {
                return Optional.ofNullable(notifications.get(key));
            }

            public void commit(Key key, MemberNotification notification, Optional<MemberService.Task> task) {
                notifications.put(key, notification);
                task.ifPresent(DemoRuntime.this::queueMember);
            }
        });
    }

    Observation reinterpret(String listing) {
        var identity = catalog.resolve(listing)
                .map(binding -> new Observation.Identity(binding.variant(), binding.generation()))
                .orElse(null);
        return product.reinterpret(listing, identity);
    }

    boolean start(String roundId, Observation observation) {
        var raw = observation.raw();
        var identity = product.contributionIdentity(observation);
        if (identity.isEmpty()) {
            return false;
        }
        var identified = identity.get();
        var side = raw.side() == Observation.Side.BUY ? PublicationRound.Side.BUY : PublicationRound.Side.SELL;
        publication.start(new PublicationRound.Input(roundId, raw.listing(), identified.variant(), identified.generation(),
                raw.eventId(), observation.revision(), side, raw.price(), raw.observedAt(), raw.validUntil()));
        return true;
    }

    Optional<PublicationRound.Stage> stage(String roundId) {
        return Optional.ofNullable(rounds.get(roundId)).map(PublicationRound::stage);
    }

    Optional<Observation> observation(String eventId) {
        return Optional.ofNullable(observations.get(eventId));
    }

    MemberNotification notification(Key key) {
        return Optional.ofNullable(notifications.get(key)).orElseThrow();
    }

    OpportunityQuery queryAt(Instant instant) {
        return new OpportunityQuery(market, catalogIdentities, Clock.fixed(instant, ZoneOffset.UTC));
    }

    void queuePublication(PublicationService.Request request) {
        switch (request) {
            case PublicationService.Contribute(var input) -> enqueue("기여 요청", input.roundId(), () -> {
                var side = input.side() == PublicationRound.Side.BUY ? demo.opportunity.domain.MarketBook.Side.BUY
                        : demo.opportunity.domain.MarketBook.Side.SELL;
                var quote = new MarketQuote(input.listing(), input.variant(), input.generation(), input.observationId(),
                        input.revision(), side, input.price(), input.observedAt(), input.validUntil());
                var status = opportunities.contribute(input.roundId(), quote);
                enqueue("기여 응답", input.roundId(),
                        () -> publication.onContribution(input.roundId(), status == Status.APPLIED));
            });
            case PublicationService.CheckApproval(var roundId, var listing, var observationId, var revision) ->
                    enqueue("승인 요청", roundId, () -> {
                        var rejection = product.approve(new ProductInput.ApprovalCheck(listing, observationId, revision));
                        approvals.put(roundId, rejection);
                        queueApprovalReply(roundId, rejection.isEmpty());
                    });
            case PublicationService.Release(var roundId) -> enqueue("공개 요청", roundId, () -> {
                var result = opportunities.release(roundId);
                releaseResults.put(roundId, result);
                switch (result) {
                    case RETRY -> queuePublication(request);
                    case UNAVAILABLE -> throw new IllegalStateException("공개 가능한 기여를 찾을 수 없습니다.");
                    case COMMITTED, ALREADY_RELEASED -> {
                        enqueue("공개 응답", roundId, () -> publication.onRelease(roundId));
                        if (result == ReleaseResult.COMMITTED) {
                            market.notices(roundId).forEach(notice -> retryNotice(notice.candidate().id()));
                        }
                    }
                }
            });
            case PublicationService.Compensate(var roundId) -> enqueue("보상 요청", roundId, () -> {
                if (opportunities.cancel(roundId).orElse(null) != Status.CANCELLED) {
                    throw new IllegalStateException("보상 가능한 기여를 찾을 수 없습니다.");
                }
                enqueue("보상 응답", roundId, () -> publication.onCompensation(roundId));
            });
        }
    }

    void queueApprovalReply(String roundId, boolean accepted) {
        enqueue("승인 응답", roundId, () -> publication.onApproval(roundId, accepted));
    }

    void retryNotice(String candidateId) {
        enqueue("공개 후보 전달", candidateId, () -> market.pendingNotice(candidateId).ifPresent(notice -> {
            if (failNextNotice) {
                failNextNotice = false;
                return;
            }
            member.onCandidate(new MemberInput.Candidate(candidateId));
            market.markDelivered(notice);
        }));
    }

    private void queueMember(MemberService.Task task) {
        switch (task) {
            case MemberService.QuoteRequest(var key, var condition) -> enqueue("견적 요청", key.toString(), () -> {
                var quote = product.quote(new ProductInput.QuoteRequest(key.candidateId(), key.memberId(), condition));
                enqueue("견적 응답", key.toString(), () -> member.onQuote(key, quote));
            });
            case DeliveryIntent intent -> enqueue("회원 전달 요청", intent.key().toString(), () -> {
                sends.add(intent);
                boolean delivered = !(failFirstDeliveryToA && intent.key().memberId().equals("A") && intent.attempt() == 1);
                enqueue("회원 전달 응답", intent.key().toString(),
                        () -> member.onDelivery(intent.key(), intent.attempt(), delivered));
            });
        }
    }

    private void enqueue(String name, String key, Runnable deliver) {
        queue.addLast(new Step(name, key, deliver));
    }

    String runNext() {
        var step = queue.removeFirst();
        step.deliver().run();
        return step.name() + " [" + step.key() + "]";
    }

    boolean hasPendingSteps() {
        return !queue.isEmpty();
    }

    void drain() {
        while (hasPendingSteps()) {
            runNext();
        }
    }
}
