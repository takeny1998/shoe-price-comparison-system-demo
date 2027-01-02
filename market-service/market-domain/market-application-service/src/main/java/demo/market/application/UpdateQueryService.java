package demo.market.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.UpdateStatus;
import demo.market.application.ports.input.handler.query.UpdateQueryHandler;
import demo.market.application.ports.output.repository.UpdateRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class UpdateQueryService implements UpdateQueryHandler {
    private final UpdateRepository updates;

    @Override
    @Transactional(readOnly = true)
    public Optional<UpdateStatus> findStatus(final ReplacementId id) {
        return updates.findStatusByReplacementId(id);
    }
}
