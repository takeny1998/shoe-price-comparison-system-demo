# 가격 반영과 취소

새 가격을 비교에 쓰려면 **가격을 반영하는 일**과 **그 가격이 아직 최신인지 확인하는 일**이 모두 끝나야 합니다. 이 문서는 둘 사이에 새 가격이 도착했을 때 무엇을 취소하고 무엇을 남기는지, 왜 그렇게 정했는지 설명합니다.

## 문제

회원이 알림을 믿고 신발을 살 것이라고 생각했습니다. 보낸 알림은 취소할 수 없기 때문에 **틀린 수익을 알리지 않는 것을 중요하게 봤습니다.** 특히 10시 가격을 반영하는 사이 10시 1분 가격이 도착하거나, 260으로 본 신발이 265로 밝혀지면 지난 가격으로 알리게 될 것이라고 예상했습니다.

최신 가격이 무엇인지는 수집이 알고, 비교에 쓰는 가격은 시장이 가지고 있습니다. 둘은 DB가 달라 한 트랜잭션으로 묶을 수 없습니다.

## 결정

교체가 두 곳에 차례로 요청하고, 거절되면 앞의 일을 취소하게 했습니다(Saga). 비교를 시작하는 순간을 **더는 되돌리지 않는 지점(보상할 수 없는 지점)**으로 정하고, 그 앞에서만 취소하게 했습니다.

```mermaid
sequenceDiagram
    participant C as 수집
    participant R as 교체
    participant M as 시장

    C->>R: 새 가격
    R->>M: ① 가격 반영 요청
    M-->>R: 반영함
    R->>C: ② 아직 최신인지 확인 요청
    alt 아직 최신
        C-->>R: 승인
        R->>M: ③ 비교 시작 요청
        Note over M: 더는 취소하지 않음
    else 그사이 새 가격이 도착
        C-->>R: 거절
        R->>M: ③ 취소 요청
        M-->>R: 취소함
    end
```

단계마다 바뀐 상태와 다음에 보낼 요청을 한 트랜잭션에 저장합니다. 상태만 바뀌고 요청이 사라지거나, 저장되지 않은 일의 요청이 나가지 않습니다.

### 왜 반영한 뒤에 확인하는가

반영하기 전에만 확인하면, 확인하고 반영하는 사이에 도착한 가격을 놓칩니다. 그래서 반영한 뒤, 비교하기 전에 확인합니다. 가격이 그대로여도 상품이나 사이즈를 다시 식별했으면 지난 결과로 보고 거절합니다.

### 왜 이전 가격으로 무조건 되돌리지 않는가

취소 요청이 도착하기 전에 새 가격이 먼저 반영됐을 수 있습니다. 무조건 되돌리면 그 새 가격까지 지워집니다. 그래서 시장은 가격마다 **어느 반영이 쓴 값인지**를 남기고, 취소할 반영이 쓴 가격만 되돌립니다.

| 취소할 때의 가격 | 결과 |
|---|---|
| 다른 반영이 이미 새 가격을 씀 | 새 가격을 그대로 둡니다 |
| 취소할 반영이 쓴 가격 | 이전 가격으로 되돌립니다 |
| 되돌릴 이전 가격이 없거나, 그 가격도 취소됨 | 비교에서 뺍니다 |

되돌린 가격은 더 새로운 수집이 취소된 뒤에 남은 값이라 최신이라고 볼 수 없습니다. 그래서 다음 수집이 반영될 때까지 비교에 쓰지 않습니다. 같은 수집의 식별만 고치다 취소했을 때는 가격이 지난 것이 아니므로 다시 비교합니다.

### 비교한 뒤에 새 가격이 오면

최신인지 확인한 직후에도 가격은 바뀔 수 있습니다. 확인을 한 번 더 해도 그 뒤에 같은 빈틈이 남고, 양쪽 가격이 모두 멈추기를 기다리면 비교를 할 수 없습니다. 그래서 빈틈을 없애려 하지 않고, **비교를 시작하는 때를 기준으로 앞과 뒤를 다르게 처리합니다.**

| 때 | 새 가격이 오면 |
|---|---|
| 비교를 시작하기 전 | 지난 반영을 취소합니다 |
| 비교를 시작한 뒤 | 되돌리지 않습니다. 새 가격을 반영해 다시 비교하고, 앞의 차액은 그때의 기록으로 남깁니다 |
| 회원별로 계산할 때 | 그때의 최신 구매가로 다시 계산합니다. 판매가는 비교할 때의 값을 씁니다 |

새 가격이 오지 않은 채 오래된 가격은 유효기간으로 걸러 냅니다. 비교할 때는 시장에 지금 저장된 가격을 읽습니다. 반대쪽 가격이 확인을 기다리는 중이어도 그대로 씁니다. 이것까지 막으려면 자기 확인뿐 아니라 반대쪽의 확인도 따로 기다려야 해서, 나중에 취소될 수 있다는 것을 감수했습니다.

코드에서는 비교를 시작하고 더는 취소하지 않는 이 단계를 `confirm`이라고 부릅니다.

## 코드

| 하는 일 | 코드 |
|---|---|
| 시장의 답을 받아 다음 단계를 정함 | [ReplacementUpdateSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementUpdateSaga.java) |
| 수집의 답을 받아 비교 시작이나 취소를 요청함 | [ReplacementApprovalSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java) |
| 아직 최신인지 판단함 | [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement` |
| 가격을 취소하고 되돌림 | [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate` |

## 테스트

| 확인하는 것 | 테스트 |
|---|---|
| 늦은 취소가 새 가격을 덮거나 취소된 가격을 되살리지 않는가 | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)의 `INV_7_늦은_보상은_새_가격을_덮거나_취소된_가격을_살리지_않는다` |
| 취소가 어떤 순서로 몇 번 와도 결과가 같은가 | 같은 파일의 `INV_7_취소_순서와_재수신에_관계없이_마지막_미취소_가격만_남는다` |
| 되돌린 가격이 다음 수집 전까지 비교에서 빠지는가 | [MarketConfigurationTest](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)의 `INV_14_되돌린_가격은_다음_수집_전까지_비교에서_빠진다` |
| 거절하는 답이 두 번 와도 취소를 한 번만 요청하는가 | [ReplacementUpdateSagaTest](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java)의 `refusedApprovalRequestsOneCancellationForTheOriginalReplacementEvenOnReplay` |
| 비교 시작이나 취소 요청을 저장하지 못하면 진행 상태도 함께 롤백되는가 | [ReplacementConfigurationTest](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java)의 `rollsBackBothSagasWhenConfirmationOrCancellationCannotBeStored` |
| 수집부터 회원별 계산까지 이어서 실행해도 새 가격만 쓰는가 | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)의 `INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다` |

이 저장소는 메모리 메시지와 H2로 한 프로세스에서 실행합니다. 여러 서버가 동시에 처리하는 상황과 재시작 후 복구는 확인하지 않습니다. 나머지 한계는 [구조와 한계](architecture.md#보장하지-않는-것)에 있습니다.
