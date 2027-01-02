package demo.market.dataaccess.update.entity;

import demo.common.dataaccess.converter.FailureMessagesConverter;
import demo.common.domain.valueobject.UpdateStatus;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "market_update", uniqueConstraints = @UniqueConstraint(columnNames = {"replacement_id"}))
public class UpdateEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "replacement_id", nullable = false)
    private UUID replacementId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "market_code", nullable = false)
    private String marketCode;

    @Column(name = "revision", nullable = false)
    private long revision;

    @Column(name = "collected_at", nullable = false, secondPrecision = 9)
    private Instant collectedAt;

    @Column(name = "valid_until", nullable = false, secondPrecision = 9)
    private Instant validUntil;

    @Embedded
    private UpdateItemEmbeddable item;

    @OneToMany(mappedBy = "update", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    private List<ItemHistoryEntity> histories = new ArrayList<>();

    @Convert(converter = FailureMessagesConverter.class)
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "failure_messages", nullable = false, length = org.hibernate.Length.LONG32)
    private List<String> failureMessages = new ArrayList<>();

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Column(name = "confirmed_at", secondPrecision = 9)
    private @Nullable Instant confirmedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UpdateStatus status;

    @Builder
    public UpdateEntity(final UUID id,
            final UUID replacementId,
            final UUID productId,
            final String marketCode,
            final long revision,
            final Instant collectedAt,
            final Instant validUntil,
            final UpdateItemEmbeddable item,
            final List<ItemHistoryEntity> histories,
            final List<String> failureMessages,
            final Instant createdAt,
            final @Nullable Instant confirmedAt,
            final UpdateStatus status) {
        this.id = id;
        this.replacementId = replacementId;
        this.productId = productId;
        this.marketCode = marketCode;
        this.revision = revision;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.item = item;
        for (final ItemHistoryEntity history : histories) {
            this.histories.add(history);
            history.setUpdate(this);
        }

        this.failureMessages = new ArrayList<>(failureMessages);
        this.createdAt = createdAt;
        this.confirmedAt = confirmedAt;
        this.status = status;
    }
}
