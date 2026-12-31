package demo.collection.application.ports.input.message.listener;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Builder;

import java.util.UUID;

public interface CollectionMessageListener {
    void approveReplacement(@NotNull @Valid ApprovalRequest request);

    void cancelReplacement(@NotNull @Valid ApprovalRequest request);

    @Builder
    record ApprovalRequest(
            @NotNull UUID flowId,

            @NotNull UUID sagaId,

            @RequiredId ReplacementId replacementId,

            @RequiredId CollectionId collectionId,

            @Positive long revision) {}
}
