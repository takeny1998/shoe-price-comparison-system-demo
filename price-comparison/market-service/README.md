# 저장한 가격의 비교와 차액 이력

[전체 흐름](../../README.md) · [판단 코드와 시험](../../docs/domain/market.md)

구매가가 두 번 바뀌어도 매번 판매 시장의 응답을 기다릴 필요는 없다. **시장**이 같은 품목의 유효한 판매가를 보관하고, 구매가가 확정될 때마다 새 차액을 계산한다.

보관 중인 가격과 과거 차액은 쓰임이 다르다. [교체](../replacement-service/README.md)가 취소를 요청하면 현재 가격의 변경 번호로 대상을 가린다. [회원별 견적](../../personalized-profit/notification-service/README.md)에 넘기는 차액에는 비교 당시의 두 가격과 변경 번호가 남는다.

## 현재 가격과 비교 이력을 구분하는 이유

```mermaid
sequenceDiagram
    participant R as 교체
    participant U as 시장 변경
    participant I as 현재 가격
    participant C as 차액 비교
    R->>U: 가격 변경 요청
    U->>I: 이전 상태 보관 후 반영
    U-->>R: 변경 번호
    alt 수집 승인
        R->>U: 확정
        U-->>C: 비교 요청
        C->>I: 대상 품목의 상품별 최신 수집 가격 조회
        C->>C: 유효한 매입·판매 쌍의 양수 차액 기록
    else 수집 거절
        R->>U: 취소
        U->>I: 변경 번호가 일치하는 항목만 보상
        U-->>R: 취소 결과
    end
```

- `Update`는 변경 한 건과 변경 전 이력(`ItemHistory`)을 묶는다. 사이즈 정정 한 번이 두 품목의 상태를 바꿀 수 있다.
- `Item`은 시장 상품과 품목별 현재 가격이다. 보상 시 더 최신 변경이 쓴 값은 그대로 둔다. 복원해도 만료 시각은 연장하지 않는다.
- `Comparison`은 한 번의 비교다. 성공해도 차액이 0건일 수 있다. `Profit`은 그때 양쪽 가격과 변경 번호를 보존한다. 이후 가격이 바뀌어도 과거 결과가 남는 이유다.

확정은 비교를 시작하는 조건이다. 상대편은 시장에 반영된 최신 수집에 속하고 활성·미만료라면 확정 전에도 포함된다. [확정 전 구매가 시험](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L532)

### 복원 가격의 비교 자격

[후보 조회](market-data-access/src/main/java/demo/market/dataaccess/repository/ItemJpaRepository.java#L22)는 상품별로 완료·취소된 변경 중 가장 늦은 수집 시각을 찾는다. 현재 가격을 쓴 변경이 완료 상태이고 그 수집 시각에 속하면 비교 대상으로 넘긴다. 실패한 변경은 기준을 갱신하지 않는다.

|취소한 변경|복원된 구매가|판매가 15만 원 도착 시|
|---|---:|---|
|[새 수집](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L789)|10만 원|더 늦은 수집이 있어 제외|
|[같은 수집의 식별 정정](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L812)|10만 원|수집 시각이 같아 차액 5만 원|

같은 상품의 새 수집은 이전 수집보다 시각이 늦어야 한다. 식별 정정은 시각을 유지하고 차수만 올린다. 차수는 변경 순서를 정할 때 사용한다.

## 개인화와의 경계

`Profit` 한 건의 식별자가 회원 측 기회 번호가 된다. 미발행 조회는 가격 쌍과 식별자만 반환하고, 차액 이력 조회에는 두 변경 번호까지 포함한다. 회원별 접수 뒤 발행 완료를 표시해도 이력은 유지된다. [발행과 재시도](../../docs/architecture.md)

`java Demo.java 11`로 같은 가격을 재수집한다. [새 수집과 중복 확정의 차이](market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L508)

[메서드별 판단과 시험](../../docs/domain/market.md) · [업무 규칙](../../docs/requirements.md) · [실행 방법](../README.md)
