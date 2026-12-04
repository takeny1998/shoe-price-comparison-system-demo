package kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ProductOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class ProductOutboxHelper {

    private final ProductOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public @NonNull ResolutionEventPayload toPayload(final @NonNull Resolution resolution) {
        final List<ResolutionBinding> bindings = resolution.getBindings();
        return switch (resolution.getVariant()) {
            case ResolutionVariant.Article article -> new ResolutionEventPayload(
                    UUID.randomUUID(),
                    resolution.getId().getValue(),
                    "ARTICLE",
                    resolution.getResolutionText().value(),
                    article.brandCode(),
                    resolution.getStatus(),
                    article.catalogEntryId() == null
                            ? null
                            : article.catalogEntryId().getValue(),
                    List.of(),
                    bindings.size(),
                    count(bindings, ResolutionStatus.PENDING),
                    count(bindings, ResolutionStatus.RESOLVED),
                    count(bindings, ResolutionStatus.UNRESOLVED),
                    clock.instant());
            case ResolutionVariant.Size size -> new ResolutionEventPayload(
                    UUID.randomUUID(),
                    resolution.getId().getValue(),
                    "SIZE",
                    resolution.getResolutionText().value(),
                    null,
                    resolution.getStatus(),
                    null,
                    size.catalogEntryIds().stream()
                            .map(CatalogEntryId::getValue)
                            .toList(),
                    bindings.size(),
                    count(bindings, ResolutionStatus.PENDING),
                    count(bindings, ResolutionStatus.RESOLVED),
                    count(bindings, ResolutionStatus.UNRESOLVED),
                    clock.instant());
        };
    }

    @Transactional
    public void saveAll(final @NonNull List<ResolutionEventPayload> payloads) {
        if (payloads.isEmpty()) {
            return;
        }
        final List<ProductOutboxMessage> messages = payloads.stream()
                .map(payload -> ProductOutboxMessage.builder()
                        .id(UUID.randomUUID())
                        .flowId(UUID.randomUUID())
                        .type(PRODUCT_REINTEGRATION_FLOW_NAME)
                        .resolutionId(payload.resolutionId())
                        .payload(createPayload(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .createdAt(clock.instant())
                        .build())
                .toList();
        outboxRepository.saveAll(messages);
    }

    public void saveChanged(
            final @NonNull List<Resolution> resolutions,
            final @NonNull Map<ResolutionId, ResolutionEventPayload> before) {
        final List<ResolutionEventPayload> changed = resolutions.stream()
                .map(this::toPayload)
                .filter(after -> !sameProjection(
                        before.get(new ResolutionId(after.resolutionId())),
                        after))
                .toList();
        saveAll(changed);
    }

    @Transactional
    public @NonNull ProductOutboxMessage save(final @NonNull ProductOutboxMessage message) {
        return outboxRepository.save(message);
    }

    @Transactional
    public void updateOutboxMessage(
            final @NonNull ProductOutboxMessage message,
            final @NonNull OutboxStatus status) {
        message.setOutboxStatus(status);
        if (status == OutboxStatus.COMPLETED) {
            message.setProcessedAt(clock.instant());
        }
        save(message);
    }

    @Transactional(readOnly = true)
    public @NonNull Optional<List<ProductOutboxMessage>> findAllByStatus(final @NonNull OutboxStatus status) {
        return outboxRepository.findAllByTypeAndStatus(
                PRODUCT_REINTEGRATION_FLOW_NAME,
                status);
    }

    @Transactional
    public void deleteCompleted() {
        outboxRepository.deleteByTypeAndStatus(
                PRODUCT_REINTEGRATION_FLOW_NAME,
                OutboxStatus.COMPLETED);
    }

    private String createPayload(final @NonNull ResolutionEventPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (final JacksonException exception) {
            throw new CatalogDomainException("Resolution 이벤트 Payload 직렬화에 실패했습니다.", exception);
        }
    }

    private static long count(
            final @NonNull List<ResolutionBinding> bindings,
            final @NonNull ResolutionStatus status) {
        return bindings.stream()
                .filter(binding -> binding.getStatus() == status)
                .count();
    }

    private static boolean sameProjection(
            final @NonNull ResolutionEventPayload before,
            final @NonNull ResolutionEventPayload after) {
        return Objects.equals(before.status(), after.status())
                && Objects.equals(
                        before.articleCatalogEntryId(),
                        after.articleCatalogEntryId())
                && Objects.equals(
                        before.sizeCatalogEntryIds(),
                        after.sizeCatalogEntryIds())
                && before.candidateCount() == after.candidateCount()
                && before.pendingCount() == after.pendingCount()
                && before.resolvedCount() == after.resolvedCount()
                && before.unresolvedCount() == after.unresolvedCount();
    }
}
