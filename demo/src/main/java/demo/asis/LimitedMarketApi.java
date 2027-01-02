package demo.asis;

import lombok.RequiredArgsConstructor;

/** 호출 한도가 있는 구매시장 API를 흉내 낸다. 검색과 상세 조회가 한도를 함께 쓴다. 시각은 시작한 뒤 지난 초다. */
@RequiredArgsConstructor
final class LimitedMarketApi {
    private final double secondsPerCall;

    private double availableAt;

    /** 요청한 순서대로 처리하고, 응답한 시각을 돌려준다. */
    double call(final double requestedAt) {
        availableAt = Math.max(availableAt, requestedAt) + secondsPerCall;
        return availableAt;
    }
}
