package demo.member.domain;

import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.domain.entity.Member;
import demo.member.domain.exception.MemberDomainException;
import demo.member.domain.valueobject.NotificationSettings;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class MemberDomainServiceTest {
    @Test
    void rejectsRegisteringTheSameMemberBeforeChangingItsIdentity() {
        final MemberDomainService service = new MemberDomainServiceImpl(Clock.systemUTC());
        final NotificationSettings settings = new NotificationSettings(true, MembershipGrade.LEVEL_0,
                new Money(BigDecimal.ZERO));
        final Member member = Member.builder().settings(settings).build();
        assertNull(member.id());

        assertSame(member, service.register(member).member());
        final MemberId assigned = member.memberId();
        assertThrows(MemberDomainException.class, () -> service.register(member));
        assertEquals(assigned, member.id());
        assertSame(settings, member.settings());
    }
}
