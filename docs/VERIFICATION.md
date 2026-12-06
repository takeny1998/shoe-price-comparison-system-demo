# 검증 기록

```sh
./mvnw -B -ntp install
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar
```

기존 후보 `6041a862786163a5d4b55df862e07855e4314346`에 회귀 테스트만 추가한 상태에서 실행했을 때, 연속 취소 뒤 `Opportunity.isActive()`가 참으로 남아 테스트가 실패했습니다. 보정 커밋은 `53a6005dbe69ed9331a33cee3701baf07e3049ac`입니다. 도메인 회귀 테스트가 취소된 A의 재활성화 방지를, 저장 경계 테스트가 같은 관측과 시각의 두 회차 식별 및 취소 응답 재발행을 확인합니다.

Java 21.0.12와 Maven 3.9.11을 사용했습니다. Opportunity 모듈 검사에서 도메인 4건과 저장 경계 3건이 통과했습니다. 원격 검증 설정까지 포함한 `143d6ca4009b20d4ff1b1fa2fb84d4ebbfd7fdd9`에서 루트 `./mvnw -B -ntp install`을 실행해 24개 모듈과 테스트 21건이 통과했습니다. 실행 JAR에서 공개 차액 50,000원, 회원 A 55,000원 및 전달 적격, 회원 B 50,000원 및 최소 기준 미달, 모의 전달 1건을 확인했습니다.

| 검증한 명제 | 입력과 실제 결과 | 테스트 |
| --- | --- | --- |
| 식별권 | 중복 등록에서 ID 유지, 서로 다른 두 소유권 충돌, 이전 후 새 소유자에서 동일 ID 확인 | `CatalogRegistrationTest`, `CatalogOwnershipTest` |
| Product 관측·해석 | 중복 관측 무변경, 이전 사실의 스냅샷 보존, 늦은 관측 거절, ID·Revision 불일치 및 합성 할인 | `ProductCollectionApplicationTest`, `ProductObservationTest`, `ProductDomainServiceTest` |
| Product 입력과 발행 | 0원 입력 조기 거절, 등급 값 변환, 발행 실패와 요청 재수신에서 동일한 응답 유지 | `ProductInputContractTest`, `ProductOutboundAdapterTest` |
| 기여·이력·시장 재평가 | 지연 기여 거절, 뒤늦은 보상에서 최신 상태 보호, 만료·다른 상품 제외, 공개 후 보상 거절 | `ContributionDomainServiceTest` |
| 연속 취소 | A 취소 직후 B 유지, B 취소 뒤 두 기여 모두 취소 및 시장 비활성, 중복 취소 효과 없음 | `ContributionDomainServiceTest.cancellingSuccessiveContributionsDoesNotResurrectCancelledPredecessor` |
| 저장 경계의 회차 출처 | 관측 ID와 시각이 같은 서로 다른 Revision의 회차를 식별하고, 저장에서 읽은 선행 상태를 반영하며 기존 취소 응답을 재발행 | `OpportunityCompensationApplicationTest` |
| 통합 Saga | 생성·기여·승인 중복에 기여·승인·공개 요청 각각 한 번, 상관 ID가 맞는 보상 응답만 반영 | `IntegrationSagaTest` |
| 생성 완료 재발행 | 같은 생성 요청을 재수신해 동일한 응답 ID를 발행하고 새 기여 의무를 만들지 않음 | `DemoFlowAcceptanceTest.resendsTheSameIntegrationCreationResponseWithoutStartingAnotherContribution` |
| 공개 확정 | 스냅샷 준비 전과 참조 교체 전 실패에 부분 저장 0건, 교체 후 발행 실패는 기존 ID로 재시도 | `OpportunityReleaseApplicationTest` |
| 회원 판단 | 계산 실패, 기준 미달, 적격, 구독·전달 대상 부재를 분리 | `NotificationDomainServiceTest` |
| 회원별 응답 조정 | 실패 알림은 전달 의무 없음, 적격 알림은 전달 의무를 기록한 뒤 수신 확인과 사가를 완료, 중복 응답 무효화 | `MemberProfitCalculationSagaTest` |
| 회원 평가 확정 | 저장 중 예외에 알림·응답·전달의 부분 저장 없음, 견적 사가는 대기 유지, 이후 정상 확정에서 전달과 응답 ID 보존 | `MemberNotificationStorageTest` |
| 다섯 업무 영역 | 정상 공개와 개인화, Catalog 이전만으로 재해석·신규 통합 요청, 승인 실패 뒤 보상, 회원 계산 실패 및 전달 실패 격리 | `DemoFlowAcceptanceTest` |

원본 코드 패턴의 보정 커밋과 메서드별 근거는 [원본 코드 대조](SOURCE_ALIGNMENT.md)에 기록합니다.

보상 경로는 `ContributionMessageListenerImpl.cancelContribution`에서 기여 상태를 준비하고, `ContributionDomainServiceImpl.cancelContribution`에서 현재 회차 소유권과 이력 복원 적격성을 판단합니다. 정상 복원과 공개 확정 후 취소 거절은 기존 테스트가 계속 검증합니다.

검증 범위는 합성 데이터, 단일 JVM, 메모리 저장 및 모의 큐입니다. 운영 DB, 브로커, 외부 서비스와 운영 인수는 미검증입니다.

V9 증분 보정에서 기존 기준 `91416fb94d7c36c4883c43ba99eecb2dc98e93f3`의 0원 관측이 저장된 뒤 통합에서 거절됨을 재현했습니다. 양수 관측 입력, 등급 변환과 Product 응답 재발행을 보정했습니다. Product·Catalog·Integration·Member 테스트를 업무 판단, 응용 조정, 저장 의미에 맞춰 나눴습니다. Opportunity의 연속 취소와 공개 확정 검증 및 다섯 업무 영역의 종단 간 검증은 유지했습니다.

운영 예외와 공개 데모의 계약, 회귀 반례와 실행 방법은 [실패 처리와 전파](FAILURE_HANDLING.md)에 기록합니다.


## 쓰기와 발행 의무의 실패 일관성

| 저장 영역 | 실제 반례 | 검증 메서드 |
| --- | --- | --- |
| Catalog | 이전과 재해석 기록 뒤 예외를 주입하면 원 소유권으로 돌아가고 추가 발행 의무가 남지 않습니다. | `CatalogOwnershipTest.restoresOwnershipAndPendingInterpretationsWhenTheTransactionFails` |
| Product | 재해석 처리 뒤 예외를 주입하면 이전 Revision과 Outbox로 돌아갑니다. 같은 입력으로 재시도하면 Revision과 발행 의무가 한 번 반영됩니다. | `ProductObservationTest.restoresObservationRevisionAndIntegrationOutboxTogetherOnFailure` |
| Integration | 회차·두 사가의 상태 수정과 승인/공개 의무 변경 뒤 예외를 주입하면 기존 상태 및 발행 ID가 함께 복원됩니다. | `IntegrationTransactionTest.restoresTheRoundBothSagaStatesAndOutboxWhenACommitFails` |
| Opportunity | Profit 매핑 전과 전체 확정 전 실패가 공개 시각·Profit·알림 의무를 남기지 않습니다. | `OpportunityReleaseApplicationTest.eachFailureBeforeTheStateSwapLeavesReleaseProfitAndNoticeAbsent` |
| Member | 알림과 발행 의무를 쓴 뒤 실패하면 견적 사가는 시작 상태이며 저장된 알림과 응답·전달 의무가 없습니다. | `MemberNotificationStorageTest` |

## 도메인 테스트의 소유 범위

`ProductDomainServiceTest.rejectsAnObservationBelongingToAnotherProduct`는 실제 수집에 쓰는 도메인 서비스가 다른 상품의 관측을 차단하고 현재 참조를 유지하는지 확인합니다. 승인·기여·회원 알림의 기존 테스트에 구체 결과 이벤트 단언을 추가했습니다. Catalog 및 알림 엔티티의 기존 테스트는 생성 입력 변경에 맞게 자료를 조립합니다.

`IntegrationLine`, `OpportunityHistory`, `Profit`의 ID 기반 동등성은 운영 모델에 맞춰 유지합니다. 공개 실행에서 이 객체의 `equals`에 의존하는 비교·선택 경로를 확인하지 못했으므로, 구현 당시 동등성을 확인한 전용 테스트 세 건은 V9 §15.1A와 §15.14에 따라 상시 검증에서 제외했습니다. 운영 경로에 연결된 보상·공개·저장 복원 테스트는 계속 실행합니다.
