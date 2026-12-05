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
import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.ports.input.ProductInputPort.ObservationView;
import demo.product.application.ports.input.ProductReadInputPort;
import demo.product.application.service.ProductApplicationService;
import demo.product.dataaccess.adapter.MemoryProductRepository;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.domain.service.ProductDomainServiceImpl;
import demo.product.messaging.inbound.ProductInbound;
import demo.product.messaging.mapper.ProductMessagingMapper;
import demo.product.messaging.mapper.ProductMessagingMapper.ApprovalRequest;
import demo.product.messaging.mapper.ProductMessagingMapper.BindingChanged;
import demo.product.messaging.mapper.ProductMessagingMapper.Collection;
import demo.product.messaging.mapper.ProductMessagingMapper.QuoteRequest;
import demo.product.messaging.outbound.ProductOutbound;

import java.math.BigDecimal;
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

    enum Side { BUY, SELL }
    record Raw(String eventId, String listing, Side side, int price, boolean available,
               Instant observedAt, Instant validUntil) {}
    record Observation(Raw raw, UUID id, UUID entryId, long revision) {}


    private final ArrayDeque<Step> queue = new ArrayDeque<>();
    private final Map<String, UUID> catalogEntries = new LinkedHashMap<>();
    private final Map<String, UUID> observationIds = new LinkedHashMap<>();
    private final Map<String, UUID> integrationIds = new LinkedHashMap<>();
    private final Clock clock;
    private final Map<String, PublicationRound> rounds = new LinkedHashMap<>();
    private final Map<Key, MemberNotification> notifications = new LinkedHashMap<>();

    final Map<String, Set<String>> approvals = new LinkedHashMap<>();
    final Map<String, ReleaseResult> releaseResults = new LinkedHashMap<>();
    final List<DeliveryIntent> sends = new ArrayList<>();
    final MemoryOpportunityStore market = new MemoryOpportunityStore();

    boolean failNextNotice;
    boolean failFirstDeliveryToA;

    private final CatalogApplicationService catalog;
    private final CatalogInbound catalogInbound;
    private final CatalogOutbound catalogOutbound;
    private final CatalogIdentityLookup catalogIdentities;

    private final ProductInbound product;
    private final ProductReadInputPort productRead;
    private final ProductOutbound productOutbound;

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
        this.clock = clock;
        var catalogRepository = new MemoryCatalogRepository(new CatalogDataAccessMapper());
        catalog = new CatalogApplicationService(catalogRepository, catalogRepository, catalogRepository,
                new CatalogDomainServiceImpl(clock), new CatalogApplicationMapper());
        var catalogMapper = new CatalogMessagingMapper();
        catalogInbound = new CatalogInbound(catalog, catalogMapper);
        catalogOutbound = new CatalogOutbound(catalogRepository, catalogMapper);
        var productRepository = new MemoryProductRepository(new ProductDataAccessMapper());
        var productService = new ProductApplicationService(productRepository, productRepository, productRepository,
                text -> catalog.resolve(text).map(BindingView::entryId), new ProductDomainServiceImpl(clock),
                new ProductApplicationMapper());
        var productMapper = new ProductMessagingMapper();
        product = new ProductInbound(productService, productMapper);
        productRead = productService;
        productOutbound = new ProductOutbound(productRepository, productMapper);
        catalogIdentities = listing -> catalog.resolve(listing)
                .filter(binding -> !catalog.hasPendingTransfer(listing))
                .filter(binding -> market.load().current(listing).map(quote ->
                        observation(quote.observationId()).orElseThrow().revision() == quote.revision()).orElse(true))
                .map(binding -> new ListingIdentity(catalogAlias(binding.entryId()), 1));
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

    private String catalogAlias(UUID id) {
        return catalogEntries.entrySet().stream().filter(entry -> entry.getValue().equals(id))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }

    void flushCatalog() {
        while (catalogOutbound.publishNext(Destination.PRODUCT, message ->
                product.bindingChanged(new BindingChanged(message.eventId(), message.targetId(), message.bindingText())))) {
            // 각 발행은 수신 처리 후 완료 표시한다.
        }
        while (catalogOutbound.publishNext(Destination.OPPORTUNITY,
                message -> market.invalidateBinding(message.bindingText()))) {
            // 현재 공개 인덱스에서만 해당 외부 목록을 제거한다.
        }
    }

    Observation record(Raw raw) {
        flushCatalog();
        var stored = product.observe(new Collection(fixtureId(raw.eventId()), "합성", raw.listing(), raw.side().name(),
                raw.listing(), BigDecimal.valueOf(raw.price()), raw.available(), raw.observedAt(), raw.validUntil()));
        observationIds.putIfAbsent(raw.eventId(), stored.observationId());
        return observation(raw.eventId(), stored);
    }

    Observation reinterpret(String listing) {
        flushCatalog();
        var observed = productRead.current("합성", listing).orElseThrow();
        var eventId = observationIds.entrySet().stream().filter(row -> row.getValue().equals(observed.observationId()))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
        return observation(eventId, observed);
    }

    boolean start(String roundId, Observation observation) {
        return productOutbound.publishStart(observation.id(), observation.revision(), payload -> {
            var raw = observation.raw();
            var side = raw.side() == Side.BUY ? PublicationRound.Side.BUY : PublicationRound.Side.SELL;
            publication.start(new PublicationRound.Input(roundId, payload.marketProductCode(), catalogAlias(payload.entryId()),
                    1, raw.eventId(), payload.revision(), side, payload.price().intValueExact(),
                    payload.observedAt(), payload.validUntil()));
        });
    }

    Optional<PublicationRound.Stage> stage(String roundId) {
        return Optional.ofNullable(rounds.get(roundId)).map(PublicationRound::stage);
    }

    Optional<Observation> observation(String eventId) {
        return Optional.ofNullable(observationIds.get(eventId)).flatMap(productRead::interpretation)
                .map(observed -> observation(eventId, observed));
    }

    private Observation observation(String eventId, ObservationView observed) {
        var raw = new Raw(eventId, observed.marketProductCode(), Side.valueOf(observed.tradeType()),
                observed.price().intValueExact(), observed.inStock(), observed.observedAt(), observed.validUntil());
        return new Observation(raw, observed.observationId(), observed.entryId(), observed.revision());
    }

    private static UUID fixtureId(String value) {
        return UUID.nameUUIDFromBytes(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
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
                        var id = integrationIds.computeIfAbsent(roundId, DemoRuntime::fixtureId);
                        product.approve(new ApprovalRequest(id, id, "합성", listing, observationIds.get(observationId),
                                revision, clock.instant()));
                        productOutbound.publishApproval(reply -> {
                            approvals.put(roundId, Set.copyOf(reply.reasons()));
                            queueApprovalReply(roundId, reply.status().equals("APPROVED"));
                        });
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
                if (condition.equals("가상-미제공")) {
                    enqueue("견적 응답", key.toString(), () -> member.onQuote(key, OptionalInt.empty()));
                } else {
                    int grade = condition.equals("가상-높음") ? 2 : 0;
                    product.quote(new QuoteRequest(fixtureId(key.candidateId()), fixtureId(key.memberId()), grade,
                            BigDecimal.valueOf(129000), BigDecimal.valueOf(131000)));
                    productOutbound.publishQuote(reply -> enqueue("견적 응답", key.toString(),
                            () -> member.onQuote(key, OptionalInt.of(reply.amount().intValueExact()))));
                }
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
