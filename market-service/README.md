# 시장

저장한 구매가와 판매가를 비교해 **지금 팔면 남는지**를 판단합니다. 취소 요청이 오면 어느 가격으로 되돌릴지도 정합니다.

## 나온 이유

외부 API의 호출 한도에 막혀 비교까지 멈추는 것이 문제라고 봤습니다. 가격이 다시 바뀌기 전에 수익 기회를 알릴 수 있도록, **한쪽만 바뀌어도 저장한 반대쪽 가격과 바로 비교하게 했습니다.**

## 지금 가격과 기록한 차액을 나눈 이유

가격은 계속 바뀌지만, 회원에게 알린 차액은 그때 어떤 가격으로 계산했는지 설명할 수 있어야 합니다. 그래서 지금 가격은 덮어쓰고, 차액에는 비교한 두 가격과 변경 번호를 남깁니다.

```mermaid
flowchart LR
    U["가격 반영<br/>변경 번호 부여"] --> I["지금 가격<br/>누가 썼는지 함께 저장"]
    I -->|"최신으로 확인되면"| C["비교<br/>최신 수집이고<br/>유효기간이 남은 가격만"]
    C -->|"남으면"| P["차액<br/>두 가격과 변경 번호"]
    X["취소"] -->|"그 반영이 쓴 가격만"| I
```

| 상황 | 결과 |
|---|---|
| 구매가만 있음 | 비교는 끝나고 차액은 없습니다 |
| 유효기간이 끝난 가격 | 저장돼 있어도 비교하지 않습니다 |
| 취소해서 되돌린 지난 가격 | 다음 수집이 반영될 때까지 비교하지 않습니다 |
| 사이즈를 고치다 취소함 | 가격은 지난 것이 아니므로 다시 비교합니다 |

- 비교: [ComparisonDomainServiceImpl](market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare`
- 취소: [UpdateDomainServiceImpl](market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate`
- 테스트: [MarketConfigurationTest](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)의 `reusesTheSameSaleWhenOnlyThePurchasePriceChanges`
- 직접 보기: `java Demo.java`의 1번과 3번
