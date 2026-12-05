package demo.runner;

import demo.catalog.application.mapper.CatalogApplicationMapper;
import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.application.ports.output.message.CatalogOutbox.Destination;
import demo.catalog.application.service.CatalogApplicationService;
import demo.catalog.dataaccess.adapter.MemoryCatalogRepository;
import demo.catalog.dataaccess.mapper.CatalogDataAccessMapper;
import demo.catalog.domain.service.CatalogDomainServiceImpl;
import demo.catalog.messaging.inbound.CatalogInbound;
import demo.catalog.messaging.mapper.CatalogMessagingMapper;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Register;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Transfer;
import demo.catalog.messaging.outbound.CatalogOutbound;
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
import java.util.UUID;

final class DemoRuntime {
    private record Step(String name, String key, Runnable deliver) {}

    private final ArrayDeque<Step> queue = new ArrayDeque<>();
    private final Map<String, UUID> catalogEntries = new LinkedHashMap<>();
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

    private final CatalogApplicationService catalog;
    private final CatalogInbound catalogInbound;
    private final CatalogOutbound catalogOutbound;
    private final CatalogIdentityLookup catalogIdentities;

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
        var catalogRepository = new MemoryCatalogRepository(new CatalogDataAccessMapper());
        catalog = new CatalogApplicationService(catalogRepository, catalogRepository, catalogRepository,
                new CatalogDomainServiceImpl(clock), new CatalogApplicationMapper());
        var catalogMapper = new CatalogMessagingMapper();
        catalogInbound = new CatalogInbound(catalog, catalogMapper);
        catalogOutbound = new CatalogOutbound(catalogRepository, catalogMapper);
        catalogIdentities = listing -> catalog.resolve(listing)
                .filter(binding -> !catalog.hasPendingTransfer(listing))
                .filter(binding -> market.load().current(listing).map(quote ->
                        observations.get(quote.observationId()).revision() == quote.revision()).orElse(true))
                .map(binding -> new ListingIdentity(catalogAlias(binding), 1));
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

    BindingView bind(String listing, String alias) {
        UUID target = catalogEntries.get(alias);
        var registered = catalogInbound.register(new Register(UUID.randomUUID(), target, listing));
        catalogEntries.putIfAbsent(alias, registered.entryId());
        return registered;
    }

    void rebind(String listing, String alias) {
        var target = catalogEntries.get(alias);
        if (target == null) {
            target = bind("합성 상품 " + alias, alias).entryId();
        }
        var existing = catalog.resolve(listing).orElseThrow();
        catalogInbound.transfer(new Transfer(UUID.randomUUID(), existing.entryId(), target, existing.bindingId(), listing));
    }

    Optional<BindingView> resolve(String listing) {
        return catalog.resolve(listing);
    }

    private String catalogAlias(BindingView binding) {
        return catalogEntries.entrySet().stream().filter(entry -> entry.getValue().equals(binding.entryId()))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }

    void flushCatalog() {
        while (catalogOutbound.publishNext(Destination.PRODUCT, message -> currentObservations.keySet().stream()
                .filter(listing -> listing.equalsIgnoreCase(message.bindingText())).findFirst()
                .ifPresent(listing -> product.reinterpret(listing,
                        new Observation.Identity(catalogAlias(new BindingView(
                                message.targetId(), message.bindingId(), message.bindingText())), 1))))) {
            // 각 발행은 수신 처리 후 완료 표시한다.
        }
        while (catalogOutbound.publishNext(Destination.OPPORTUNITY,
                message -> market.invalidateBinding(message.bindingText()))) {
            // 현재 공개 인덱스에서만 해당 외부 목록을 제거한다.
        }
    }

    Observation reinterpret(String listing) {
        flushCatalog();
        var identity = catalog.resolve(listing)
                .map(binding -> new Observation.Identity(catalogAlias(binding), 1))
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
