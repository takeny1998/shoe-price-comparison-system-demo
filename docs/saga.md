# 가격 반영과 취소

가격은 어떤 상품과 사이즈인지 식별한 결과에 따라 저장합니다. 식별한 결과는 나중에 바뀔 수 있습니다. 이 문서는 잘못 저장한 가격을 어떻게 지우고 되돌리는지, 왜 덮어쓰기만으로는 안 되는지 설명합니다.

## 문제

260으로 본 신발이 265였다고 밝혀졌다고 해 보겠습니다.

| | 260 | 265 |
|---|---|---|
| 처음 반영 | 10만 원 (틀림) | 없음 |
| 265에 새로 쓰기만 하면 | **10만 원이 그대로 남음** | 10만 원 |
| 반영을 옮기면 | 지움 | 10만 원 |

다음 가격은 265에 쓰이므로, 260에 남은 가격은 새 가격이 와도 덮이지 않습니다. 그대로 두면 살 수 없는 사이즈로 수익을 계산해 알립니다.

반대로 맞게 본 260이 265로 잘못 바뀌었으면, 265의 가격을 지우고 260을 살려야 합니다. 어느 쪽이든 **한 번의 반영이 두 사이즈를 함께 바꾸므로, 취소할 때도 함께 되돌려야 합니다.**

무엇으로 식별했는지는 수집이 알고, 비교에 쓰는 가격은 시장이 가지고 있습니다. 둘은 DB가 달라 한 트랜잭션으로 묶을 수 없습니다.

## 결정

교체가 두 곳에 차례로 요청하고, 거절되면 앞의 일을 취소하게 합니다(Saga).

```mermaid
sequenceDiagram
    participant C as 수집
    participant R as 교체
    participant M as 시장

    C->>R: 새 가격이나 다시 식별한 결과
    R->>M: ① 반영 요청
    M-->>R: 반영함
    R->>C: ② 아직 최신인지 확인 요청
    alt 아직 최신
        C-->>R: 승인
        R->>M: ③ 비교 시작 요청
        Note over M: 더는 취소하지 않음
    else 그사이 새로 수집하거나 다시 식별함
        C-->>R: 거절
        R->>M: ③ 취소 요청
        M-->>R: 취소함
    end
```

단계마다 바뀐 상태와 다음에 보낼 요청을 한 트랜잭션에 저장합니다. 상태만 바뀌고 요청이 사라지거나, 저장되지 않은 일의 요청이 나가지 않습니다.

### 왜 반영한 뒤에 확인하는가

반영하기 전에만 확인하면, 확인하고 반영하는 사이에 바뀐 것을 놓칩니다. 그래서 반영한 뒤, 비교하기 전에 확인합니다. 가격이 그대로여도 사이즈를 다시 식별했으면 지난 결과로 보고 거절합니다.

### 이미 새 가격이 있으면

취소 요청이 도착하기 전에 새 가격이 먼저 반영됐을 수 있습니다. 무조건 되돌리면 그 새 가격까지 지워집니다. 그래서 시장은 가격마다 **어느 반영이 쓴 값인지**를 남기고, 취소할 반영이 쓴 가격만 되돌립니다.

| 취소할 때의 가격 | 결과 |
|---|---|
| 다른 반영이 이미 새 가격을 씀 | 새 가격을 그대로 둡니다 |
| 취소할 반영이 쓴 가격 | 그 반영이 바꾼 사이즈를 모두 이전 상태로 되돌립니다 |
| 되돌릴 이전 가격이 없거나, 그 가격도 취소됨 | 비교에서 뺍니다 |

되돌린 가격을 다시 비교에 쓰는지는 무엇을 취소했는지에 따라 다릅니다. 식별만 바꾼 것을 취소했으면 가격은 그대로이므로 다시 비교합니다. 새로 수집한 가격을 취소했으면 남은 값은 지난 가격이므로, 다음 수집이 반영될 때까지 비교에서 뺍니다.

### 비교한 뒤에 새 가격이 오면

최신인지 확인한 직후에도 가격은 바뀔 수 있습니다. 확인을 한 번 더 해도 그 뒤에 같은 빈틈이 남고, 양쪽 가격이 모두 멈추기를 기다리면 비교를 할 수 없습니다. 그래서 빈틈을 없애려 하지 않고, **비교를 시작하는 때를 기준으로 앞과 뒤를 다르게 처리합니다.**

| 때 | 새 가격이 오면 |
|---|---|
| 비교를 시작하기 전 | 지난 반영을 취소합니다 |
| 비교를 시작한 뒤 | 되돌리지 않습니다. 새 가격을 반영해 다시 비교하고, 앞의 차액은 그때의 기록으로 남깁니다 |
| 회원별로 계산할 때 | 그때의 최신 구매가로 다시 계산합니다. 판매가는 비교할 때의 값을 씁니다 |

새 가격이 오지 않은 채 오래된 가격은 유효기간으로 걸러 냅니다. 비교할 때는 시장에 지금 저장된 가격을 읽습니다. 반대쪽 가격이 확인을 기다리는 중이어도, 그때 시장이 아는 가장 새로운 가격이기 때문입니다.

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
| 되돌린 가격이 다음 수집 전까지 비교에서 빠지는가 | [MarketConfigurationTest](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)의 `cancelledNewCollectionRestoresPriceButOnlyANewerCollectionCanCompare` |
| 잘못 바뀐 사이즈를 취소하면 두 사이즈가 모두 되돌아가는가 | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)의 `INV_7_원래_품목으로_돌아간_정정을_취소하면_양쪽을_복구한다` |
| 거절하는 답이 두 번 와도 취소를 한 번만 요청하는가 | [ReplacementUpdateSagaTest](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java)의 `refusedApprovalRequestsOneCancellationForTheOriginalReplacementEvenOnReplay` |
| 비교 시작이나 취소 요청을 저장하지 못하면 진행 상태도 함께 롤백되는가 | [ReplacementConfigurationTest](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java)의 `rollsBackBothSagasWhenConfirmationOrCancellationCannotBeStored` |
| 수집부터 회원별 계산까지 이어서 실행해도 새 가격만 쓰는가 | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)의 `INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다` |

이 저장소는 메모리 메시지와 H2로 한 프로세스에서 실행합니다. 여러 서버가 동시에 처리하는 상황과 재시작 후 복구는 확인하지 않습니다. 나머지 한계는 [구조와 한계](architecture.md#보장하지-않는-것)에 있습니다.
