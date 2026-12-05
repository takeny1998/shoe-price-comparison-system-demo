package demo.catalog.application.service;

import demo.catalog.application.mapper.CatalogApplicationMapper;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.input.CatalogQueryInputPort;
import demo.catalog.application.ports.output.message.CatalogOutbox;
import demo.catalog.application.ports.output.repository.CatalogCommitPort;
import demo.catalog.application.ports.output.repository.CatalogRepository;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.service.CatalogDomainService;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CatalogApplicationServiceImpl implements CatalogApplicationService, CatalogQueryInputPort {
    private final CatalogRepository repository;
    private final CatalogCommitPort commits;
    private final CatalogOutbox outbox;
    private final CatalogDomainService domain;
    private final CatalogApplicationMapper mapper;

    public CatalogApplicationServiceImpl(CatalogRepository repository, CatalogCommitPort commits, CatalogOutbox outbox,
                                     CatalogDomainService domain, CatalogApplicationMapper mapper) {
        this.repository = repository;
        this.commits = commits;
        this.outbox = outbox;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public BindingView register(RegisterBinding command) {
        var previous = repository.result(command.eventId());
        if (previous.isPresent()) {
            return previous.get();
        }
        var text = new BindingText(command.bindingText());
        var target = command.targetId() == null ? new CatalogEntry(null, List.of()) : requireEntry(command.targetId());
        var event = domain.registerEntry(target, repository.findOwners(text), text);
        var result = mapper.toView(event.catalogEntry(), target.binding(text).orElseThrow());
        var obligation = event.addedBindings().stream().findFirst()
                .map(binding -> mapper.toBindingChanged(command.eventId(), null, result));
        commits.commit(obligation.isPresent() ? List.of(target) : List.of(), obligation, command.eventId(), result);
        return result;
    }

    @Override
    public BindingView transfer(TransferBinding command) {
        var previous = repository.result(command.eventId());
        if (previous.isPresent()) {
            return previous.get();
        }
        var text = new BindingText(command.bindingText());
        var source = requireEntry(command.sourceId());
        var target = requireEntry(command.targetId());
        var binding = domain.transferBindings(source, target, repository.findOwners(text),
                new CatalogBindingId(command.bindingId()), text);
        var result = mapper.toView(target, binding);
        var obligation = mapper.toBindingChanged(command.eventId(), command.sourceId(), result);
        commits.commit(List.of(source, target), Optional.of(obligation), command.eventId(), result);
        return result;
    }

    @Override
    public Optional<BindingView> resolve(String bindingText) {
        var text = new BindingText(bindingText);
        return CatalogEntry.registrationTarget(repository.findOwners(text))
                .flatMap(entry -> entry.binding(text).map(binding -> mapper.toView(entry, binding)));
    }

    @Override
    public boolean hasPendingTransfer(String bindingText) {
        return outbox.hasPendingTransfer(new BindingText(bindingText).value());
    }

    private CatalogEntry requireEntry(UUID id) {
        return repository.findById(new CatalogEntryId(id)).orElseThrow(
                () -> new IllegalArgumentException("지정한 상품이 없습니다."));
    }
}
