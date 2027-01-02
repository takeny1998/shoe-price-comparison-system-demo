package demo.notification.dataaccess.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record MemberOpportunityId(
        @Column(name = "opportunity_id", nullable = false) String opportunityId,
        @Column(name = "member_id", nullable = false) String memberId) implements Serializable {}
