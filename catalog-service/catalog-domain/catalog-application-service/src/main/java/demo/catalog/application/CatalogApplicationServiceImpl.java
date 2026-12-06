package demo.catalog.application;

import demo.catalog.domain.exception.CatalogNotFoundException;
import lombok.RequiredArgsConstructor;

import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.output.CatalogEntryRepository;
import demo.catalog.domain.CatalogDomainService;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.common.domain.BindingText;
import demo.common.domain.CatalogEntryId;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.Optional;

@RequiredArgsConstructor
public final class CatalogApplicationServiceImpl implements CatalogApplicationService {
    private final CatalogEntryRepository repository;
    private final CatalogDomainService domain;
    private final CatalogEntryDataMapper mapper;
    private final Validator validator;

    @Override
    public RegisterResult registerEntry(final RegisterCommand command) {
        final Set<ConstraintViolation<RegisterCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final Optional<CatalogEntry> target = CatalogEntry.registrationTarget(repository.findByBindings(command.bindings()));
        final CatalogEntryRegisteredEvent event = domain.registerEntry(target, mapper.toCatalogEntry(command));
        repository.save(event.entry());
        return mapper.toRegisterResult(event);
    }

    @Override
    public TransferResult transferBindings(final TransferCommand command) {
        final Set<ConstraintViolation<TransferCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final CatalogEntry source = repository.findById(command.sourceId()).orElseThrow(
                () -> new CatalogNotFoundException("이전 출발지 정규 상품이 없습니다. ID=" + command.sourceId()));
        final CatalogEntry target = repository.findById(command.targetId()).orElseThrow(
                () -> new CatalogNotFoundException("이전 대상 정규 상품이 없습니다. ID=" + command.targetId()));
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
        return repository.findByBindings(List.of(text)).stream()
                .findFirst()
                .map(mapper::toEntryResult);
    }
}
