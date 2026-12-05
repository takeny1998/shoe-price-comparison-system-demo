package demo.catalog.application;

import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.output.CatalogEntryRepository;
import demo.catalog.domain.CatalogDomainService;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.common.domain.BindingText;
import demo.common.domain.CatalogEntryId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

public final class CatalogApplicationServiceImpl implements CatalogApplicationService {
    private final CatalogEntryRepository repository;
    private final CatalogDomainService domain;
    private final CatalogEntryDataMapper mapper;

    public CatalogApplicationServiceImpl(
            final CatalogEntryRepository repository, final CatalogDomainService domain,
            final CatalogEntryDataMapper mapper) {
        this.repository = repository;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public RegisterResult registerEntry(final RegisterCommand command) {
        final List<CatalogBinding> candidates = mapper.toCatalogBindings(command);
        final CatalogEntry target = CatalogEntry.registrationTarget(repository.findByBindings(candidates))
                .orElseGet(mapper::toCatalogEntry);
        final CatalogEntryRegisteredEvent event = domain.registerEntry(target, candidates);
        repository.save(event.entry());
        return mapper.toRegisterResult(event);
    }

    @Override
    public TransferResult transferBindings(final TransferCommand command) {
        final CatalogEntry source = repository.findById(command.sourceId()).orElseThrow(
                () -> new NoSuchElementException("이전 출발지 정규 상품이 없습니다."));
        final CatalogEntry target = repository.findById(command.targetId()).orElseThrow(
                () -> new NoSuchElementException("이전 대상 정규 상품이 없습니다."));
        final CatalogBindingsTransferredEvent event = domain.transferBindings(source, target);
        repository.saveAll(List.of(source, target));
        return mapper.toTransferResult(event);
    }

    @Override
    public Optional<CatalogEntryResult> findEntry(final CatalogEntryId id) {
        return repository.findById(id).map(mapper::toEntryResult);
    }

    @Override
    public Optional<CatalogEntryResult> findBindingOwner(final BindingText text) {
        return repository.findByBindings(List.of(new CatalogBinding(null, text))).stream()
                .findFirst()
                .map(mapper::toEntryResult);
    }
}
