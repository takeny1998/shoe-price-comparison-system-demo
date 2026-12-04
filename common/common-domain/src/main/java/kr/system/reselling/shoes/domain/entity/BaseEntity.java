package kr.system.reselling.shoes.domain.entity;

import org.jspecify.annotations.Nullable;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
@EqualsAndHashCode(of = "id")
public abstract class BaseEntity<ID> {

    @Setter(AccessLevel.PROTECTED)
    private @Nullable ID id;

}
