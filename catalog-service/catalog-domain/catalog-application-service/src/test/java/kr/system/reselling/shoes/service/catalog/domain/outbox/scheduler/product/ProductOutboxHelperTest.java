package kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ResolutionEventPayload;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.ProductOutboxRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductOutboxHelperTest {

    private static final Instant NOW = Instant.parse("2026-10-14T01:02:03Z");
    private final ProductOutboxRepository repository = mock(ProductOutboxRepository.class);
    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final ProductOutboxHelper helper = new ProductOutboxHelper(
            repository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void emitsOutboxForCountOnlyChangesAndSkipsAnIdenticalProjection() {
        final UUID targetId = UUID.randomUUID();
        final Resolution resolution = articleResolution(targetId);
        final ResolutionEventPayload current = helper.toPayload(resolution);
        final ResolutionId resolutionId = resolution.getId();
        final ResolutionEventPayload before = new ResolutionEventPayload(
                current.eventId(), current.resolutionId(), current.resolutionType(), current.resolutionText(),
                current.brandCode(), current.status(), current.articleCatalogEntryId(),
                current.sizeCatalogEntryIds(), 2, 1, 1, 0, current.changedAt());

        helper.saveChanged(List.of(resolution), Map.of(resolutionId, current));
        verifyNoInteractions(repository);

        helper.saveChanged(List.of(resolution), Map.of(resolutionId, before));

        @SuppressWarnings("unchecked")
        final var captor = org.mockito.ArgumentCaptor.forClass((Class<List<ProductOutboxMessage>>) (Class<?>) List.class);
        verify(repository).saveAll(captor.capture());
        assertThat(captor.getValue()).singleElement().satisfies(message -> {
            assertThat(message.getResolutionId()).isEqualTo(resolution.getId().getValue());
            final ResolutionEventPayload emitted =
                    objectMapper.readValue(message.getPayload(), ResolutionEventPayload.class);
            assertThat(emitted.candidateCount()).isEqualTo(3);
            assertThat(emitted.pendingCount()).isEqualTo(1);
            assertThat(emitted.resolvedCount()).isEqualTo(1);
            assertThat(emitted.unresolvedCount()).isEqualTo(1);
            assertThat(emitted.articleCatalogEntryId()).isEqualTo(targetId);
        });
    }

    @Test
    void callbackTransitionChangesOnlyOutboxStatus() {
        final UUID id = UUID.randomUUID();
        final UUID flowId = UUID.randomUUID();
        final ProductOutboxMessage message = ProductOutboxMessage.builder()
                .id(id)
                .flowId(flowId)
                .type(kr.system.reselling.shoes.flow.product.FlowConstants.PRODUCT_REINTEGRATION_FLOW_NAME)
                .payload("{}")
                .outboxStatus(OutboxStatus.STARTED)
                .createdAt(NOW)
                .build();
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        helper.updateOutboxMessage(message, OutboxStatus.FAILED);

        assertThat(message.getOutboxStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getId()).isEqualTo(id);
        assertThat(message.getFlowId()).isEqualTo(flowId);
        assertThat(message.getPayload()).isEqualTo("{}");
        verify(repository).save(message);
    }

    private static Resolution articleResolution(final UUID targetId) {
        final Resolution resolution = Resolution.builder()
                .id(new ResolutionId(UUID.randomUUID()))
                .resolutionText(new BindingText("NIKE DUNK"))
                .status(ResolutionStatus.RESOLVED)
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, new CatalogEntryId(targetId)))
                .bindings(List.of(
                        binding(ResolutionStatus.PENDING),
                        binding(ResolutionStatus.RESOLVED),
                        binding(ResolutionStatus.UNRESOLVED)))
                .build();
        return resolution;
    }

    private static ResolutionBinding binding(final ResolutionStatus status) {
        return ResolutionBinding.builder()
                .bindingText(new BindingText("DUNK"))
                .status(status)
                .build();
    }
}
