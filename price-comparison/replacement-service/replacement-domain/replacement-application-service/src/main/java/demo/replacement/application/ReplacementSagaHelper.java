package demo.replacement.application;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementSagaHelper {
    private final ReplacementRepository repository;

    @Transactional(readOnly = true)
    public Replacement findReplacement(final ReplacementId replacementId) {
        return repository.findById(replacementId).orElseThrow(
                () -> new ReplacementNotFoundException("교체 회차를 찾을 수 없습니다. ID=" + replacementId));
    }
}
