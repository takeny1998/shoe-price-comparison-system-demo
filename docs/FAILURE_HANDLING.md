# 실패 처리와 전파

운영 원본 기준은 `a49bc682c46ff678a1160fac9c7c9ff466ff04ad`입니다. 데모는 운영의 책임 경계를 대조해 합성 가격과 메모리 저장·전송으로 구현합니다. 아래 분류는 컨벤션 V9 §12.7을 따른 변경 조건의 기록입니다.

| 조건과 수행 작업 | 분류와 보호하는 업무 명제 | 정상 상태에서 발생 가능한가 | 소유 경계와 결과 | 고유 검증 |
| --- | --- | --- | --- | --- |
| 바인딩 요청 내부 중복 및 동일 대상 이전 | P1. 명령의 바인딩과 출발·도착 계약 | 가능. 요청 자료의 조건 | Catalog 응용에서 조회·저장 전에 검증 | `rejectsInvalidRegistrationAndTransferBeforeStoringChanges` |
| 통합·관측의 0원, 잘못된 시각, 범위 밖 등급 | P1. 입력 계약을 확립한 뒤 회차 또는 견적을 처리 | 가능. 요청 자료의 조건 | Integration·Product·Member 응용 입력에서 거절. 메시지 큐의 처리는 `INPUT_REJECTED` | `rejectsNonPositivePriceBeforeCreatingRoundOrTransmission`, `ProductInputContractTest`, `MemberApplicationServiceTest` |
| 기여 요청의 제공 가격이 양수가 아니거나 두 방향 가격이 모두 비어 있음 | P1. 적어도 한 방향의 유효한 가격을 제공 | 가능. 외부 요청의 조건 | `ContributionMessageListenerImpl`에서 Jakarta 검증 후 저장·응답 전 거절. 운영 `OpportunityMessageListener`의 `Line` 제약에 대응 | `validatesContributionPricesBeforeSavingOrReplaying` |
| 견적 응답 상태·금액·사유 조합 불일치 | P1. 완료는 금액과 빈 사유, 실패는 빈 금액과 실패 사유를 전달 | 가능. 외부 응답의 조건 | Member 응용 처리 시작 전 거절. `PENDING`과 상태 누락은 메시지 수신에서도 거절. 운영 `NotificationMessageListener.ProfitCalculationResponse`와 대응 | `rejectsInconsistentResultsBeforeLookingUpOrCompletingTheSaga` |
| 견적의 요청 관측이 저장소에 없음 | Q. 근거 부재를 견적 업무 실패로 전달 | 가능. 유효한 요청의 관측이 이미 정리될 수 있음 | `ProductProfitCalculationRequestHelper`가 `FAILED` 응답을 생성. 공개 데모의 불변 관측 기반 견적 계약 | `reportsMissingObservationAsBusinessFailure` |
| 조회된 견적 관측이 요청의 상품 또는 가격과 다름 | P1. 요청이 같은 불변 관측 사실을 참조해야 함 | 가능. 요청의 참조 조합이 잘못될 수 있음 | Product 응용 예외를 수신 어댑터가 전송 계약 거절로 변환. 응답 저장·재발행 없음 | `refusesContradictoryObservationBeforePublishingOrReplayingAnOutcome` |
| 식별권 충돌, 오래된 수집, 공개 후 취소 | P2. 정상 상태에서 허용된 명령만 진행 | 가능. 정상 객체도 명령을 거절할 수 있음 | Catalog·Product·Opportunity 도메인 예외. 운영 `CatalogEntry.registrationTarget`, `ProductDomainServiceImpl.acceptCollection`, `ContributionDomainServiceImpl.cancelContribution`에 대응 | 각 도메인 테스트에서 예외 타입과 취소 회귀 확인 |
| 현재 관측 또는 이미 참조하는 필수 저장 객체가 없음 | N4. 이미 확립된 참조를 완전하게 조회 | 기존 참조가 불일치한 상태 | 응용 조회 경계에서 식별자를 가진 예외. 운영 `IntegrationSagaHelper.findIntegration`과 기여 수신의 조회 예외에 대응. 승인 요청의 관측 부재는 별도 업무 실패 경로 유지 | `missingCancellationTargetDoesNotCreateAResponse`, 승인 실패·보상 회귀 |
| 오래된 기여 또는 현재 관측·Revision 불일치 | Q. 업무상 거절 사유를 상태 및 사가 응답과 함께 보존 | 가능. 정상 요청이 더 최신 사실을 만나서 거절될 수 있음 | 도메인 결과와 응답 Outbox에 사유를 기록하며 수신 사가가 상태를 확정. 운영의 기여·승인 실패 이벤트에 대응 | `staleApprovalThroughTheBusCancelsBeforeProfitCanBePublished`에서 복수 사유 조회 |
| 등록되지 않은 자료형, 사가 식별자 부재, 알 수 없는 전송 상태 | T. 수신 자료 구조와 분기 보장 | 가능. 비신뢰 전송 자료의 조건 | 메시지 수신 경계 거절. 버스 기록은 `INPUT_REJECTED`이고 재투입 대상에서 제외 | `retainsRejectionsAndOnlyRetriesExplicitTransientFailureWithItsOriginalMessageId` |
| 메시지 처리 중 기술 실패 | 실행·재전달 계약. 업무 실패 응답과 기술 실패를 분리 | 가능. 메시지와 업무 상태가 유효해도 발생 | 버스가 원인·메시지 ID·분류를 보존. `RETRYABLE`만 수동 재투입. 미분류 오류는 `PROCESSING_ERROR`로 보관 | 같은 메시지 ID 재전달과 영구·미분류 오류 보관 |
| 전송 함수의 실패 반환·전송 예외·완료 기록 예외 | 실행·재전달 계약. 회원별 전달 의무와 업무 평가 상태를 보존 | 가능. 적격 회원도 전송에 실패할 수 있음 | 전달 어댑터가 실패한 의무를 그대로 두고 다음 항목을 처리. 완료 기록 예외는 호출자에게 전파 | `sendingExceptionKeepsTheFirstObligationAndAllowsTheSecondMemberToFinish`, `completionStorageFailureIsNotHandledAsTransportFailure` |

견적 응답에는 `COMPLETED` 또는 `FAILED`가 필수입니다. 통합·알림 조회는 각각 통합 ID와 회원 ID·수익 ID를 기준으로 상태 및 업무 실패 사유를 읽습니다. 수신 확인용 `Receipt`에는 업무 실패 사유를 싣지 않습니다.

## 실행

```sh
./mvnw -B -ntp clean install
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar --failure-demo
```

실패 모드는 오래된 기여와 회원 견적 실패의 사유, 가격이 없는 기여 요청의 입력 거절을 출력합니다. 재시도 분류와 전송 실패 격리는 메모리에서 검증합니다. HTTP 오류 응답, 브라우저 표시, 실제 Kafka 재시도와 격리 토픽은 이 실행 범위 밖입니다.
