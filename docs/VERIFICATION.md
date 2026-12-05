# 검증 기록

```sh
./mvnw -B -ntp install
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar
```

기존 후보 `6041a862786163a5d4b55df862e07855e4314346`에 회귀 테스트만 추가한 상태에서 실행했을 때, 연속 취소 뒤 `Opportunity.isActive()`가 참으로 남아 테스트가 실패했습니다. 보정 커밋은 `53a6005dbe69ed9331a33cee3701baf07e3049ac`입니다. 도메인 회귀 테스트가 취소된 A의 재활성화 방지를, 저장 경계 테스트가 같은 관측과 시각의 두 회차 식별 및 취소 응답 재발행을 확인합니다.

Java 21.0.12와 Maven 3.9.11을 사용했습니다. Opportunity 모듈 검사에서 도메인 4건과 저장 경계 3건이 통과했습니다. 원격 검증 설정까지 포함한 `143d6ca4009b20d4ff1b1fa2fb84d4ebbfd7fdd9`에서 루트 `./mvnw -B -ntp install`을 실행해 24개 모듈과 테스트 21건이 통과했습니다. 실행 JAR에서 공개 차액 50,000원, 회원 A 55,000원 및 전달 적격, 회원 B 50,000원 및 최소 기준 미달, 모의 전달 1건을 확인했습니다.

| 검증한 명제 | 입력과 실제 결과 | 테스트 |
| --- | --- | --- |
| 식별권 | 중복 등록에서 ID 유지, 서로 다른 두 소유권 충돌, 이전 후 새 소유자에서 동일 ID 확인 | `CatalogOwnershipTest` |
| Product 독립 현재성 | 이전 관측 재수신·순서 역전, ID·Revision 각각 또는 동시 불일치, 합성 할인 3가지 확인 | `ProductObservationTest` |
| 기여·이력·시장 재평가 | 지연 기여 거절, 뒤늦은 보상에서 최신 상태 보호, 만료·다른 상품 제외, 공개 후 보상 거절 | `ContributionDomainServiceTest` |
| 연속 취소 | A 취소 직후 B 유지, B 취소 뒤 두 기여 모두 취소 및 시장 비활성, 중복 취소 효과 없음 | `ContributionDomainServiceTest.cancellingSuccessiveContributionsDoesNotResurrectCancelledPredecessor` |
| 저장 경계의 회차 출처 | 관측 ID와 시각이 같은 서로 다른 Revision의 회차를 식별하고, 저장에서 읽은 선행 상태를 반영하며 기존 취소 응답을 재발행 | `OpportunityCompensationApplicationTest` |
| 통합 Saga | 생성·기여·승인 중복에 요청 한 번, 사가 ID와 기여 ID가 맞는 보상 응답만 반영 | `IntegrationSagaTest` |
| 공개 확정 | 스냅샷 준비 전과 참조 교체 전 실패에 부분 저장 0건, 교체 후 발행 실패는 기존 ID로 재시도 | `OpportunityReleaseApplicationTest` |
| 회원 판단 | 계산 실패, 기준 미달, 적격, 구독·전달 대상 부재를 분리 | `NotificationDomainServiceTest` |
| 회원별 응답 | A 실패와 B 성공을 독립 저장, 중복 응답에 알림·전달 의무 유지 | `MemberProfitCalculationSagaTest` |
| 다섯 업무 영역 | 정상 공개와 개인화, Catalog 이전 뒤 재해석, 승인 실패 뒤 보상, 회원 계산 실패 및 전달 실패 격리 | `DemoFlowAcceptanceTest` |

보상 경로는 `ContributionMessageListenerImpl.cancelContribution`에서 기여 상태를 준비하고, `ContributionDomainServiceImpl.cancelContribution`에서 현재 회차 소유권과 이력 복원 적격성을 판단합니다. 정상 복원과 공개 확정 후 취소 거절은 기존 테스트가 계속 검증합니다.

검증 범위는 합성 데이터, 단일 JVM, 메모리 저장 및 모의 큐입니다. 운영 DB, 브로커, 외부 서비스와 운영 인수는 미검증입니다.
