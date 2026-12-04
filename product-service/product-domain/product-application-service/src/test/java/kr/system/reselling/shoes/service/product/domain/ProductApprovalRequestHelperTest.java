package kr.system.reselling.shoes.service.product.domain;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductIntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.Product;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationAcceptedEvent;
import kr.system.reselling.shoes.service.product.domain.event.IntegrationApprovalEvent;
import kr.system.reselling.shoes.service.product.domain.mapper.ProductDataMapper;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationEventPayload;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration.IntegrationOutboxHelper;
import kr.system.reselling.shoes.service.product.domain.ports.input.message.listener.ProductMessageListener.ApprovalRequest;
import kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.IntegrationApprovalRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ObservationRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.ProductRepository;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.system.reselling.shoes.saga.integration.SagaConstants.INTEGRATION_SAGA_NAME;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProductApprovalRequestHelperTest {

    private static final UUID SAGA_ID = UUID.randomUUID();
    private static final UUID INTEGRATION_ID = UUID.randomUUID();
    private static final UUID OBSERVATION_ID = UUID.randomUUID();
    private static final ProductId STABLE_PRODUCT_ID = new ProductId(UUID.randomUUID());
    private static final UUID PRODUCT_OPTION_ID = UUID.randomUUID();
    private static final Instant OBSERVED_AT = Instant.parse("2026-08-27T00:00:00Z");
    private static final Instant CREATED_AT = OBSERVED_AT.plusSeconds(1);

    private ObservationRepository observationRepository;
    private ProductRepository productRepository;
    private IntegrationApprovalRepository integrationApprovalRepository;
    private ProductDomainService productDomainService;
    private ProductDataMapper productDataMapper;
    private IntegrationOutboxHelper integrationOutboxHelper;
    private ProductApprovalResponseMessagePublisher responseMessagePublisher;
    private ProductApprovalRequestHelper helper;

    @BeforeEach
    void setUp() {
        observationRepository = mock(ObservationRepository.class);
        productRepository = mock(ProductRepository.class);
        integrationApprovalRepository = mock(IntegrationApprovalRepository.class);
        productDomainService = mock(ProductDomainService.class);
        productDataMapper = mock(ProductDataMapper.class);
        integrationOutboxHelper = mock(IntegrationOutboxHelper.class);
        responseMessagePublisher = mock(ProductApprovalResponseMessagePublisher.class);
        helper = new ProductApprovalRequestHelper(observationRepository, productRepository,
                integrationApprovalRepository, productDomainService,
                productDataMapper, integrationOutboxHelper, responseMessagePublisher, Clock.systemUTC());
    }

    @ParameterizedTest
    @EnumSource(value = IntegrationApprovalStatus.class, names = {"APPROVED", "FAILED"})
    void completedReplayPrecedesProductLookup(final IntegrationApprovalStatus status) {
        final IntegrationOutboxMessage completed = IntegrationOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(SAGA_ID)
                .createdAt(CREATED_AT)
                .type(INTEGRATION_SAGA_NAME)
                .payload("{}")
                .integrationApprovalStatus(status)
                .outboxStatus(OutboxStatus.COMPLETED)
                .build();
        when(integrationOutboxHelper.getCompletedApprovalResponseBySagaIdAndApprovalStatus(SAGA_ID, status))
                .thenReturn(Optional.of(completed));

        helper.acceptIntegration(request());

        verify(responseMessagePublisher).publish(eq(completed), any());
        verifyNoInteractions(observationRepository, productRepository, integrationApprovalRepository,
                productDomainService, productDataMapper);
    }

    @Test
    void missingObservationDoesNotCreateApproval() {
        final IntegrationEventPayload payload = IntegrationEventPayload.builder()
                .integrationId(INTEGRATION_ID)
                .observationId(OBSERVATION_ID)
                .integrationApprovalStatus(IntegrationApprovalStatus.FAILED)
                .failureMessages(List.of("stale"))
                .createdAt(CREATED_AT)
                .build();
        when(integrationOutboxHelper.getCompletedApprovalResponseBySagaIdAndApprovalStatus(SAGA_ID,
                IntegrationApprovalStatus.APPROVED)).thenReturn(Optional.empty());
        when(observationRepository.findById(any(ObservationId.class))).thenReturn(Optional.empty());
        when(productDataMapper.toStaleProductIntegrationEventPayload(eq(request()), any(Instant.class)))
                .thenReturn(payload);

        helper.acceptIntegration(request());

        verify(observationRepository).findById(any(ObservationId.class));
        verifyNoInteractions(integrationApprovalRepository, productDomainService, responseMessagePublisher);
        verify(productDataMapper).toStaleProductIntegrationEventPayload(eq(request()), any(Instant.class));
        verify(integrationOutboxHelper).saveResponseOutboxMessage(
                payload, IntegrationApprovalStatus.FAILED, OutboxStatus.STARTED, SAGA_ID);
    }

    @Test
    void presentProductPassesRevisionToDomainAndStoresApproval() {
        final Observation observation = mock(Observation.class);
        final Product product = mock(Product.class);
        final ObservationId observationId = new ObservationId(OBSERVATION_ID);
        final IntegrationApproval approval = mock(IntegrationApproval.class);
        final IncomingIntegration incoming = new IncomingIntegration(new IntegrationId(INTEGRATION_ID), 7L, OBSERVED_AT);
        final IntegrationApprovalEvent event = new IntegrationAcceptedEvent(approval, CREATED_AT);
        final IntegrationEventPayload payload = IntegrationEventPayload.builder()
                .integrationId(INTEGRATION_ID)
                .observationId(OBSERVATION_ID)
                .integrationApprovalStatus(IntegrationApprovalStatus.APPROVED)
                .failureMessages(List.of())
                .createdAt(CREATED_AT)
                .build();

        when(integrationOutboxHelper.getCompletedApprovalResponseBySagaIdAndApprovalStatus(SAGA_ID,
                IntegrationApprovalStatus.APPROVED)).thenReturn(Optional.empty());
        when(observationRepository.findById(observationId)).thenReturn(Optional.of(observation));
        when(observation.getProductId()).thenReturn(STABLE_PRODUCT_ID);
        when(productRepository.findByIdForUpdate(STABLE_PRODUCT_ID)).thenReturn(Optional.of(product));
        when(productDataMapper.toIncomingIntegration(request())).thenReturn(incoming);
        when(productDomainService.acceptIntegration(eq(product), eq(observation), eq(incoming), anyList()))
                .thenReturn(event);
        when(productDataMapper.toIntegrationEventPayload(event)).thenReturn(payload);

        helper.acceptIntegration(request());

        final InOrder order = inOrder(observationRepository, productRepository, productDomainService);
        order.verify(observationRepository).findById(observationId);
        order.verify(productRepository).findByIdForUpdate(STABLE_PRODUCT_ID);
        order.verify(productDomainService).acceptIntegration(eq(product), eq(observation), eq(incoming), anyList());
        verify(integrationApprovalRepository).save(approval);
        verify(integrationOutboxHelper).saveResponseOutboxMessage(payload, IntegrationApprovalStatus.APPROVED,
                OutboxStatus.STARTED, SAGA_ID);
    }

    @Test
    void cancellationDoesNotLookupLatestProduct() {
        final IntegrationApproval approval = mock(IntegrationApproval.class);
        final IntegrationEventPayload payload = IntegrationEventPayload.builder()
                .integrationId(INTEGRATION_ID)
                .observationId(OBSERVATION_ID)
                .integrationApprovalStatus(IntegrationApprovalStatus.CANCELLED)
                .failureMessages(List.of())
                .createdAt(CREATED_AT)
                .build();
        final IntegrationAcceptedEvent event = new IntegrationAcceptedEvent(approval, CREATED_AT);

        when(integrationOutboxHelper.getCompletedApprovalResponseBySagaIdAndApprovalStatus(SAGA_ID,
                IntegrationApprovalStatus.CANCELLED)).thenReturn(Optional.empty());
        when(integrationApprovalRepository.findByIntegrationId(new IntegrationId(INTEGRATION_ID)))
                .thenReturn(Optional.of(approval));
        when(productDomainService.cancelIntegration(eq(approval), anyList())).thenReturn(event);
        when(productDataMapper.toIntegrationEventPayload(event)).thenReturn(payload);

        helper.cancelIntegration(request());

        verifyNoInteractions(observationRepository, productRepository);
        verify(productDomainService).cancelIntegration(eq(approval), anyList());
        verify(integrationApprovalRepository).save(approval);
        verify(integrationOutboxHelper).saveResponseOutboxMessage(payload, IntegrationApprovalStatus.CANCELLED,
                OutboxStatus.STARTED, SAGA_ID);
    }

    private ApprovalRequest request() {
        return ApprovalRequest.builder().sagaId(SAGA_ID).integrationId(INTEGRATION_ID).observationId(OBSERVATION_ID)
                .revision(7L)
                .integratedAt(OBSERVED_AT).createdAt(CREATED_AT)
                .productIntegrationStatus(ProductIntegrationStatus.PENDING).build();
    }
}
