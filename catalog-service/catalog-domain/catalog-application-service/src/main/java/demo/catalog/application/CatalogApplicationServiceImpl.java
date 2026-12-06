package demo.catalog.application;

import demo.catalog.domain.exception.CatalogNotFoundException;
import lombok.RequiredArgsConstructor;

import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.application.ports.output.repository.CatalogEntryRepository;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.transaction.CatalogTransaction;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository.BindingReference;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.catalog.domain.CatalogDomainService;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
public final class CatalogApplicationServiceImpl implements CatalogApplicationService {
    private final CatalogEntryRepository repository;
    private final CatalogBindingReferenceRepository references;
    private final ProductOutboxRepository interpretations;
    private final CatalogTransaction transaction;
    private final CatalogDomainService domain;
    private final CatalogEntryDataMapper mapper;
    private final Validator validator;

    @Override
    public RegisterResult registerEntry(final RegisterCommand command) {
        final Set<ConstraintViolation<RegisterCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return transaction.execute(() -> {
            final Optional<CatalogEntry> target = CatalogEntry.registrationTarget(repository.findByBindings(command.bindings()));
            final CatalogEntryRegisteredEvent event = domain.registerEntry(target, mapper.toCatalogEntry(command));
            repository.save(event.entry());
            return mapper.toRegisterResult(event);
        });
    }

    @Override
    public CatalogBindingTransferResult transferBindings(final TransferBindingsCommand command) {
        final Set<ConstraintViolation<TransferBindingsCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return transaction.execute(() -> {
            final CatalogEntry source = repository.findById(command.sourceId()).orElseThrow(
                    () -> new CatalogNotFoundException("이전 출발지 정규 상품이 없습니다. ID=" + command.sourceId()));
            final CatalogEntry target = repository.findById(command.targetId()).orElseThrow(
                    () -> new CatalogNotFoundException("이전 대상 정규 상품이 없습니다. ID=" + command.targetId()));
            final CatalogBindingsTransferredEvent event = domain.transferBindings(source, target);
            final List<InterpretationRequest> reinterpretations = references.findByBindingIds(event.moved()).stream()
                    .map(reference -> new InterpretationRequest(UUID.randomUUID(), UUID.randomUUID(), reference.productId(),
                            reference.observationId(), event.targetId(), event.createdAt()))
                    .toList();
            repository.saveAll(List.of(source, target));
            reinterpretations.forEach(interpretations::saveInterpretation);
            return mapper.toTransferResult(event);
        });
    }

    @Override
    public void interpretObservation(final InterpretationCommand command) {
        transaction.execute(() -> {
            final CatalogEntry owner = CatalogEntry.registrationTarget(repository.findByBindings(List.of(command.binding())))
                    .orElseThrow(() -> new CatalogNotFoundException("바인딩의 정규 상품을 찾을 수 없습니다. 바인딩=" + command.binding()));
            final CatalogBinding binding = owner.bindings().stream()
                    .filter(candidate -> candidate.text().equals(command.binding()))
                    .findFirst().orElseThrow(() -> new CatalogNotFoundException("조회한 상품에 해석할 바인딩이 없습니다. ID=" + owner.id()));
            final BindingReference reference = new BindingReference(binding.id(), command.productId(), command.observationId());
            references.saveReference(reference);
            interpretations.saveInterpretation(new InterpretationRequest(UUID.randomUUID(), command.flowId(),
                    command.productId(), command.observationId(), owner.id(), command.changedAt()));
        });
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
