package demo.common.domain.entity;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.SuperBuilder;
import org.jspecify.annotations.Nullable;
import lombok.experimental.Accessors;

@Getter
@SuperBuilder
@EqualsAndHashCode(of = "id")
@Accessors(fluent = true)
public abstract class BaseEntity<ID extends @Nullable Object> {
    private ID id;

    protected BaseEntity(final ID id) {
        this.id = id;
    }

    protected void setId(final ID id) {
        this.id = id;
    }
}
