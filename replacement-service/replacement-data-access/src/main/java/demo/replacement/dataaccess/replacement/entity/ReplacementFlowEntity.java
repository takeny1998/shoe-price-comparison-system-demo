package demo.replacement.dataaccess.replacement.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "replacement_flow", uniqueConstraints = @UniqueConstraint(columnNames = {"replacement_id"}))
public class ReplacementFlowEntity {
    @Id
    @Column(name = "flow_id", nullable = false)
    private UUID flowId;

    @Column(name = "replacement_id", nullable = false)
    private UUID replacementId;

    public ReplacementFlowEntity(final UUID flowId,
            final UUID replacementId) {
        this.flowId = flowId;
        this.replacementId = replacementId;
    }
}
