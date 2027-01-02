package demo.market.dataaccess.comparison.entity;

import demo.common.dataaccess.converter.FailureMessagesConverter;
import demo.market.domain.valueobject.ComparisonStatus;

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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "comparison")
public class ComparisonEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "update_id", nullable = false)
    private UUID updateId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "comparison_item", joinColumns = @JoinColumn(name = "comparison_id"))
    @Column(name = "item_id", nullable = false)
    @Fetch(FetchMode.SELECT)
    private List<UUID> itemIds = new ArrayList<>();

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ComparisonStatus status;

    @OneToMany(mappedBy = "comparison", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    private List<ProfitEntity> profits = new ArrayList<>();

    @Convert(converter = FailureMessagesConverter.class)
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "failure_messages", nullable = false, length = org.hibernate.Length.LONG32)
    private List<String> failureMessages = new ArrayList<>();

    @Builder
    public ComparisonEntity(final UUID id,
            final UUID updateId,
            final List<UUID> itemIds,
            final Instant createdAt,
            final ComparisonStatus status,
            final List<ProfitEntity> profits,
            final List<String> failureMessages) {
        this.id = id;
        this.updateId = updateId;
        this.itemIds = new ArrayList<>(itemIds);
        this.createdAt = createdAt;
        this.status = status;
        for (final ProfitEntity profit : profits) {
            this.profits.add(profit);
            profit.setComparison(this);
        }

        this.failureMessages = new ArrayList<>(failureMessages);
    }
}
