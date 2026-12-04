package kr.system.reselling.shoes.service.member.domain.saga;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import kr.system.reselling.shoes.service.member.domain.MemberSagaHelper;
import kr.system.reselling.shoes.service.member.domain.NotificationDomainService;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationFailedEvent;
import kr.system.reselling.shoes.service.member.domain.mapper.NotificationDataMapper;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;
import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityPayload;
import kr.system.reselling.shoes.service.member.domain.outbox.model.product.ProductOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.delivery.DeliveryOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.opportunity.OpportunityOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.product.ProductOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import kr.system.reselling.shoes.service.member.domain.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.DiscordDeliveryTargetRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.MemberRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.NotificationRepository;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class MemberProfitCalculationSagaTest {
    private static final Instant NOW = Instant.parse("2026-10-11T00:00:00Z");

    @Test
    void calculatedBelowMinimumWritesReceiptWithoutDeliveryAndSucceedsSaga() {
        final Fixture fixture = new Fixture();
        fixture.stubStartedOutbox();
        final NotificationCalculatedEvent event = fixture.calculatedBelowMinimumEvent();
        final ProfitCalculationResponse response = fixture.completedResponse("4999.00");
        fixture.stubCalculatedResponse(event, response);

        fixture.saga.process(response);

        verify(fixture.notificationRepository).save(fixture.notification);
        verify(fixture.productOutboxHelper, never()).readPayload(fixture.outbox);
        verifyNoInteractions(fixture.deliveryOutboxHelper);
        verify(fixture.opportunityOutboxHelper).saveOpportunityOutboxMessage(
                fixture.receipt,
                OutboxStatus.STARTED,
                fixture.candidate.flowId(),
                fixture.candidate.memberId(),
                fixture.candidate.channel());
        assertThat(fixture.notification.getStatus()).isEqualTo(NotificationStatus.CALCULATED);
        assertThat(fixture.outbox.getSagaStatus()).isEqualTo(SagaStatus.SUCCEEDED);
    }

    @Test
    void completedFailedNotificationIsSavedWithReceiptButWithoutDelivery() {
        final Fixture fixture = new Fixture();
        fixture.stubStartedOutbox();
        final NotificationFailedEvent event = fixture.failedEvent(List.of("not profitable"));
        final ProfitCalculationResponse response = fixture.completedResponse("0.00");
        fixture.stubFailedResponse(event, response, fixture.member, false, false);

        fixture.saga.process(response);

        verify(fixture.notificationRepository).save(fixture.notification);
        verifyNoInteractions(fixture.deliveryOutboxHelper);
        verify(fixture.opportunityOutboxHelper).saveOpportunityOutboxMessage(
                fixture.receipt,
                OutboxStatus.STARTED,
                fixture.candidate.flowId(),
                fixture.candidate.memberId(),
                fixture.candidate.channel());
        assertThat(fixture.notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(fixture.notification.getFailureMessages()).containsExactly("not profitable");
        assertThat(fixture.outbox.getSagaStatus()).isEqualTo(SagaStatus.FAILED);
    }

    @Test
    void missingMemberCreatesAndSavesFailedNotification() {
        final Fixture fixture = new Fixture();
        fixture.stubStartedOutbox();
        when(fixture.memberRepository.findById(fixture.member.getId())).thenReturn(Optional.empty());
        when(fixture.notificationDataMapper.toNotification(fixture.outbox)).thenReturn(fixture.notification);
        final NotificationFailedEvent event = fixture.failedEvent(
                List.of("Notification 대상 Member가 존재하지 않습니다."));
        when(fixture.notificationDomainService.createNotification(
                fixture.notification,
                null,
                ProfitCalculationStatus.COMPLETED,
                money("5000.00"),
                List.of(),
                false)).thenReturn(event);
        when(fixture.notificationDataMapper.toOpportunityPayload(event)).thenReturn(fixture.receipt);

        fixture.saga.process(fixture.completedResponse());

        verify(fixture.notificationRepository).save(fixture.notification);
        verifyNoInteractions(fixture.discordDeliveryTargetRepository, fixture.deliveryOutboxHelper);
        assertThat(fixture.notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(fixture.outbox.getSagaStatus()).isEqualTo(SagaStatus.FAILED);
    }

    @Test
    void failedProductResponsePersistsNotificationFailureMessagesAndFailedSagaState() {
        final Fixture fixture = new Fixture();
        fixture.stubStartedOutbox();
        final ProfitCalculationResponse response = fixture.failedResponse();
        final NotificationFailedEvent event = fixture.failedEvent(response.failureMessages());
        fixture.stubFailedResponse(event, response, fixture.member, false, true);

        fixture.saga.rollback(response);

        verify(fixture.notificationRepository).save(fixture.notification);
        verifyNoInteractions(fixture.discordDeliveryTargetRepository, fixture.deliveryOutboxHelper);
        verify(fixture.opportunityOutboxHelper).saveOpportunityOutboxMessage(
                fixture.receipt,
                OutboxStatus.STARTED,
                fixture.candidate.flowId(),
                fixture.candidate.memberId(),
                fixture.candidate.channel());
        verify(fixture.productOutboxHelper).save(fixture.outbox);
        assertThat(fixture.notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(fixture.notification.getFailureMessages())
                .containsExactly("buying product unavailable");
        assertThat(fixture.outbox.getProfitCalculationStatus()).isEqualTo(ProfitCalculationStatus.FAILED);
        assertThat(fixture.outbox.getSagaStatus()).isEqualTo(SagaStatus.FAILED);
        assertThat(fixture.outbox.getProcessedAt()).isEqualTo(NOW);
    }

    @Test
    void absentOutboxAndTerminalDuplicateResponsePerformNoWrites() {
        final Fixture absent = new Fixture();
        when(absent.productOutboxHelper.getBySagaId(
                absent.sagaId, SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                .thenReturn(Optional.empty());

        absent.saga.process(absent.completedResponse());

        verify(absent.productOutboxHelper).getBySagaId(
                absent.sagaId, SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME);
        verifyNoMoreInteractions(absent.productOutboxHelper);
        verifyNoInteractions(absent.memberRepository, absent.notificationDataMapper,
                absent.notificationDomainService, absent.notificationRepository,
                absent.discordDeliveryTargetRepository, absent.deliveryOutboxHelper,
                absent.opportunityOutboxHelper);

        final Fixture terminal = new Fixture();
        terminal.outbox.setSagaStatus(SagaStatus.SUCCEEDED);
        when(terminal.productOutboxHelper.getBySagaId(
                terminal.sagaId, SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                .thenReturn(Optional.of(terminal.outbox));

        terminal.saga.process(terminal.completedResponse());

        verify(terminal.productOutboxHelper).getBySagaId(
                terminal.sagaId, SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME);
        verifyNoMoreInteractions(terminal.productOutboxHelper);
        verifyNoInteractions(terminal.memberRepository, terminal.notificationDataMapper,
                terminal.notificationDomainService, terminal.notificationRepository,
                terminal.discordDeliveryTargetRepository, terminal.deliveryOutboxHelper,
                terminal.opportunityOutboxHelper);
    }

    private static final class Fixture {
        private final ProductOutboxHelper productOutboxHelper = mock(ProductOutboxHelper.class);
        private final OpportunityOutboxHelper opportunityOutboxHelper = mock(OpportunityOutboxHelper.class);
        private final MemberRepository memberRepository = mock(MemberRepository.class);
        private final NotificationDataMapper notificationDataMapper = mock(NotificationDataMapper.class);
        private final NotificationDomainService notificationDomainService = mock(NotificationDomainService.class);
        private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
        private final DiscordDeliveryTargetRepository discordDeliveryTargetRepository =
                mock(DiscordDeliveryTargetRepository.class);
        private final DeliveryOutboxHelper deliveryOutboxHelper = mock(DeliveryOutboxHelper.class);
        private final UUID sagaId = UUID.randomUUID();
        private final UUID flowId = UUID.randomUUID();
        private final CreationRequest candidate = CreationRequest.builder()
                .memberId(UUID.randomUUID())
                .channel(NotificationChannel.DISCORD)
                .flowId(flowId)
                .profitId(flowId)
                .sellingMarketCode("KREAM")
                .sellingMarketProductCode("SELL-1")
                .buyingMarketCode("MUSINSA")
                .buyingMarketProductCode("BUY-1")
                .articleId(UUID.randomUUID())
                .sizeId(UUID.randomUUID())
                .build();
        private final ProductOutboxMessage outbox = ProductOutboxMessage.builder()
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .type(SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME)
                .memberId(candidate.memberId())
                .channel(candidate.channel())
                .flowId(candidate.flowId())
                .payload("request-json")
                .profitCalculationStatus(ProfitCalculationStatus.PENDING)
                .sagaStatus(SagaStatus.STARTED)
                .outboxStatus(OutboxStatus.COMPLETED)
                .createdAt(NOW)
                .build();
        private final Member member = Member.builder()
                .email("user@example.com")
                .notificationSettings(new NotificationSettings(
                        Map.of(), List.of(), null, null, false, NotificationSettings.DEFAULT_MINIMUM_PROFIT))
                .role(MemberRole.USER)
                .id(new MemberId(candidate.memberId()))
                .build();
        private final Notification notification = Notification.builder()
                .memberId(member.getId())
                .channel(candidate.channel())
                .profitId(candidate.profitId())
                .build();
        private final DiscordDeliveryTarget target = new DiscordDeliveryTarget(
                member.getId(), "discord-user", "discord-channel");
        private final OpportunityPayload receipt = OpportunityPayload.builder()
                .profitId(candidate.profitId()).acceptedAt(NOW).build();
        private final MemberProfitCalculationSaga saga = new MemberProfitCalculationSaga(
                productOutboxHelper,
                opportunityOutboxHelper,
                memberRepository,
                notificationDataMapper,
                notificationDomainService,
                notificationRepository,
                discordDeliveryTargetRepository,
                deliveryOutboxHelper,
                new MemberSagaHelper(),
                Clock.fixed(NOW, ZoneOffset.UTC));

        private void stubStartedOutbox() {
            when(productOutboxHelper.getBySagaId(sagaId, SagaConstants.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                    .thenReturn(Optional.of(outbox));
            when(memberRepository.findById(member.getId())).thenReturn(Optional.of(member));
            when(notificationDataMapper.toNotification(outbox)).thenReturn(notification);
        }

        private void stubCalculatedResponse(
                final NotificationCalculatedEvent event,
                final ProfitCalculationResponse response) {
            when(discordDeliveryTargetRepository.findByMemberId(member.getId())).thenReturn(Optional.of(target));
            when(notificationDomainService.createNotification(
                    notification,
                    member,
                    response.profitCalculationStatus(),
                    response.profit(),
                    response.failureMessages(),
                    true)).thenReturn(event);
            when(notificationDataMapper.toOpportunityPayload(event)).thenReturn(receipt);
        }

        private void stubFailedResponse(
                final NotificationFailedEvent event,
                final ProfitCalculationResponse response,
                final Member resolvedMember,
                final boolean deliveryTargetAvailable,
                final boolean failedProductResponse) {
            if (failedProductResponse) {
                when(memberRepository.findById(member.getId())).thenReturn(Optional.of(resolvedMember));
            } else if (!deliveryTargetAvailable) {
                when(discordDeliveryTargetRepository.findByMemberId(member.getId())).thenReturn(Optional.empty());
            }
            when(notificationDomainService.createNotification(
                    notification,
                    resolvedMember,
                    response.profitCalculationStatus(),
                    response.profit(),
                    response.failureMessages(),
                    deliveryTargetAvailable)).thenReturn(event);
            when(notificationDataMapper.toOpportunityPayload(event)).thenReturn(receipt);
        }

        private NotificationCalculatedEvent calculatedBelowMinimumEvent() {
            notification.initialize(NOW);
            notification.calculate();
            return NotificationCalculatedEvent.builder()
                    .notification(notification)
                    .profit(money("4999.00"))
                    .createdAt(NOW)
                    .build();
        }

        private NotificationFailedEvent failedEvent(final List<String> messages) {
            notification.initialize(NOW);
            notification.fail(messages);
            return NotificationFailedEvent.builder()
                    .notification(notification)
                    .createdAt(NOW)
                    .build();
        }

        private ProfitCalculationResponse completedResponse() {
            return completedResponse("5000.00");
        }

        private ProfitCalculationResponse completedResponse(
                final String profit) {
            return new ProfitCalculationResponse(
                    sagaId,
                    UUID.randomUUID(),
                    ProfitCalculationStatus.COMPLETED,
                    money(profit),
                    List.of());
        }

        private ProfitCalculationResponse failedResponse() {
            return new ProfitCalculationResponse(
                    sagaId,
                    UUID.randomUUID(),
                    ProfitCalculationStatus.FAILED,
                    null,
                    List.of("buying product unavailable"));
        }
    }

    private static Money money(final String amount) {
        return new Money(new BigDecimal(amount));
    }
}
