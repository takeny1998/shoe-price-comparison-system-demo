# 교체

가격 반영을 조율하는 서비스입니다. 수집과 시장에 차례로 묻고, **비교에 쓸지 취소할지**를 끝까지 책임집니다.

## 교체가 따로 있는 이유

시장은 가격을 반영할 수 있지만 그 가격이 최신인지 모릅니다. 수집은 최신인지 알지만 시장이 무엇을 반영했는지 모릅니다. 두 답이 따로 오므로, 지금 어느 답을 기다리는지 기록하고 다음 일을 정하는 곳이 필요합니다.

```mermaid
stateDiagram-v2
    [*] --> PENDING : 새 가격
    PENDING --> CANCELLED : 시장이 거절
    PENDING --> UPDATED : 시장이 반영
    UPDATED --> APPROVED : 수집이 승인
    UPDATED --> CANCELLING : 수집이 거절
    CANCELLING --> CANCELLED : 시장이 되돌림
```

시장이 거절하면 되돌릴 가격이 없어 바로 끝냅니다. 반영한 뒤에 거절되면 시장이 되돌렸다는 답을 받아야 끝냅니다. 처음에 거절된 이유는 취소가 끝난 뒤에도 남깁니다.

- 진행: [ReplacementUpdateSaga](replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementUpdateSaga.java), [ReplacementApprovalSaga](replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)
- 테스트: [ReplacementUpdateSagaTest](replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java)
- 전체 과정: [가격 반영과 취소](../docs/saga.md)
- 직접 보기: `java Demo.java`의 2번과 3번
