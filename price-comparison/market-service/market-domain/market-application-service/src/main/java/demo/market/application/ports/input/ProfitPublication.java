package demo.market.application.ports.input;

import demo.common.application.validation.RequiredId;
import demo.market.domain.valueobject.ProfitId;

import java.math.BigDecimal;
import java.util.List;

@org.jspecify.annotations.NullMarked
public interface ProfitPublication {
    record Candidate(ProfitId id, BigDecimal buyingPrice, BigDecimal sellingPrice) {}

    List<Candidate> pending();

    void acknowledge(@RequiredId ProfitId id);
}
