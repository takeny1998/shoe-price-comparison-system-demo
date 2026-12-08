package demo.member.dataaccess.entity;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import lombok.Builder;

@Builder
public record MemberEntity(
        MemberId id,
        boolean subscribed,
        MembershipGrade grade,
        Money minimumProfit) {}
