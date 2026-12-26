package demo.collection.application.ports.input.message.listener;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;
import java.util.UUID;
import lombok.Builder;

public interface CollectionMessageListener {
    void approveReplacement(ApprovalRequest request);

    void cancelReplacement(ApprovalRequest request);

    @Builder
    record ApprovalRequest(UUID flowId, UUID sagaId, ReplacementId replacementId,
                           CollectionId collectionId, long revision) {}
}
