package demo.runner;

import demo.integration.application.mapper.IntegrationApplicationMapper;
import demo.integration.application.ports.input.IntegrationInputPort.IntegrationView;
import demo.integration.application.saga.IntegrationApprovalSaga;
import demo.integration.application.saga.IntegrationContributionSaga;
import demo.integration.application.service.IntegrationApplicationService;
import demo.integration.dataaccess.adapter.MemoryIntegrationRepository;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.domain.service.IntegrationDomainServiceImpl;
import demo.integration.messaging.inbound.IntegrationInbound;
import demo.integration.messaging.mapper.IntegrationMessagingMapper;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.ApprovalRequest;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.CancellationRequest;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.ContributionRequest;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.Message;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.ReleaseRequest;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.Reply;
import demo.integration.messaging.mapper.IntegrationMessagingMapper.StartMessage;
import demo.integration.messaging.outbound.IntegrationOutbound;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PublicationServiceTest {
    @Test
    void processesOnlyTheExpectedReplyForEachCorrelatedRound() {
        var clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        var repository = new MemoryIntegrationRepository(new IntegrationDataAccessMapper());
        var mapper = new IntegrationApplicationMapper();
        var domain = new IntegrationDomainServiceImpl(clock);
        var service = new IntegrationApplicationService(repository, repository, domain, mapper);
        var messageMapper = new IntegrationMessagingMapper();
        var inbound = new IntegrationInbound(service, new IntegrationContributionSaga(repository, repository, domain, mapper),
                new IntegrationApprovalSaga(repository, repository, domain), messageMapper);
        var outbound = new IntegrationOutbound(repository, messageMapper);
        var sent = new ArrayList<Message>();

        var aInput = start("A");
        var a = inbound.start(aInput);
        var b = inbound.start(start("B"));
        assertEquals(a, inbound.start(aInput));
        assertNotEquals(a.integrationId(), a.trackingId());
        assertNotEquals(a.integrationId(), a.sagaId());
        assertEquals("PENDING", a.status());
        inbound.approvalResponse(reply(b, "APPROVED"));
        inbound.contributionResponse(new Reply(a.sagaId(), UUID.randomUUID(), "COMPLETED", List.of()));
        inbound.contributionResponse(new Reply(UUID.randomUUID(), a.integrationId(), "COMPLETED", List.of()));
        assertEquals("STARTED", service.find(b.integrationId()).orElseThrow().sagaStatus());
        assertEquals(List.of(ContributionRequest.class, ContributionRequest.class), flushTypes(outbound, sent));

        inbound.contributionResponse(reply(a, "COMPLETED"));
        inbound.contributionResponse(reply(a, "COMPLETED"));
        assertEquals("PROCESSING", service.find(a.integrationId()).orElseThrow().sagaStatus());
        assertEquals(List.of(ApprovalRequest.class), flushTypes(outbound, sent));
        inbound.approvalResponse(reply(a, "FAILED"));
        inbound.approvalResponse(reply(a, "APPROVED"));
        assertEquals("CANCELLING", service.find(a.integrationId()).orElseThrow().status());
        assertEquals(List.of(CancellationRequest.class), flushTypes(outbound, sent));
        inbound.contributionResponse(reply(a, "CANCELLED"));
        inbound.contributionResponse(reply(a, "CANCELLED"));
        assertEquals("CANCELLED", service.find(a.integrationId()).orElseThrow().status());
        assertEquals("COMPENSATED", service.find(a.integrationId()).orElseThrow().sagaStatus());
        assertTrue(flushTypes(outbound, sent).isEmpty());

        inbound.contributionResponse(reply(b, "COMPLETED"));
        assertEquals(List.of(ApprovalRequest.class), flushTypes(outbound, sent));
        inbound.approvalResponse(reply(b, "APPROVED"));
        inbound.approvalResponse(reply(b, "APPROVED"));
        assertEquals(List.of(ReleaseRequest.class), flushTypes(outbound, sent));
        assertEquals("APPROVED", service.find(b.integrationId()).orElseThrow().status());
        assertEquals("SUCCEEDED", service.find(b.integrationId()).orElseThrow().sagaStatus());
    }

    private static List<Class<?>> flushTypes(IntegrationOutbound outbound, ArrayList<Message> sent) {
        sent.clear();
        while (outbound.publishNext(sent::add)) {
            // 현재 회차 응답이 만든 의무를 확인한다.
        }
        return sent.stream().<Class<?>>map(Object::getClass).toList();
    }

    private static Reply reply(IntegrationView round, String status) {
        return new Reply(round.sagaId(), round.integrationId(), status, List.of());
    }

    private static StartMessage start(String product) {
        return new StartMessage(UUID.randomUUID(), UUID.randomUUID(), 1, "시장", product, "BUY",
                UUID.randomUUID(), BigDecimal.valueOf(100), Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
    }
}
