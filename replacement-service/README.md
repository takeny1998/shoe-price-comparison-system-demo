# 가격 교체와 승인

[전체 흐름](../README.md) · [판단 코드와 시험](../docs/domain/replacement.md)

[시장](../market-service/README.md)은 가격을 반영할 수 있지만 그 근거가 아직 최신인지는 [수집](../collection-service/README.md)만 안다. 두 응답이 따로 오므로 **교체 한 건**이 어느 요청의 무엇을 기다리는지 기록한다.

시장이 거절하면 되돌릴 가격이 없다. 시장이 반영한 뒤 수집이 거절하면 그 변경의 취소를 요청하고 응답을 기다린다. 반영된 가격의 소유권까지 교체가 판단하면 시장의 이력을 중복 관리하게 된다.

## 시장 반영과 수집 승인이 엇갈릴 때

```mermaid
stateDiagram-v2
    [*] --> PENDING : 교체 요청
    PENDING --> CANCELLED : 시장 거절
    PENDING --> UPDATED : 시장 반영
    UPDATED --> APPROVED : 수집 승인
    UPDATED --> CANCELLING : 수집 거절
    CANCELLING --> CANCELLED : 시장 보상 응답
    APPROVED --> [*]
    CANCELLED --> [*]
```

`Replacement`는 허용된 전이와 거절 사유를 보존한다. 시장 거절은 반영한 가격이 없어 곧바로 끝난다. 수집 거절은 시장이 되돌릴 수 있는지 확인할 때까지 기다린다.

각 단계의 결과와 다음 발행 요청을 같은 지역 트랜잭션에 저장한다. 발행 대기 기록이 **Outbox**, 응답을 받아 다음 요청이나 보상을 선택하는 흐름이 **Saga**다. 승인 후 시장 확정은 별도 메시지로 진행된다.

`java Demo.java 1`에서 늦은 거절을 확인한다. [취소 요청을 남기는 곳](replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java#L57) · [반복 거절 시험](replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java#L289)

[메서드별 판단과 시험](../docs/domain/replacement.md) · [업무 규칙](../docs/requirements.md) · [실행 방법](../docs/price-comparison.md)
