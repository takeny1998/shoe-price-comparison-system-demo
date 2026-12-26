package demo.common.domain.entity;

import org.jspecify.annotations.Nullable;
import lombok.experimental.SuperBuilder;

@SuperBuilder
public abstract class AggregateRoot<ID extends @Nullable Object> extends BaseEntity<ID> {
    protected AggregateRoot(final ID id) {
        super(id);
    }
}
