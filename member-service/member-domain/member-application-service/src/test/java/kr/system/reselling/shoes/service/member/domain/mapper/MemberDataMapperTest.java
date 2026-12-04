package kr.system.reselling.shoes.service.member.domain.mapper;

import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.RegisterByProviderAccountCommand;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThat;

class MemberDataMapperTest {

    private final MemberDataMapper mapper = new MemberDataMapper();

    @Test
    void mapsProviderRegistrationWithTrimmedEmailAndUserRole() {
        final RegisterByProviderAccountCommand command = RegisterByProviderAccountCommand.builder()
                .issuer("https://discord.com")
                .subject("discord-user")
                .email("  discord@example.com  ")
                .build();

        final Member member = mapper.toMember(command);

        assertThat(member.getEmail()).isEqualTo("discord@example.com");
        assertThat(member.getRole()).isEqualTo(MemberRole.USER);
        assertThat(member.getProviderAccounts()).hasSize(1);
        assertThat(member.getProviderAccounts().getFirst().getIssuer()).isEqualTo("https://discord.com");
        assertThat(member.getProviderAccounts().getFirst().getSubject()).isEqualTo("discord-user");
        assertThat(member.getNotificationSettings()).isNotNull();
        assertThat(member.getNotificationSettings().subscribedChannels()).isEmpty();
        assertThat(member.getNotificationSettings().availablePaymentMethods()).isEmpty();
        assertThat(member.getNotificationSettings().gradeMarketCode()).isNull();
        assertThat(member.getNotificationSettings().gradeLevel()).isNull();
        assertThat(member.getNotificationSettings().includeEarningBenefits()).isFalse();
        assertThat(member.getNotificationSettings().minimumProfit())
                .isEqualTo(NotificationSettings.DEFAULT_MINIMUM_PROFIT);
    }

}
