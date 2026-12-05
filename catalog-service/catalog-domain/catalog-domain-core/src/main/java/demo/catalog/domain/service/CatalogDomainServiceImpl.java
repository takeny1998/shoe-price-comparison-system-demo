package demo.catalog.domain.service;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class CatalogDomainServiceImpl implements CatalogDomainService {
    private final Clock clock;

    public CatalogDomainServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public CatalogEntryRegisteredEvent registerEntry(CatalogEntry target, List<CatalogEntry> owners, BindingText text) {
        if (CatalogEntry.registrationTarget(owners).filter(owner -> !Objects.equals(owner.id(), target.id())).isPresent()) {
            throw new IllegalStateException("이미 다른 상품에 연결된 외부 상품입니다.");
        }
        target.initializeIfNot();
        List<CatalogBinding> added = target.upsertBindings(List.of(new CatalogBinding(null, text)));
        return new CatalogEntryRegisteredEvent(target, added, clock.instant());
    }

    @Override
    public CatalogBinding transferBindings(CatalogEntry source, CatalogEntry target, List<CatalogEntry> owners,
                                           CatalogBindingId bindingId, BindingText text) {
        CatalogEntry owner = CatalogEntry.registrationTarget(owners).orElseThrow(
                () -> new IllegalStateException("등록된 소유 상품이 필요합니다."));
        if (!owner.id().equals(source.id()) || target.binding(text).isPresent()) {
            throw new IllegalStateException("바인딩의 현재 소유 또는 이전 대상이 일치하지 않습니다.");
        }
        CatalogBinding binding = source.binding(text).filter(candidate -> candidate.id().equals(bindingId)).orElseThrow(
                () -> new IllegalStateException("이전할 바인딩이 원본 상품에 없습니다."));
        List<CatalogBinding> moved = List.of(binding);
        source.removeBindings(moved);
        target.addBindings(moved);
        return binding;
    }
}
