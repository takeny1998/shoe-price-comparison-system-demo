package demo;

import demo.market.application.ports.input.ProfitPublication;
import demo.market.application.ports.input.ProfitPublication.Candidate;
import demo.notification.application.ports.input.service.QuoteRequestHandler;
import demo.notification.application.ports.input.service.QuoteRequestHandler.MarketPrices;
import demo.notification.application.ports.input.service.QuoteRequestHandler.Submission;

import java.util.ArrayList;
import java.util.List;

final class ProfitRelay {
    private final ProfitPublication market;
    private final QuoteRequestHandler members;

    ProfitRelay(ProfitPublication market, QuoteRequestHandler members) {
        this.market = market;
        this.members = members;
    }

    List<Submission> publishPending() {
        List<Submission> submitted = new ArrayList<>();
        for (Candidate candidate : market.pending()) {
            MarketPrices prices =
                    MarketPrices.builder()
                            .opportunityId(candidate.id().value().toString())
                            .buyingWon(candidate.buyingPrice().longValueExact())
                            .sellingWon(candidate.sellingPrice().longValueExact())
                            .build();
            Submission result =
                    members.request(prices)
                            .orElseThrow(
                                    () -> new IllegalStateException("저장한 차액을 회원별 계산에 접수하지 못했습니다."));
            market.acknowledge(candidate.id());
            submitted.add(result);
        }
        return List.copyOf(submitted);
    }
}
