package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@SuperBuilder
public class CatalogBinding extends BaseEntity<CatalogBindingId> {

    private BindingText bindingText;

    public void initialize() {
        if (getId() != null) {
            throw new CatalogDomainException(
                    "이미 초기화된 CatalogBinding입니다.");
        }

        setId(new CatalogBindingId(UUID.randomUUID()));
    }

    public void initializeIfNot() {
        if (getId() != null) {
            return;
        }

        initialize();
    }
}
