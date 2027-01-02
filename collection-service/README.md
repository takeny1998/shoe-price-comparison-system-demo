# 수집과 품목 식별

[전체 흐름](../README.md) · [판단 코드와 시험](../docs/domain/collection.md)

구매 시장의 260과 판매 시장의 260이 같은 신발인지 확인해야 저장한 가격을 다시 쓸 수 있다. 원본 상품과 최신 수집 번호를 가진 **수집**이 공통 품목을 지정한다.

같은 10만 원도 다시 수집하면 새 관측이다. 반대로 260을 265로 정정한 경우에는 수집 번호를 유지하고 식별 차수만 올린다. [교체](../replacement-service/README.md)가 승인을 요청하면 두 값을 대조한다. 어떤 가격을 되돌릴지는 [시장](../market-service/README.md)이 정한다.

## 수집 번호와 식별 차수는 왜 따로 필요한가

```mermaid
classDiagram
    class Product {
        ProductMarketId marketId
        TradeType tradeType
        CollectionId collectionId
    }
    class Collection {
        Money price
        PriceValidityPeriod period
        ItemId itemId
        long revision
        updateItem()
    }
    class ReplacementApproval {
        ReplacementId replacementId
        long revision
        ReplacementApprovalStatus status
    }
    Product "1" --> "0..*" Collection : 수집 이력
    Collection "1" --> "0..*" ReplacementApproval : 요청별 승인 근거
```

- **상품**은 시장·상품 코드와 거래 방향별로 최신 수집을 가리킨다. 수집 시각이 같거나 이전이면 포인터를 바꾸지 않는다.
- **수집**은 관측한 금액과 유효기간을 보존한다. 미식별은 0차, 처음 260을 연결하면 1차, 다시 260이면 그대로, 265로 고치면 2차다.
- **승인**은 특정 교체 요청의 근거를 남긴다. 최신 수집이라도 1차 요청이 늦게 도착하면 2차 식별을 승인한 셈으로 처리할 수 없다.

`java Demo.java 4`에서 사이즈를 정정한 뒤 [승인 조건](collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L69)과 [두 조건의 개별 실패](collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java#L113)를 대조한다.

[메서드별 판단과 시험](../docs/domain/collection.md) · [업무 규칙](../docs/requirements.md) · [실행 방법](../docs/price-comparison.md)
