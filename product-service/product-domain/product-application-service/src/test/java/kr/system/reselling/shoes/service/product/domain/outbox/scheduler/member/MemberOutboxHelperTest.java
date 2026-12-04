package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.member;

import kr.system.reselling.shoes.saga.integration.SagaConstants;

import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberOutboxMessage;
import kr.system.reselling.shoes.service.product.domain.outbox.model.member.MemberEventPayload;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.MemberOutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MemberOutboxHelperTest {

    private static final Instant NOW = Instant.parse("2026-10-11T00:00:00Z");

    @Test
    void constructsTerminalResponseOutboxInsideTheHelper() throws Exception {
        final MemberOutboxRepository repository = mock(MemberOutboxRepository.class);
        final ObjectMapper objectMapper = mock(ObjectMapper.class);
        final MemberEventPayload response = new MemberEventPayload(
                UUID.randomUUID(),
                UUID.randomUUID(),
                ProfitCalculationStatus.FAILED,
                null,
                List.of("failure one", "failure two"));
        when(objectMapper.writeValueAsString(response)).thenReturn("response-json");
        when(repository.save(any(MemberOutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        final MemberOutboxHelper helper = new MemberOutboxHelper(
                repository,
                objectMapper,
                Clock.fixed(NOW, ZoneOffset.UTC));

        helper.saveResponseOutboxMessage(response);

        final ArgumentCaptor<MemberOutboxMessage> captor =
                ArgumentCaptor.forClass(MemberOutboxMessage.class);
        org.mockito.Mockito.verify(repository).save(captor.capture());
        final MemberOutboxMessage saved = captor.getValue();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getSagaId()).isEqualTo(response.sagaId());
        assertThat(saved.getType()).isEqualTo(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME);
        assertThat(saved.getPayload()).isEqualTo("response-json");
        assertThat(saved.getProfitCalculationStatus()).isEqualTo(ProfitCalculationStatus.FAILED);
        assertThat(saved.getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getProcessedAt()).isNull();
    }
}
