package demo.market.application.ports.input.service;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;

import lombok.Builder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public interface ProfitApplicationService {
    List<ProfitFindResult> find(@NotNull @Valid ProfitQuery query);

    record ProfitQuery(@RequiredId ItemId itemId) {}

    @Builder
    record ProfitFindResult(
            ProfitId id,

            ItemId itemId,

            UpdateId buyingUpdateId,

            UpdateId sellingUpdateId,

            String buyingMarketCode,

            String sellingMarketCode,

            Money buyingPrice,

            Money sellingPrice,

            Money amount,

            Instant createdAt) {}
}
