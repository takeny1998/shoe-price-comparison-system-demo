package demo.runner;

import demo.catalog.application.mapper.CatalogApplicationMapper;
import demo.catalog.application.ports.input.CatalogQueryInputPort;
import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.application.ports.output.message.CatalogOutbox.Destination;
import demo.catalog.application.service.CatalogApplicationServiceImpl;
import demo.catalog.dataaccess.adapter.MemoryCatalogRepository;
import demo.catalog.dataaccess.mapper.CatalogDataAccessMapper;
import demo.catalog.domain.service.CatalogDomainServiceImpl;
import demo.catalog.messaging.inbound.CatalogInbound;
import demo.catalog.messaging.mapper.CatalogMessagingMapper;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Register;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Transfer;
import demo.catalog.messaging.outbound.CatalogOutbound;
import demo.integration.application.mapper.IntegrationApplicationMapper;
import demo.integration.application.ports.input.IntegrationInputPort;
import demo.integration.application.ports.input.IntegrationInputPort.IntegrationView;
import demo.integration.application.saga.IntegrationApprovalSaga;
import demo.integration.application.saga.IntegrationContributionSaga;
import demo.integration.application.service.IntegrationApplicationService;
import demo.integration.dataaccess.adapter.MemoryIntegrationRepository;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.domain.service.IntegrationDomainServiceImpl;
import demo.integration.messaging.inbound.IntegrationInbound;
import demo.integration.messaging.mapper.IntegrationMessagingMapper;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.Reply;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.StartMessage;
import demo.integration.messaging.outbound.IntegrationOutbound;
import demo.member.application.MemberInput;
import demo.member.application.MemberService;
import demo.member.application.MemberService.DeliveryIntent;
import demo.member.application.MemberInput.Key;
import demo.member.domain.MemberNotification;
import demo.member.domain.MemberNotification.Rule;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.mapper.OpportunityApplicationMapper;
import demo.opportunity.application.ports.input.OpportunityMessageListener.ReleaseResult;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.output.repository.OpportunityEvidenceLookup;
import demo.opportunity.application.service.ContributionMessageListenerImpl;
import demo.opportunity.application.service.ProfitApplicationService;
import demo.opportunity.application.service.ProfitBindingChangeHandler;
import demo.opportunity.dataaccess.adapter.MemoryOpportunityRepository;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.domain.service.ContributionDomainServiceImpl;
import demo.opportunity.domain.service.OpportunityDomainServiceImpl;
import demo.opportunity.messaging.inbound.OpportunityInbound;
import demo.opportunity.messaging.inbound.ProfitQueryInbound;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.ContributionMessage;
import demo.opportunity.messaging.mapper.OpportunityMessagingMapper.RoundMessage;
import demo.opportunity.messaging.outbound.OpportunityOutbound;
import demo.product.application.mapper.ProductApplicationMapper;
import demo.product.application.model.ApprovalResult;
import demo.product.application.model.ObservationView;
import demo.product.application.ports.input.service.ProductApplicationService;
import demo.product.application.service.ProductApplicationServiceImpl;
import demo.product.application.service.ProductMessageListenerImpl;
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
    private final Map<String, IntegrationView> integrations = new LinkedHashMap<>();
    private final Clock clock;
    private final Map<Key, MemberNotification> notifications = new LinkedHashMap<>();

    final Map<String, Set<String>> approvals = new LinkedHashMap<>();
    final Map<String, ReleaseResult> releaseResults = new LinkedHashMap<>();
    final List<DeliveryIntent> sends = new ArrayList<>();
    private final MemoryOpportunityRepository market = new MemoryOpportunityRepository(new OpportunityDataAccessMapper());
    private final OpportunityEvidenceLookup evidence;
    private final OpportunityOutbound opportunityOutbound;

    boolean failNextNotice;
    boolean failFirstDeliveryToA;

    private final CatalogQueryInputPort catalog;
    private final CatalogInbound catalogInbound;
    private final CatalogOutbound catalogOutbound;

    private final ProductInbound product;
    private final ProductApplicationService productRead;
    private final ProductOutbound productOutbound;

    private final IntegrationInbound integrationInbound;
    private final IntegrationOutbound integrationOutbound;
    private final IntegrationInputPort integrationRead;
    private boolean integrationScheduled;

    private final OpportunityInbound opportunities;
    final MemberInput member;

    DemoRuntime(Clock clock, List<Rule> rules) {
        this.clock = clock;
        MemoryCatalogRepository catalogRepository = new MemoryCatalogRepository(new CatalogDataAccessMapper());
        CatalogApplicationServiceImpl catalogService = new CatalogApplicationServiceImpl(catalogRepository, catalogRepository, catalogRepository,
                new CatalogDomainServiceImpl(clock), new CatalogApplicationMapper());
        catalog = catalogService;
        CatalogMessagingMapper catalogMapper = new CatalogMessagingMapper();
        catalogInbound = new CatalogInbound(catalogService, catalogMapper);
        catalogOutbound = new CatalogOutbound(catalogRepository, catalogMapper);
        MemoryProductRepository productRepository = new MemoryProductRepository(new ProductDataAccessMapper());
        ProductDomainServiceImpl productDomain = new ProductDomainServiceImpl(clock);
        ProductApplicationMapper productApplicationMapper = new ProductApplicationMapper();
        ProductApplicationService productService = new ProductApplicationServiceImpl(productRepository,
                productRepository, productRepository, text -> catalog.resolve(text).map(BindingView::entryId),
                productDomain, productApplicationMapper);
        ProductMessageListenerImpl productMessages = new ProductMessageListenerImpl(productRepository,
                productRepository, productRepository, productDomain, productApplicationMapper);
        ProductMessagingMapper productMapper = new ProductMessagingMapper();
        product = new ProductInbound(productService, productMessages, productMapper);
        productRead = productService;
        productOutbound = new ProductOutbound(productRepository, productMapper);
        evidence = new OpportunityEvidenceLookup() {
            @Override
            public Optional<Ownership> owner(String text) {
                return catalog.resolve(text).map(binding -> new Ownership(binding.entryId(),
                        catalog.hasPendingTransfer(text)));
            }

            @Override
            public Optional<Interpretation> interpretation(UUID observationId) {
                return productRead.interpretation(observationId).map(view ->
                        new Interpretation(view.entryId(), view.revision(), view.bindingText()));
            }
        };
        MemoryIntegrationRepository integrationRepository = new MemoryIntegrationRepository(new IntegrationDataAccessMapper());
        IntegrationDomainServiceImpl integrationDomain = new IntegrationDomainServiceImpl(clock);
        IntegrationApplicationMapper integrationMapper = new IntegrationApplicationMapper();
        IntegrationApplicationService integrationService = new IntegrationApplicationService(integrationRepository, integrationRepository,
                integrationDomain, integrationMapper);
        IntegrationContributionSaga contributionSaga = new IntegrationContributionSaga(integrationRepository, integrationRepository,
                integrationDomain, integrationMapper);
        IntegrationApprovalSaga approvalSaga = new IntegrationApprovalSaga(integrationRepository, integrationRepository, integrationDomain);
        IntegrationMessagingMapper integrationMessaging = new IntegrationMessagingMapper();
        integrationInbound = new IntegrationInbound(integrationService, contributionSaga, approvalSaga, integrationMessaging);
        integrationOutbound = new IntegrationOutbound(integrationRepository, integrationMessaging);
        integrationRead = integrationService;
        OpportunityMessagingMapper opportunityMapper = new OpportunityMessagingMapper();
        ContributionMessageListenerImpl opportunityService = new ContributionMessageListenerImpl(market, market, market, market, evidence,
                new ContributionDomainServiceImpl(clock, new OpportunityDomainServiceImpl()),
                new OpportunityApplicationMapper(), clock);
        opportunities = new OpportunityInbound(opportunityService, new ProfitBindingChangeHandler(market), opportunityMapper);
        opportunityOutbound = new OpportunityOutbound(market, opportunityMapper);
        List<Rule> members = List.copyOf(rules);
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

    void flushCatalog() {
        while (catalogOutbound.publishNext(Destination.PRODUCT, message ->
                product.bindingChanged(new BindingChanged(message.eventId(), message.targetId(), message.bindingText())))) {
            // 각 발행은 수신 처리 후 완료 표시한다.
        }
        while (catalogOutbound.publishNext(Destination.OPPORTUNITY,
                message -> opportunities.bindingChanged(new OpportunityMessagingMapper.BindingChanged(
                        message.bindingText(), message.eventId())))) {
            // 현재 공개 인덱스에서만 해당 외부 목록을 제거한다.
        }
    }

    Observation record(Raw raw) {
        flushCatalog();
        ObservationView stored = product.observe(new Collection(fixtureId(raw.eventId()), "합성", raw.listing(), raw.side().name(),
                raw.listing(), BigDecimal.valueOf(raw.price()), raw.available(), raw.observedAt(), raw.validUntil()));
        observationIds.putIfAbsent(raw.eventId(), stored.observationId());
        return observation(raw.eventId(), stored);
    }

    Observation reinterpret(String listing) {
        flushCatalog();
        ObservationView observed = productRead.current("합성", listing).orElseThrow();
        var eventId = observationIds.entrySet().stream().filter(row -> row.getValue().equals(observed.observationId()))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
        return observation(eventId, observed);
    }

    boolean start(String roundId, Observation observation) {
        return productOutbound.publishStart(observation.id(), observation.revision(), payload -> {
            IntegrationView round = integrationInbound.start(new StartMessage(payload.eventId(), payload.observationId(),
                    payload.revision(), payload.marketCode(), payload.marketProductCode(), payload.tradeType(),
                    payload.entryId(), payload.price(), payload.observedAt(), payload.validUntil()));
            integrations.put(roundId, round);
            scheduleIntegration();
        });
    }

    Optional<String> stage(String roundId) {
        return Optional.ofNullable(integrations.get(roundId)).flatMap(view -> integrationRead.find(view.integrationId()))
                .map(IntegrationView::status);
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

    record MarketView(String observationId, int price, long revision) {}
    record Notice(String id, boolean delivered) {}

    List<ProfitView> query(String alias) {
        return queryAt(alias, clock.instant());
    }

    List<ProfitView> queryAt(String alias, Instant instant) {
        var id = catalogEntries.get(alias);
        return id == null ? List.of() : new ProfitQueryInbound(
                new ProfitApplicationService(market, evidence, Clock.fixed(instant, ZoneOffset.UTC))).find(id);
    }

    Optional<MarketView> currentMarket(String listing) {
        return market.byMarket(new ProductMarketId("합성", listing)).stream()
                .filter(row -> row.isActive()).findFirst().map(row -> {
                    ObservationView observed = productRead.interpretation(row.observationId().value()).orElseThrow();
                    var alias = observationIds.entrySet().stream()
                            .filter(found -> found.getValue().equals(row.observationId().value()))
                            .map(Map.Entry::getKey).findFirst().orElseThrow();
                    return new MarketView(alias, observed.price().intValueExact(), observed.revision());
                });
    }

    Optional<String> contributionStatus(String alias) {
        return market.byIntegration(new IntegrationId(integrations.get(alias).integrationId())).map(row -> row.status().name());
    }

    Optional<List<ProfitView>> release(String alias) {
        return market.published(new IntegrationId(integrations.get(alias).integrationId()));
    }

    List<Notice> notices(String alias) {
        return release(alias).orElse(List.of()).stream().map(profit -> new Notice(profit.profitId().toString(),
                market.delivered(profit.profitId()))).toList();
    }

    void failNextPublication() {
        market.failNextPublication();
    }

    private void scheduleIntegration() {
        if (integrationScheduled || !integrationOutbound.hasPending()) {
            return;
        }
        integrationScheduled = true;
        enqueue("통합 발행 의무 전달", "통합", () -> {
            integrationScheduled = false;
            integrationOutbound.publishNext(this::dispatchIntegration);
            scheduleIntegration();
        });
    }

    private boolean dispatchIntegration(IntegrationMessagingMapper.Message message) {
        var alias = integrations.entrySet().stream()
                .filter(entry -> entry.getValue().integrationId().equals(message.integrationId()))
                .map(Map.Entry::getKey).findFirst().orElseThrow();
        switch (message) {
            case IntegrationMessagingMapper.ContributionRequest request -> {
                opportunities.contribute(new ContributionMessage(request.sagaId(), request.integrationId(),
                        request.observationId(), request.revision(), request.marketCode(), request.marketProductCode(),
                        request.entryId(), request.sellingPrice(), request.buyingPrice(), request.observedAt(),
                        request.integratedAt(), request.validUntil()));
                enqueue("기여 응답", alias, this::deliverContributionResponse);
            }
            case IntegrationMessagingMapper.ApprovalRequest request -> {
                ApprovalResult reply = product.approve(new ApprovalRequest(request.sagaId(), request.integrationId(),
                        request.marketCode(), request.marketProductCode(), request.observationId(),
                        request.revision(), request.integratedAt()));
                approvals.put(alias, Set.copyOf(reply.reasons()));
                enqueue("승인 응답", alias, () -> productOutbound.publishApproval(response -> {
                    integrationInbound.approvalResponse(new Reply(response.sagaId(), response.integrationId(),
                            response.status(), response.reasons()));
                    scheduleIntegration();
                }));
            }
            case IntegrationMessagingMapper.CancellationRequest request -> {
                opportunities.cancel(new RoundMessage(request.sagaId(), request.integrationId()));
                enqueue("보상 응답", alias, this::deliverContributionResponse);
            }
            case IntegrationMessagingMapper.ReleaseRequest request -> {
                return releaseOpportunity(alias, new RoundMessage(request.sagaId(), request.integrationId()));
            }
        }
        return true;
    }

    private void deliverContributionResponse() {
        opportunityOutbound.publishResponse(response -> {
            integrationInbound.contributionResponse(new Reply(response.sagaId(), response.integrationId(),
                    response.status(), response.reasons()));
            scheduleIntegration();
        });
    }

    private boolean releaseOpportunity(String alias, RoundMessage message) {
        ReleaseResult result = opportunities.release(message);
        releaseResults.put(alias, result);
        if (result == ReleaseResult.COMMITTED) {
            notices(alias).forEach(notice -> retryNotice(notice.id()));
        }
        return result != ReleaseResult.RETRY;
    }

    void queueApprovalReply(String alias, boolean accepted) {
        IntegrationView round = integrations.get(alias);
        enqueue("승인 재전달", alias, () -> integrationInbound.approvalResponse(new Reply(
                round.sagaId(), round.integrationId(), accepted ? "APPROVED" : "FAILED", List.of())));
    }

    void queueReleaseAgain(String alias) {
        IntegrationView round = integrations.get(alias);
        enqueue("공개 재전달", alias, () -> releaseOpportunity(alias, new RoundMessage(round.sagaId(), round.integrationId())));
    }

    void retryNotice(String candidateId) {
        enqueue("공개 후보 전달", candidateId, () -> {
            if (failNextNotice) {
                failNextNotice = false;
                return;
            }
            opportunityOutbound.publishCandidate(notice -> member.onCandidate(
                    new MemberInput.Candidate(notice.profitId().toString())));
        });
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
