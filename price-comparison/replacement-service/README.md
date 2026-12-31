# 가격 교체와 승인


시장이 가격을 반영한 사이에 수집 쪽에서 사이즈를 정정할 수 있다. **교체 한 건**은 시장의 반영 결과와 수집의 승인 결과를 연결한다. 어느 응답까지 받았는지 알아야 늦은 거절을 한 번만 처리할 수 있다.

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

[메서드별 판단과 시험](../../docs/domain/replacement.md) · [업무 규칙](../../docs/requirements.md) · [실행 방법](../README.md)
