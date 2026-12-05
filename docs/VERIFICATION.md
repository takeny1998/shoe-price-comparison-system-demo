# 검증 기록

```sh
./mvnw -B -ntp install
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar
```

아래 통과 결과의 확인 기준 커밋은 `8ec21be99fb6d6201a7c136b6d2f463894f946c4`의 구현입니다. Java 21과 Maven 3.9.11에서 `./mvnw -B -ntp -pl demo-container -am install`을 실행해 테스트 19건이 통과했습니다. 공개 문서는 아래 명제의 근거가 되는 테스트의 읽기 경로를 제공합니다.

| 검증한 명제 | 입력과 실제 결과 | 테스트 |
| --- | --- | --- |
| 식별권 | 중복 등록에서 ID 유지, 서로 다른 두 소유권 충돌, 이전 후 새 소유자에서 동일 ID 확인 | `CatalogOwnershipTest` |
| Product 독립 현재성 | 이전 관측 재수신·순서 역전, ID·Revision 각각 또는 동시 불일치, 합성 할인 3가지 확인 | `ProductObservationTest` |
| 기여·이력·시장 재평가 | 지연 기여 거절, 뒤늦은 보상에서 최신 상태 보호, 만료·다른 상품 제외, 공개 후 보상 거절 | `ContributionDomainServiceTest` |
| 통합 Saga | 생성·기여·승인 중복에 요청 한 번, 사가 ID와 기여 ID가 맞는 보상 응답만 반영 | `IntegrationSagaTest` |
| 공개 확정 | 스냅샷 준비 전과 참조 교체 전 실패에 부분 저장 0건, 교체 후 발행 실패는 기존 ID로 재시도 | `OpportunityReleaseApplicationTest` |
| 회원 판단 | 계산 실패, 기준 미달, 적격, 구독·전달 대상 부재를 분리 | `NotificationDomainServiceTest` |
| 회원별 응답 | A 실패와 B 성공을 독립 저장, 중복 응답에 알림·전달 의무 유지 | `MemberProfitCalculationSagaTest` |
| 다섯 업무 영역 | 정상 공개와 개인화, Catalog 이전 뒤 재해석, 승인 실패 뒤 보상, 회원 계산 실패 및 전달 실패 격리 | `DemoFlowAcceptanceTest` |

별도 연속 취소 반례에서는 A 반영 → B 반영 → A 취소 → B 취소를 실행했습니다. A 취소 직후 B 유지와 B 취소 직후 A 복원을 관측했습니다. 재활성 방지 기준은 실패입니다. 이 명제는 위 Maven 통과 건수에 포함되지 않습니다.

검증 범위는 합성 데이터, 단일 JVM, 메모리 저장 및 모의 큐입니다. 운영 DB, 브로커, 외부 서비스와 운영 인수는 미검증입니다.
