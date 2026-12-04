# ADR 0003: 독립 단계 전달과 조건부 보상

`ScenarioQueue`는 간단한 `ArrayDeque`로 회차별 요청을 보관합니다. 단계는 `runNext()`에서만 수행됩니다. Product의 현재 Observation ID/Revision과 Catalog의 매핑 Revision은 독립된 승인 조건입니다. 보상은 이전 변경 주체가 여전히 소유한 시장 상태만 복원합니다. Release는 현재 유효 시장 상태를 재검증한 다음 메모리 상태·Outbox를 함께 확정합니다. 실제 브로커·영속 트랜잭션은 범위 밖입니다.
