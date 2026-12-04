package kr.system.reselling.shoes.service.product.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.ObservationOption;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import kr.system.reselling.shoes.service.product.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.mapper.ResolutionProjectionDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.ProductIntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ResolutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class ResolutionMessageListenerImpl {

    private final ResolutionRepository resolutionRepository;
    private final ObservationRepository observationRepository;
    private final ProductRepository productRepository;
    private final ProductDataMapper productDataMapper;
    private final ResolutionProjectionDataMapper resolutionProjectionDataMapper;
    private final IntegrationOutboxHelper integrationOutboxHelper;

    @Transactional
    public void onReintegrationRequest(final @NonNull ReintegrationRequest request) {
        final Resolution current = resolutionRepository.findById(
                        new ResolutionId(request.resolutionId()))
                .orElseThrow(() -> new ProductDomainException(
                        "Local Resolution not found: " + request.resolutionId()));
        validateIdentity(current, request);
        final ResolutionVariant nextVariant = resolutionProjectionDataMapper.toVariant(request);
        final Resolution.ProjectionChange change = current.applyCatalogProjection(
                request.status(),
                nextVariant,
                request.candidateCount(),
                request.pendingCount(),
                request.resolvedCount(),
                request.unresolvedCount());
        if (!change.changed()) {
            return;
        }
        resolutionRepository.saveAll(List.of(current));
        if (change.reintegrationRequired()) {
            republishCurrentProducts(current);
        }
    }

    private void republishCurrentProducts(final @NonNull Resolution changedResolution) {
        final Map<Product, Observation> current =
                observationRepository.findCurrentByResolutionIdForUpdate(changedResolution.getId());
        if (current.isEmpty()) {
            return;
        }

        final LinkedHashSet<ResolutionId> requiredResolutionIds = new LinkedHashSet<>();
        for (final Observation observation : current.values()) {
            for (final ObservationOption option : observation.getOptions()) {
                requiredResolutionIds.add(option.getArticleResolutionId());
                requiredResolutionIds.add(option.getSizeResolutionId());
            }
        }
        requiredResolutionIds.remove(changedResolution.getId());
        final List<Resolution> resolutions = new ArrayList<>(List.of(changedResolution));
        resolutions.addAll(resolutionRepository.findAllByIds(List.copyOf(requiredResolutionIds)));
        final Map<Product, Map<ObservationOptionId, Set<ArticleVariant>>> variantsByProduct =
                new LinkedHashMap<>();
        current.forEach((product, observation) -> variantsByProduct.put(
                product, productDataMapper.toArticleVariantsByOption(observation, resolutions)));
        final List<Product> modified = new ArrayList<>();
        final List<ProductIntegrationEventPayload> payloads = new ArrayList<>();
        for (final Map.Entry<Product, Observation> entry : current.entrySet()) {
            final Product product = entry.getKey();
            final Observation observation = entry.getValue();
            final Map<ObservationOptionId, Set<ArticleVariant>> variants = variantsByProduct.get(product);
            final long previousRevision = observation.getRevision();
            if (observation.updateArticleVariants(variants)) {
                product.updateArticleVariants(variants);
                modified.add(product);
            }
            if (observation.getRevision() != previousRevision) {
                payloads.add(productDataMapper.toIntegrationEventPayload(
                        product,
                        observation,
                        productDataMapper.toIntegrationEventLines(product, observation)));
            }
        }
        if (!modified.isEmpty()) {
            observationRepository.saveReintegrated(modified.stream().map(current::get).toList());
            productRepository.saveAll(modified);
        }
        if (!payloads.isEmpty()) {
            integrationOutboxHelper.saveRequestOutboxMessages(payloads);
        }
    }

    private static void validateIdentity(
            final @NonNull Resolution current,
            final @NonNull ReintegrationRequest request) {
        if (!current.getResolutionText().equals(request.resolutionText())) {
            throw new ProductDomainException("Resolution 상태 이벤트의 논리 키가 Observation Projection과 다릅니다.");
        }
        if ("ARTICLE".equals(request.resolutionType())) {
            if (request.brandCode() == null || !request.sizeCatalogEntryIds().isEmpty()) {
                throw new ProductDomainException("ARTICLE Resolution 상태 이벤트 형식이 올바르지 않습니다.");
            }
        } else if ("SIZE".equals(request.resolutionType())) {
            if (request.brandCode() != null || request.articleCatalogEntryId() != null) {
                throw new ProductDomainException("SIZE Resolution 상태 이벤트 형식이 올바르지 않습니다.");
            }
        } else {
            throw new ProductDomainException("지원하지 않는 Resolution 상태 이벤트 유형입니다: "
                    + request.resolutionType());
        }
    }

}
