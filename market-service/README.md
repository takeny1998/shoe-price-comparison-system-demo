# 시장

신발 가격비교 시스템은 푸는 문제에 따라 네 서비스로 나뉩니다. 시장은 **저장한 구매가와 판매가를 비교해, 지금 팔면 남는지 판단합니다.**

`market-service` · [전체 소개](../README.md)

## 나온 이유

[문제를 나눈 과정](../README.md#문제를-나눈-과정)의 첫 단계입니다.

처음에는 외부 API의 호출 한도에 막히면 비교까지 멈췄습니다. 가격이 다시 바뀌기 전에 수익 기회를 알려야 한다고 봤기 때문에, 비교가 외부 응답을 기다리지 않게 하는 것이 먼저였습니다. 그래서 시장은 **가진 가격만으로 비교하게 했습니다.**

대신 가진 가격이 맞는지는 모릅니다. 그 판단은 [수집](../collection-service/README.md)에, 확인이 끝날 때까지 책임지는 일은 [교체](../replacement-service/README.md)에 맡겼습니다.

## 문제별 모델

| 문제 | 푸는 모델 | 지킬 것 |
|---|---|---|
| 취소할 때 먼저 온 새 가격까지 지우지 않으려면? | [저장된 가격](#저장된-가격-item)에 어느 반영이 썼는지 남깁니다 | 취소할 반영이 쓴 가격만 되돌립니다 |
| 무엇으로 되돌리나? | [반영](#반영-update)이 덮어쓰기 전의 가격을 함께 가집니다 | 이미 취소된 가격은 되살리지 않습니다 |
| 오래된 가격으로 비교하지 않으려면? | [비교](#비교-comparison)할 때 유효기간을 다시 봅니다 | 지난 가격은 저장돼 있어도 뺍니다 |
| 가격이 바뀐 뒤에도 그때의 차액을 설명하려면? | [차액](#비교-comparison)에 비교한 두 가격과 변경 번호를 남깁니다 | 기록한 차액은 고치지 않습니다 |

## 요구사항

- 한쪽 가격만 바뀌어도 외부 응답을 기다리지 않고 비교합니다. ([R1](../docs/requirements.md#3-요구사항))
- 유효기간이 지난 가격은 비교하지 않습니다. ([R2](../docs/requirements.md#3-요구사항))
- 틀린 상품에 쓴 가격을 지우고 맞는 상품으로 옮깁니다. ([R3](../docs/requirements.md#3-요구사항))

## 모델

```mermaid
classDiagram
    direction LR
    class Update["반영 Update"] {
        item: 상품, 사이즈, 가격
        status: 완료, 실패, 취소
        confirmedAt: 비교를 시작한 시각
    }
    class ItemHistory["덮어쓰기 전 가격 ItemHistory"] {
        previousUpdateId: 그 가격을 쓴 반영
        price: 가격
    }
    class Item["저장된 가격 Item"] {
        itemId: 상품과 사이즈
        updateId: 이 가격을 쓴 반영
        price: 가격
        active: 비교에 쓰는가
    }
    class Comparison["비교 Comparison"] {
        itemIds: 비교한 상품
    }
    class Profit["차액 Profit"] {
        buyingPrice: 구매가
        sellingPrice: 판매가
        amount: 남는 금액
    }
    Update "1" *-- "*" ItemHistory : 되돌릴 값을 가진다
    Update "1" <-- "*" Item : 누가 썼는지 가리킨다
    Comparison "1" *-- "*" Profit : 남는 것만 기록한다
```

지금 가격은 계속 덮어쓰고, 차액은 그때의 기록으로 남깁니다.

## 반영 `Update`

교체의 요청으로 가격을 한 번 쓴 기록입니다. 같은 시장 상품이 다른 사이즈에 쓴 가격이 있으면 **새 가격을 쓰면서 함께 지웁니다.** 260의 가격을 지우는 일과 265에 쓰는 일이 따로 끝나지 않게 했습니다.

### 취소

```mermaid
flowchart LR
    S((" ")) -->|"취소 요청"| A{"비교를<br/>시작했나?"}
    A -->|"[예]"| N(["거절"])
    A -->|"[아니오]"| B{"지금 가격을<br/>이 반영이 썼나?"}
    B -->|"[아니오]"| K(["그대로 둠"])
    B -->|"[예]"| C{"되돌릴 가격이<br/>남아 있나?"}
    C -->|"[예]"| R(["이전 가격 복원"])
    C -->|"[아니오]"| D(["비교에서 뺌"])
    N & K & R & D --> E(((" ")))
    style S fill:#4b5b73,stroke:#4b5b73
    style E fill:#4b5b73,stroke:#4b5b73
```

### 핵심 불변식

- **늦게 들어온 지난 가격이 더 최근 가격을 밀어내지 않습니다.** 수집 시각이 같으면 식별 차수를 봅니다. (INV-6)
- **비교를 시작한 반영은 되돌리지 않고, 취소된 가격은 되살리지 않습니다.** (INV-7)

## 저장된 가격 `Item`

상품과 사이즈마다 하나씩 있는 지금 가격입니다. 가격과 함께 **누가 썼는지**를 저장해, 취소할 때 남의 가격을 건드리지 않습니다.

## 비교 `Comparison`

확인이 끝나면 시장이 지금 가진 가격끼리 비교합니다.

| 상황 | 결과 |
|---|---|
| 구매가만 있음 | 비교는 끝나고 차액은 없습니다 |
| 유효기간이 끝난 가격 | 저장돼 있어도 비교하지 않습니다 |
| 취소해서 되돌린 지난 가격 | 다음 수집이 반영될 때까지 비교하지 않습니다 |
| 사이즈를 고치다 취소함 | 가격은 지난 것이 아니므로 다시 비교합니다 |

### 핵심 불변식

- **차액은 같은 상품의 두 가격과 각 변경 번호를 함께 남깁니다.** 판매가가 더 높을 때만 기록합니다. (INV-8)
- **되돌린 가격은 가장 최근 수집의 것일 때만 다시 비교합니다.** (INV-14)

## 코드와 테스트

| 판단 | 코드 | 테스트 |
|---|---|---|
| 반영과 취소 | [UpdateDomainServiceImpl](market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `createUpdate`, `cancelUpdate` | [UpdateDomainServiceImplTest](market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)의 `INV_7_늦은_보상은_새_가격을_덮거나_취소된_가격을_살리지_않는다` |
| 비교 | [ComparisonDomainServiceImpl](market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare` | [MarketConfigurationTest](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)의 `reusesTheSameSaleWhenOnlyThePurchasePriceChanges` |
| 남는 상품 알리기 | [ComparisonMessageListenerImpl](market-domain/market-application-service/src/main/java/demo/market/application/ComparisonMessageListenerImpl.java)의 `compare`가 차액과 보낼 메시지를 함께 저장 | [MarketConfigurationTest](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)의 `storesProfitsOnlyWithTheirMessagesAndPublishesEachOnce` |

[시연 노트북](../demo.ipynb)의 1번에서 비교를, 2번에서 취소를 볼 수 있습니다.
