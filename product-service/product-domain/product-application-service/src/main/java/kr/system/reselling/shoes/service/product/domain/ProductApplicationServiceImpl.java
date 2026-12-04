package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.ProfitCalculation;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.event.ObservationCreatedEvent;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.exception.ProductApplicationException;
import kr.system.reselling.shoes.service.product.domain.exception.ProductNotFoundException;
import kr.system.reselling.shoes.service.product.domain.exception.ProfitCalculationNotFoundException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventLine;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.ResolutionEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.collection.CollectionOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog.CatalogOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductCreationResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProfitCalculationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ResolutionRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PromotionRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.CouponGroupRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.PaymentMethodRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProductOption;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProfitCalculationId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.OptionMetadataCandidate;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadata;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadataRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ObservationOptionMetadataRepository;

@Service
@Validated
@RequiredArgsConstructor
public class ProductApplicationServiceImpl implements ProductApplicationService {

    private final ProductRepository productRepository;
    private final ProfitCalculationRepository profitCalculationRepository;
    private final ObservationRepository observationRepository;
    private final ResolutionRepository resolutionRepository;
    private final PromotionRepository promotionRepository;
    private final CouponGroupRepository couponGroupRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final ProductDataMapper productDataMapper;
    private final ProductDomainService productDomainService;
    private final CatalogOutboxHelper catalogOutboxHelper;
    private final IntegrationOutboxHelper integrationOutboxHelper;
    private final CollectionOutboxHelper collectionOutboxHelper;
    private final ProductCreationResponseMessagePublisher responseMessagePublisher;
    private final ProductMetadataRepository productMetadataRepository;
    private final ObservationOptionMetadataRepository productOptionMetadataRepository;

    @Override
    @Transactional
    public @NonNull Optional<CollectionReceipt> collect(final @NonNull CollectionCommand command) {
        final UUID flowId = command.flowId();
        final Optional<CollectionOutboxMessage> completed =
                collectionOutboxHelper.getCompletedCollectionMessageByFlowIdAndOutboxStatus(
                        flowId,
                        OutboxStatus.COMPLETED);
        if (completed.isPresent()) {
            responseMessagePublisher.publish(
                    completed.get(),
                    collectionOutboxHelper::updateOutboxMessage);
            return Optional.empty();
        }

        final ObservationCreatedEvent createdEvent = createObservation(command.createCommand());
        final ObservationCreatedResult result = productDataMapper.toCreatedResult(createdEvent);
        collectionOutboxHelper.saveResponseOutboxMessage(
                productDataMapper.toCollectionEventPayload(result),
                OutboxStatus.STARTED,
                flowId);
        return Optional.of(productDataMapper.toCollectionReceipt(createdEvent));
    }

    private @NonNull ObservationCreatedEvent createObservation(final @NonNull CreateCommand command) {
        final List<Resolution> shells = productDataMapper.toResolutions(command);
        final List<Resolution> found = resolutionRepository.findAllByKeys(command.brandCode(),
                shells.stream().filter(resolution -> resolution.getVariant() instanceof ResolutionVariant.Article)
                        .map(Resolution::getResolutionText).toList(),
                shells.stream().filter(resolution -> resolution.getVariant() instanceof ResolutionVariant.Size)
                        .map(Resolution::getResolutionText).toList());
        final List<Resolution> newlyInitialized = shells.stream()
                .filter(shell -> found.stream().noneMatch(shell::matchesIdentity))
                .toList();
        final List<Resolution> resolutions = shells.stream()
                .map(shell -> found.stream().filter(shell::matchesIdentity).findFirst().orElse(shell))
                .toList();
        final List<Promotion> policies = "MUSINSA".equals(command.marketCode())
                ? promotionRepository.findPolicies(command.marketCode())
                : List.of();
        paymentMethodRepository.registerAll(
                command.marketCode(), productDataMapper.toPaymentMethods(command));
        final ProductMarketId marketId = new ProductMarketId(
                command.marketCode(), command.marketProductCode());
        final TradeType tradeType = productDataMapper.toTradeType(command);
        final Optional<Product> existingProduct = productRepository.findByMarketForUpdate(marketId, tradeType);
        final boolean newProduct = existingProduct.isEmpty();
        final Product product = existingProduct.orElseGet(() -> {
            final Product created = productDataMapper.toProduct(command, marketId, tradeType);
            created.initialize();
            return created;
        });
        final Observation currentObservation = product.getCurrentObservationId() == null
                ? null
                : observationRepository.findById(product.getCurrentObservationId())
                        .orElseThrow(() -> new ProductNotFoundException(
                                "Current Observation not found: "
                                        + product.getCurrentObservationId().getValue()));
        final List<Promotion> collectionDefinitions =
                productDataMapper.toCollectionPromotions(command, product.getId());
        final List<PromotionId> collectionPromotionIds = collectionDefinitions.stream()
                .map(Promotion::getId)
                .toList();
        final boolean limitedDc;
        final boolean outlet;
        final boolean drop;
        if (command.marketProduct() instanceof CreateCommand.MusinsaMarketProductInput musinsa) {
            limitedDc = musinsa.isLimitedDc();
            outlet = musinsa.isOutlet();
            drop = musinsa.isDrop();
        } else {
            limitedDc = false;
            outlet = false;
            drop = false;
        }
        final List<CouponGroup> groups = "MUSINSA".equals(command.marketCode())
                ? couponGroupRepository.findAll() : List.of();
        final List<Promotion> observedUpdates = collectionDefinitions.stream()
                .filter(promotion -> groups.stream().noneMatch(group -> group.replaces(promotion.getId())))
                .toList();
        final Set<PromotionId> requiredRegisteredIds = groups.stream()
                .filter(group -> !command.options().isEmpty()
                        && collectionPromotionIds.stream().anyMatch(group::replaces))
                .flatMap(group -> group.getCouponIds().stream())
                .collect(Collectors.toSet());
        final List<Promotion> registeredDefinitions = promotionRepository.findAllByIds(requiredRegisteredIds);
        if (requiredRegisteredIds.stream().anyMatch(id -> registeredDefinitions.stream()
                .noneMatch(promotion -> promotion.getId().equals(id)))) {
            throw new ProductApplicationException(
                    "등록된 CouponGroup의 Promotion 정의를 복원하지 못했습니다.");
        }
        final List<Promotion> definitions = new ArrayList<>(policies);
        definitions.addAll(observedUpdates);
        definitions.addAll(registeredDefinitions);

        newlyInitialized.forEach(Resolution::initialize);
        final List<ObservationOption> options = new ArrayList<>();
        final List<ProductOption> pricedOptions = new ArrayList<>();
        for (final CreateCommand.Option input : command.options()) {
            final BindingText articleText = new BindingText(input.articleText());
            final BindingText sizeText = new BindingText(input.sizeText());
            final Resolution article = resolutions.stream()
                    .filter(resolution -> resolution.getVariant() instanceof ResolutionVariant.Article variant
                            && variant.brandCode().equals(command.brandCode())
                            && resolution.getResolutionText().equals(articleText))
                    .findFirst().orElseThrow(() -> new ProductApplicationException("Article Resolution을 찾을 수 없습니다."));
            final Resolution size = resolutions.stream()
                    .filter(resolution -> resolution.getVariant() instanceof ResolutionVariant.Size
                            && resolution.getResolutionText().equals(sizeText))
                    .findFirst().orElseThrow(() -> new ProductApplicationException("Size Resolution을 찾을 수 없습니다."));
            final ObservationOption option = productDataMapper.toObservationOption(input);
            option.initialize(article, size);
            options.add(option);
            if (input.basePrice() != null) {
                pricedOptions.add(new ProductOption(option.getId(), option.getArticleVariants(), input.basePrice(),
                        java.util.stream.Stream.concat(collectionPromotionIds.stream(),
                                productDomainService.eligibleCollectionPromotionIds(command.marketCode(), policies,
                                        input.gradeDiscountEligible(), limitedDc, outlet, drop).stream())
                                .toList()));
            }
        }
        final Observation observation = productDataMapper.toObservation(command, product.getId(), options);
        if (newProduct) {
            productRepository.insert(product);
        }
        final ObservationCreatedEvent event = productDomainService.acceptCollection(
                product,
                observation,
                currentObservation,
                command.brandCode(),
                pricedOptions,
                definitions,
                groups);

        promotionRepository.saveAll(observedUpdates);
        resolutionRepository.saveAll(newlyInitialized);
        observationRepository.insert(observation);
        productRepository.save(product);
        final List<ResolutionEventPayload> payloads = newlyInitialized.stream()
                .map(productDataMapper::toResolutionCreatedPayload)
                .toList();
        catalogOutboxHelper.saveAll(payloads);
        final List<ProductIntegrationEventLine> lines =
                productDataMapper.toIntegrationEventLines(product, observation);
        final ProductIntegrationEventPayload integrationPayload =
                productDataMapper.toIntegrationEventPayload(product, observation, lines);
        integrationOutboxHelper.saveRequestOutboxMessage(
                integrationPayload,
                OutboxStatus.STARTED,
                UUID.randomUUID());

        return event;
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull ObservationFindResult find(final @NonNull UUID observationId) {
        final Observation observation = observationRepository.findById(new ObservationId(observationId))
                .orElseThrow(() -> new ProductNotFoundException(
                        "Observation not found: %s".formatted(observationId)));
        final Product product = productRepository.findById(observation.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found: %s".formatted(observation.getProductId().getValue())));
        return productDataMapper.toObservationFindResult(product, observation);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull ProfitCalculationFindResult findProfitCalculation(final @NonNull UUID calculationId) {
        final ProfitCalculation calculation = profitCalculationRepository
                .findById(new ProfitCalculationId(calculationId))
                .orElseThrow(() -> new ProfitCalculationNotFoundException(
                        "ProfitCalculation not found: " + calculationId));
        return productDataMapper.toProfitCalculationFindResult(calculation);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull DiscordProfitDetail findDiscordProfitDetail(final @NonNull UUID calculationId) {
        final ProfitCalculation calculation = profitCalculationRepository
                .findById(new ProfitCalculationId(calculationId))
                .orElseThrow(() -> new ProfitCalculationNotFoundException(
                        "ProfitCalculation not found: " + calculationId));
        final ObservationId buyingObservationId = calculation.getBuyingObservationId();
        final ObservationId sellingObservationId = calculation.getSellingObservationId();
        if (calculation.getStatus() != ProfitCalculationStatus.COMPLETED
                || buyingObservationId == null || sellingObservationId == null) {
            throw new ProfitCalculationNotFoundException(
                    "Completed ProfitCalculation not found: " + calculationId);
        }

        final Observation buyingObservation = observationRepository.findById(buyingObservationId)
                .orElseThrow(() -> new ProductNotFoundException(
                        "Buying Observation not found: " + buyingObservationId.getValue()));
        final Observation sellingObservation = buyingObservationId.equals(sellingObservationId)
                ? buyingObservation
                : observationRepository.findById(sellingObservationId)
                        .orElseThrow(() -> new ProductNotFoundException(
                                "Selling Observation not found: " + sellingObservationId.getValue()));
        final Product buyingProduct = productRepository.findById(buyingObservation.getProductId())
                .orElseThrow(() -> new ProductNotFoundException(
                        "Buying Product not found: " + buyingObservation.getProductId().getValue()));
        final Product sellingProduct = buyingObservation.getProductId().equals(sellingObservation.getProductId())
                ? buyingProduct
                : productRepository.findById(sellingObservation.getProductId())
                        .orElseThrow(() -> new ProductNotFoundException(
                                "Selling Product not found: " + sellingObservation.getProductId().getValue()));
        final Set<UUID> productIds = new java.util.LinkedHashSet<>();
        productIds.add(buyingProduct.getId().getValue());
        productIds.add(sellingProduct.getId().getValue());
        final List<ProductMetadata> metadata = productMetadataRepository.findAllByIds(productIds);
        final List<OptionMetadataCandidate> options = productOptionMetadataRepository
                .findAllByObservationOptionIds(calculation.getSellingOptionIds().stream()
                        .map(id -> id.getValue()).toList());
        return new DiscordProfitDetail(
                productDataMapper.toProfitCalculationFindResult(calculation),
                new DiscordProductTarget(buyingProduct.getId(), buyingProduct.getMarketId()),
                new DiscordProductTarget(sellingProduct.getId(), sellingProduct.getMarketId()),
                metadata,
                options);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull List<ObservationFindResult> findAllByResolutionIds(final @NonNull List<UUID> resolutionIds) {
        final List<Observation> observations = observationRepository.findAllCurrentByResolutionIds(resolutionIds.stream()
                        .map(ResolutionId::new)
                        .toList());
        final List<Product> products = productRepository.findAllByIds(observations.stream()
                        .map(Observation::getProductId)
                        .distinct()
                        .toList());
        return observations.stream()
                .map(observation -> {
                    final Product product = products.stream()
                            .filter(candidate -> candidate.getId().equals(observation.getProductId()))
                            .findFirst().orElseThrow(() -> new ProductNotFoundException(
                                    "Product not found: " + observation.getProductId().getValue()));
                    return productDataMapper.toObservationFindResult(product, observation);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull IntegrationFormResult getIntegrationForm(final @NonNull UUID productId) {
        final Product product = productRepository.findById(new ProductId(productId))
                .orElseThrow(() -> new ProductNotFoundException(
                        "Product not found: %s".formatted(productId)));
        if (product.getCurrentObservationId() == null) {
            throw new ProductNotFoundException("Current Observation not found for Product: " + productId);
        }
        final Observation observation = observationRepository.findById(product.getCurrentObservationId())
                .orElseThrow(() -> new ProductNotFoundException(
                        "Current Observation not found: " + product.getCurrentObservationId().getValue()));
        final List<ProductIntegrationEventLine> lines =
                productDataMapper.toIntegrationEventLines(product, observation);
        return productDataMapper.toIntegrationForm(product, observation, lines);
    }

}
