package kr.system.reselling.shoes.service.member.domain.outbox.scheduler;

import kr.system.reselling.shoes.service.member.domain.exception.MemberApplicationException;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.ProductOutboxRepository;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class OutboxApplicationExceptionContractTest {

    @Test
    void productOutboxDeserializationFailureUsesMemberApplicationException() throws Exception {
        final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
        final ProductOutboxHelper helper = new ProductOutboxHelper(
                mock(ProductOutboxRepository.class), objectMapper, Clock.systemUTC());

        final ProductOutboxMessage message = ProductOutboxMessage.builder()
                .channel(NotificationChannel.DISCORD)
                .createdAt(Instant.parse("2026-10-12T00:00:00Z"))
                .flowId(UUID.randomUUID())
                .id(UUID.randomUUID())
                .memberId(UUID.randomUUID())
                .outboxStatus(OutboxStatus.STARTED)
                .profitCalculationStatus(ProfitCalculationStatus.PENDING)
                .sagaId(UUID.randomUUID())
                .sagaStatus(SagaStatus.STARTED)
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .payload("broken").build();
        assertThatThrownBy(() -> helper.readPayload(message))
                .isInstanceOf(MemberApplicationException.class)
                .hasMessage("Could not read ProductOutbox payload json")
                .hasCauseInstanceOf(JacksonException.class);
    }

}
