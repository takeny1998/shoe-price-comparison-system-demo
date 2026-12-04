package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.mapper.MemberDataMapper;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.subscriptionchannel.SubscriptionChannelOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.UpdateMinimumProfitCommand;
import kr.system.reselling.shoes.service.member.domain.ports.output.discord.DiscordNotificationProvisioningPort;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.DiscordDeliveryTargetRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.MemberRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.security.PasswordEncodingPort;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MemberApplicationServiceImplTest {

    @Test
    void updatesMinimumProfitThroughMemberAggregateAndSavesOnce() {
        final Fixture fixture = new Fixture();
        final UUID memberId = UUID.randomUUID();
        final Member member = Member.builder()
                .id(new MemberId(memberId))
                .email("user@example.com")
                .role(MemberRole.USER)
                .notificationSettings(new NotificationSettings(
                        Map.of(NotificationChannel.DISCORD, true),
                        List.of(new PaymentMethod("카드", "삼성카드")),
                        "MUSINSA",
                        8,
                        true,
                        new Money(new BigDecimal("7500.00"))))
                .build();
        final UpdateMinimumProfitCommand command = new UpdateMinimumProfitCommand(
                memberId,
                new Money(new BigDecimal("12000.00")));
        when(fixture.repository.findById(new MemberId(memberId)))
                .thenReturn(Optional.of(member));

        fixture.service.updateMinimumProfit(command);

        assertThat(member.getNotificationSettings().minimumProfit())
                .isEqualTo(command.minimumProfit());
        assertThat(member.getNotificationSettings().subscribedChannels())
                .containsEntry(NotificationChannel.DISCORD, true);
        assertThat(member.getNotificationSettings().availablePaymentMethods())
                .containsExactly(new PaymentMethod("카드", "삼성카드"));
        assertThat(member.getNotificationSettings().gradeMarketCode())
                .isEqualTo("MUSINSA");
        assertThat(member.getNotificationSettings().gradeLevel())
                .isEqualTo(8);
        assertThat(member.getNotificationSettings().includeEarningBenefits())
                .isTrue();
        verify(fixture.repository, org.mockito.Mockito.times(1))
                .findById(new MemberId(memberId));
        verify(fixture.repository, org.mockito.Mockito.times(1))
                .save(member);
        verifyNoInteractions(fixture.mapper, fixture.domainService, fixture.outboxHelper);
    }

    private static final class Fixture {
        private final MemberRepository repository = mock(MemberRepository.class);
        private final MemberDomainService domainService = mock(MemberDomainService.class);
        private final MemberDataMapper mapper = mock(MemberDataMapper.class);
        private final PasswordEncodingPort passwordEncodingPort = mock(PasswordEncodingPort.class);
        private final SubscriptionChannelOutboxHelper outboxHelper = mock(SubscriptionChannelOutboxHelper.class);
        private final DiscordDeliveryTargetRepository targetRepository = mock(DiscordDeliveryTargetRepository.class);
        private final DiscordNotificationProvisioningPort provisioningPort = mock(DiscordNotificationProvisioningPort.class);
        private final MemberApplicationService service =
                new MemberApplicationServiceImpl(
                        repository,
                        domainService,
                        mapper,
                        passwordEncodingPort,
                        outboxHelper,
                        targetRepository,
                        provisioningPort);
    }
}
