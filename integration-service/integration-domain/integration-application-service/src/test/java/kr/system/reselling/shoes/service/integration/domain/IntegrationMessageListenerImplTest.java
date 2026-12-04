package kr.system.reselling.shoes.service.integration.domain;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import static kr.system.reselling.shoes.flow.observation.FlowConstants.OBSERVATION_FLOW_NAME;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntegrationMessageListenerImplTest {

    private final IntegrationContributionSaga contributionSaga = mock(IntegrationContributionSaga.class);
    private final IntegrationApprovalSaga approvalSaga = mock(IntegrationApprovalSaga.class);
    private final IntegrationDataMapper mapper = mock(IntegrationDataMapper.class);
    private final IntegrationCreateHelper createHelper = mock(IntegrationCreateHelper.class);
    private final IntegrationCreateResponseMessagePublisher responsePublisher = mock(IntegrationCreateResponseMessagePublisher.class);
    private final ObservationOutboxHelper outboxHelper = mock(ObservationOutboxHelper.class);
    private final IntegrationMessageListenerImpl listener = new IntegrationMessageListenerImpl(
            contributionSaga,
            approvalSaga,
            mapper,
            createHelper,
            responsePublisher,
            outboxHelper,
            Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void replaysCompletedObservationResponseWithoutCreatingIntegrationAgain() {
        final IntegrationMessageListener.CreationRequest request = creationRequest();
        final ObservationOutboxMessage completed = ObservationOutboxMessage.builder()
                .createdAt(request.observedAt())
                .integrationStatus(IntegrationStatus.PENDING)
                .type(OBSERVATION_FLOW_NAME)
                .id(UUID.randomUUID())
                .flowId(request.flowId())
                .payload("{}")
                .outboxStatus(OutboxStatus.COMPLETED)
                .build();
        when(outboxHelper.getCompletedObservationMessageByFlowIdAndOutboxStatus(
                request.flowId(), OutboxStatus.COMPLETED)).thenReturn(Optional.of(completed));

        listener.createIntegration(request);

        @SuppressWarnings("unchecked")
        final ArgumentCaptor<BiConsumer<ObservationOutboxMessage, OutboxStatus>> callbackCaptor =
                ArgumentCaptor.forClass(BiConsumer.class);
        verify(responsePublisher).publish(eq(completed), callbackCaptor.capture());
        callbackCaptor.getValue().accept(completed, OutboxStatus.COMPLETED);
        verify(outboxHelper).updateOutboxMessage(completed, OutboxStatus.COMPLETED);
        verifyNoInteractions(mapper, createHelper);
    }

    @Test
    void dispatchesContributionCancellationToCompensationSaga() {
        final IntegrationMessageListener.ContributionResponse response =
                IntegrationMessageListener.ContributionResponse.builder()
                        .sagaId(UUID.randomUUID())
                        .integrationId(UUID.randomUUID())
                        .contributionId(UUID.randomUUID())
                        .contributionStatus(kr.system.reselling.shoes.domain.valueobject.ContributionStatus.CANCELLED)
                        .failureMessages(List.of())
                        .createdAt(Instant.parse("2026-08-31T09:00:00Z"))
                        .build();

        listener.onContributionCancelled(response);

        verify(contributionSaga).rollback(response);
    }

    @Test
    void validatesNewRequestsBeforeCreatingIntegration() {
        final IntegrationMessageListener.CreationRequest valid = creationRequest();
        final IntegrationMessageListener.CreationRequest invalid = new IntegrationMessageListener.CreationRequest(
                valid.flowId(), valid.observationId(), null, valid.marketCode(), valid.marketProductCode(),
                valid.tradeType(), valid.validUntil(), valid.observedAt(), valid.lines());
        when(outboxHelper.getCompletedObservationMessageByFlowIdAndOutboxStatus(
                invalid.flowId(), OutboxStatus.COMPLETED)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> listener.createIntegration(invalid))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(exception -> assertThat(((ConstraintViolationException) exception).getConstraintViolations())
                        .anySatisfy(violation -> assertThat(violation.getPropertyPath().toString())
                                .isEqualTo("revision")));
        verifyNoInteractions(createHelper, mapper, responsePublisher);
    }

    @Test
    void replaysCompletedResponseBeforeValidatingUnusedRequestFields() {
        final UUID flowId = UUID.randomUUID();
        final IntegrationMessageListener.CreationRequest replay = new IntegrationMessageListener.CreationRequest(
                flowId, null, null, null, null, null, null, null, null);
        final ObservationOutboxMessage completed = ObservationOutboxMessage.builder()
                .createdAt(Instant.parse("2026-08-31T09:00:00Z"))
                .integrationStatus(IntegrationStatus.PENDING)
                .type(OBSERVATION_FLOW_NAME)
                .id(UUID.randomUUID()).flowId(flowId).payload("{}").outboxStatus(OutboxStatus.COMPLETED).build();
        when(outboxHelper.getCompletedObservationMessageByFlowIdAndOutboxStatus(flowId, OutboxStatus.COMPLETED))
                .thenReturn(Optional.of(completed));

        listener.createIntegration(replay);

        verify(responsePublisher).publish(eq(completed), any());
        verifyNoInteractions(createHelper, mapper);
    }

    private static IntegrationMessageListener.CreationRequest creationRequest() {
        final Instant observedAt = Instant.parse("2026-08-31T09:00:00Z");
        return IntegrationMessageListener.CreationRequest.builder()
                .flowId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .revision(1L)
                .marketCode("POIZON")
                .marketProductCode("P-1")
                .tradeType(TradeType.SELLING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .lines(List.of(IntegrationMessageListener.CreationRequest.Line.builder()
                        .articleId(UUID.randomUUID())
                        .sizeIds(List.of(UUID.randomUUID()))
                        .sellingPrice(new BigDecimal("100000"))
                        .buyingPrice(null)
                        .build()))
                .build();
    }

}
