# 교체

신발 가격비교 시스템은 푸는 문제에 따라 네 서비스로 나뉩니다. 교체는 **들어온 가격 한 건을 시작부터 끝까지 책임지고, 비교할지 되돌릴지 정합니다.**

`replacement-service` · [전체 소개](../README.md)

## 나온 이유

[문제를 나눈 과정](../README.md#문제를-나눈-과정)의 첫 단계입니다.

가격을 들어오는 대로 받으니, 앞의 가격을 처리하는 사이 더 새로운 가격이 왔습니다. 회원이 알림을 믿고 신발을 살 것이라고 생각했고, 보낸 알림은 취소할 수 없기 때문에 **틀린 수익을 알리지 않는 것을 중요하게 봤습니다.**

- [시장](../market-service/README.md)은 가격을 반영할 수 있지만, 그 가격이 아직 맞는지 모릅니다.
- [수집](../collection-service/README.md)은 아직 맞는지 알지만, 시장이 무엇을 반영했는지 모릅니다.

시장에 맡기면 시장이 식별까지 알아야 하고, 수집에 맡기면 수집이 비교까지 알아야 합니다. 그래서 두 곳에 차례로 묻고 결과를 모으는 **조율자**를 따로 뒀습니다. 맞는 가격인지, 남는지는 직접 판단하지 않습니다.

## 문제별 모델

| 문제 | 푸는 모델 | 지킬 것 |
|---|---|---|
| 답이 따로 오는데 지금 어디까지 했나? | [교체](#교체-replacement) 한 건이 단계를 상태로 가집니다 | 정한 순서로만 진행합니다 |
| 반영했는데 지난 가격이면? | 시장에 취소를 요청하고, 되돌렸다는 답을 받아야 끝냅니다 | 끝난 교체는 다시 열지 않습니다 |
| 왜 취소됐는지 나중에 알 수 있나? | 처음 거절된 이유를 끝까지 가집니다 | 되돌린 뒤에도 이유가 남습니다 |

## 요구사항

- 지난 결과는 비교하기 전에 취소합니다. 더 새로운 결과가 이미 있으면 건드리지 않습니다. ([R4](../docs/requirements.md#3-요구사항))
- 식별이 바뀌면 앞의 교체를 고치지 않고 새 교체를 시작합니다. ([R3](../docs/requirements.md#3-요구사항))

## 모델

```mermaid
classDiagram
    direction LR
    class Replacement["교체 Replacement"] {
        collectionId: 어느 수집인가
        revision: 몇 번째 식별인가
        itemId: 상품과 사이즈
        price: 가격
        status: 진행 단계
        failureMessages: 거절된 이유
    }
    class Outbox["보낼 요청 outbox"] {
        반영, 확인, 비교 시작, 취소
    }
    Replacement "1" --> "*" Outbox : 상태와 함께 저장한다
```

상태와 다음에 보낼 요청을 한 트랜잭션에 저장합니다. 상태만 바뀌고 요청이 사라지거나, 저장되지 않은 일의 요청이 나가지 않게 했습니다.

## 교체 `Replacement`

교체는 한 번 쓰고 끝나는 기록입니다. 같은 가격이라도 식별이 바뀌면 새 교체를 만듭니다.

### Saga 조율

```mermaid
sequenceDiagram
    participant C as 수집
    participant R as 교체
    participant M as 시장
    C->>R: 새 가격 또는 바뀐 식별
    R->>M: ① 반영 요청
    alt 이미 더 새로운 가격이 있음
        M-->>R: 거절(이유)
        Note over R: 되돌릴 것이 없어 바로 끝냄
    else 반영함
        M-->>R: 반영함
        R->>C: ② 아직 맞는지 확인
        alt 그사이 바뀜
            C-->>R: 거절(이유)
            R->>M: ③ 취소 요청
            M-->>R: 되돌림
            Note over R: 취소로 끝냄
        else 아직 맞음
            C-->>R: 승인
            R->>M: ③ 비교 시작
            Note over R,M: 보상할 수 없는 지점
        end
    end
```

```mermaid
stateDiagram-v2
    state "반영 요청함 PENDING" as P
    state "반영됨 UPDATED" as U
    state "비교 시작 APPROVED" as A
    state "되돌리는 중 CANCELLING" as X
    state "취소됨 CANCELLED" as D
    [*] --> P
    P --> U : 시장이 반영
    P --> D : 시장이 거절
    U --> A : 수집이 승인
    U --> X : 수집이 거절
    X --> D : 시장이 되돌림
    A --> [*]
    D --> [*]
```

### 핵심 불변식

- **정한 순서로만 진행하고, 끝난 교체는 다시 열지 않습니다.** (INV-4)
- **되돌린 뒤에도 처음 거절된 이유가 남습니다.** (INV-5)

## 코드와 테스트

| 하는 일 | 코드 | 테스트 |
|---|---|---|
| 상태를 바꿔도 되는지 | [Replacement](replacement-domain/replacement-domain-core/src/main/java/demo/replacement/domain/entity/Replacement.java)의 `validateTransitionTo` | [ReplacementDomainServiceImplTest](replacement-domain/replacement-domain-core/src/test/java/demo/replacement/domain/ReplacementDomainServiceImplTest.java)의 `INV_4_재초기화하거나_승인을_번복할_수_없다` |
| 시장의 답을 받아 다음을 정함 | [ReplacementUpdateSaga](replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementUpdateSaga.java) | [ReplacementUpdateSagaTest](replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java) |
| 수집의 답을 받아 비교나 취소를 요청함 | [ReplacementApprovalSaga](replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java) | 같은 파일의 `refusedApprovalRequestsOneCancellationForTheOriginalReplacementEvenOnReplay` |

왜 반영한 뒤에 확인하는지는 [가격 반영과 취소](../docs/saga.md)에 있고, [시연 노트북](../demo.ipynb)의 2번에서 볼 수 있습니다.
