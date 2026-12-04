package kr.system.reselling.shoes.dataaccess.member.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "member_account", uniqueConstraints = @UniqueConstraint(
        name = "uk_member_account_email", columnNames = "email"))
public class MemberEntity {

    @Id
    @Column(name = "member_id")
    private @NonNull UUID memberId;

    @Column(nullable = false, length = 320)
    private @NonNull String email;

    @Column(nullable = false, length = 32)
    private @NonNull String role;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private @Nullable Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private @Nullable Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "member_notification_channel_preference",
            joinColumns = @JoinColumn(name = "member_id", nullable = false,
                    foreignKey = @ForeignKey(name = "fk_member_notification_channel_preference_member")))
    @Fetch(FetchMode.SELECT)
    private @NonNull List<MemberNotificationChannelPreferenceEmbeddable> subscribedChannels = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "member_payment_method",
            joinColumns = @JoinColumn(
                    name = "member_id",
                    nullable = false,
                    foreignKey = @ForeignKey(
                            name = "fk_member_payment_method_member")))
    @jakarta.persistence.OrderColumn(name = "sequence")
    @Fetch(FetchMode.SELECT)
    private @NonNull List<MemberPaymentMethodEmbeddable> availablePaymentMethods = new ArrayList<>();

    @Column(name = "grade_market_code", length = 32)
    private @Nullable String gradeMarketCode;

    @Column(name = "grade_level")
    @JdbcTypeCode(SqlTypes.TINYINT)
    private @Nullable Integer gradeLevel;

    @Column(name = "include_earning_benefits", nullable = false)
    private boolean includeEarningBenefits;

    @Column(name = "minimum_profit", nullable = false, precision = 19, scale = 2)
    private @NonNull BigDecimal minimumProfit;

    @Embedded
    private @Nullable PasswordCredentialEmbeddable passwordCredential;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "member_provider_account",
            joinColumns = @JoinColumn(name = "member_id", nullable = false,
                    foreignKey = @ForeignKey(name = "fk_member_provider_account_member")),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_member_provider_account_issuer_subject",
                    columnNames = {"issuer", "subject"}))
    @Fetch(FetchMode.SELECT)
    private @NonNull List<ProviderAccountEmbeddable> providerAccounts = new ArrayList<>();

    @Builder
    public MemberEntity(final @NonNull UUID memberId,
                        final @NonNull String email,
                        final @NonNull String role,
                        final @Nullable List<MemberNotificationChannelPreferenceEmbeddable> subscribedChannels,
                        final @Nullable List<MemberPaymentMethodEmbeddable> availablePaymentMethods,
                        final @Nullable PasswordCredentialEmbeddable passwordCredential,
                        final @Nullable List<ProviderAccountEmbeddable> providerAccounts,
                        final @Nullable String gradeMarketCode,
                        final @Nullable Integer gradeLevel,
                        final boolean includeEarningBenefits,
                        final @NonNull BigDecimal minimumProfit) {
        this.memberId = memberId;
        this.email = email;
        this.role = role;
        this.passwordCredential = passwordCredential;
        this.gradeMarketCode = gradeMarketCode;
        this.gradeLevel = gradeLevel;
        this.includeEarningBenefits = includeEarningBenefits;
        this.minimumProfit = minimumProfit;
        if (subscribedChannels != null) this.subscribedChannels.addAll(subscribedChannels);
        if (availablePaymentMethods != null) this.availablePaymentMethods.addAll(availablePaymentMethods);
        if (providerAccounts != null) this.providerAccounts.addAll(providerAccounts);
    }

}
