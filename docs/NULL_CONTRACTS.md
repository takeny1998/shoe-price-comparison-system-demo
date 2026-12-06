# 모듈 간 null 계약

Maven은 생산 코드를 JSpecify `@NullMarked` 패키지에서 컴파일하고 NullAway로 입력, 반환, 구현체와 제네릭 원소를 검사합니다. 테스트 소스도 금지 API 검사와 JUnit 실행에 포함됩니다. 소스에서 `Objects.requireNonNull`과 그 변형을 사용하면 Maven의 `validate` 단계에서 빌드가 실패합니다. [빌드 설정](../pom.xml)

## 입력 포트의 부재 계약

| 입력 포트 또는 전송 계약 | 부재가 허용되는 값 | 소비 단계 |
| --- | --- | --- |
| `OpportunityMessageListener.ContributionRequest` | 시장 거래 방향에 해당하지 않는 매도·매수 가격 | 기여 변환에서 `Optional<Money>`로 전달. 공개 계산은 두 방향의 가격이 있는 조합을 비교 |
| `NotificationMessageListener.ProfitCalculationResponse` | 견적 실패에 따라 산출되지 않은 금액 | 회원 도메인이 실패 결과를 확정. 전달 의무는 적격 결과의 금액으로만 생성 |
| `MessageEnvelope` | 해석·통합 생성처럼 사가를 시작하기 이전의 `sagaId` | 사가 전용 수신기는 식별자가 없으면 요청을 거절 |

전송 자료는 위 계약에 해당하는 필드만 같은 방식으로 표시합니다. 내부 상태의 부재는 `Optional`로 표현하고, 필수 ID·시각·상태는 완전한 객체를 생성할 때 확립합니다. 필수 인자의 null 계약은 컴파일러가 강제합니다. [NullAway의 JSpecify 지원](https://github.com/apache/nullaway/wiki/JSpecify-Support)

## 모듈 의존 방향

유효 POM의 내부 직접 의존을 계약 제공자에서 소비자로 읽으면 집계 루트를 포함해 24개 모듈, 생산 의존 36개, 테스트 전용 의존 2개입니다.

| 출발 | 도착 | 확인할 계약 |
| --- | --- | --- |
| `common-domain` | 다섯 도메인 코어 | 식별자, 금액, 등급 값의 생성과 소비 |
| 각 도메인 코어 | 같은 업무 영역의 응용 모듈 | 생성 전 상태, 확립된 식별자, 관측과 계산의 부재 |
| 각 응용 모듈 | 같은 업무 영역의 데이터 접근·메시징 | 입력 포트 구현, 출력 포트 구현, 저장·발행 결과 |
| `common-messaging` | 다섯 메시징 모듈 | 공통 봉투, 사가 식별자와 전송 자료 |
| 데이터 접근·메시징 10개 | `demo-container` | 포트의 실제 구현체, 발행과 구독 |
| `product-data-access`, `opportunity-messaging` | 각각 `product-messaging`, `opportunity-data-access` | 테스트에서 사용하는 어댑터 연결 |

## Java 호출과 저장 복원

| 값 | 확립 지점과 소비 경로 | 부재 의미 |
| --- | --- | --- |
| 바인딩·상품 식별권 | `CatalogEntry.Draft.initialize` 및 `CatalogBinding.Draft.initialize` → 등록 결과와 `CatalogEntryDataAccessMapper` → 바인딩 소유권 조회 | 등록 전에는 식별 객체 대신 바인딩 텍스트를 전달 |
| 현재 관측과 해석 | `Product.changeCurrentObservation` → `ProductDataAccessMapper` → `ProductApplicationServiceImpl.collect` → `ProductDomainService.acceptCollection`. `Observation.updateCatalogEntry` → `ObservationDataAccessMapper`/조회 | 최초 관측 전과 해석 전은 N3. 현재 관측 ID가 있는데 저장소가 비었으면 N4. 해석 직후에는 요청의 확립된 ID를 통합 발행에 전달 |
| 통합 회차 | `IntegrationDataMapper.toIntegration` → `Integration.Draft.initialize` 및 `IntegrationDataAccessMapper`. `IntegrationContributionOutbox`와 `IntegrationObservationOutbox` → 각 사가의 조회와 저장 | 회차는 ID, 생성 시각, 상태, 회차 행과 함께 생성. 아직 시작되지 않은 승인과 기여 응답의 부재는 N3 |
| 기여 및 공개 | `Contribution.Draft.initialize`에서 기여 초기 상태 확립 → `ContributionRepository`·`OpportunityRepository`·`ContributionResponseOutbox` → `MemoryOpportunityStore`. `Opportunity.State` → `OpportunityHistory` → 취소·공개 | 회차가 없는 시장과 공개 전 `releasedAt`은 N3. 저장된 선행 기여 조회가 비어 있으면 N4 |
| 회원별 견적 | `Member.Draft.initialize` → 회원 저장 및 등록 결과. 견적 응답 → `MemberProfitCalculationSaga` → `NotificationDomainService` → 알림 저장과 전달 | 실패 시 견적 금액 부재는 N2. 적격 금액은 `NotificationCalculatedEvent`를 통해 전달 |

## 비동기 경계

`DemoConfiguration.assemble`의 12개 구독을 기준으로 발행 자료형, 수신 메서드, 입력 포트를 대응했습니다. 사가가 없는 해석 및 통합 생성에서는 봉투의 `sagaId`가 선택 값입니다. 기여·취소·공개, 기여·승인 응답, 승인과 견적 요청 및 견적 응답에서 수신 어댑터가 사가 식별자를 확인한 뒤 응용 포트로 전달합니다. 공개 통지와 회원 후보는 원래 봉투의 값을 유지하고, 견적 요청은 회원별 사가에서 새로 확립한 식별자를 사용합니다.

| 발행 자료형 | 수신 메서드 | 응용 단계 |
| --- | --- | --- |
| `CatalogInterpretation` | `ProductInboundAdapter.receiveInterpretation` | 해석 변경과 통합 생성 요청 |
| `IntegrationCreation` | `IntegrationInboundAdapter.receiveCreation` | 회차 생성 또는 기존 완료 응답 재발행 |
| `ContributionRequest` / `CancellationRequest` / `ReleaseRequest` | `OpportunityInboundAdapter.receiveContribution` / `receiveCancellation` / `receiveRelease` | 기여, 조건부 보상, 공개 |
| `ContributionResponse` / `ApprovalResponse` | `IntegrationInboundAdapter.receiveContribution` / `receiveApproval` | 성공·실패·취소 응답과 사가 전이 |
| `ApprovalRequest` / `ProfitCalculationRequest` | `ProductInboundAdapter.receiveApproval` / `receiveCalculation` | 현재성·승인 취소, 회원 견적 |
| `ProfitNotice` / `NotificationCandidate` | `MemberNotificationMessageAdapter.routeProfit` / `receiveCandidate` | 회원별 후보와 견적 요청 |
| `ProfitCalculationResponse` | `MemberProfitResponseMessageAdapter.receive` | 알림 상태 확정 및 전달 의무 |

재전달은 같은 자료형과 수신 포트로 돌아옵니다. 기존 응답 재사용과 실패 목록의 재투입 경로는 새 값의 필수 여부를 바꾸지 않습니다. 회원 견적 실패의 `profit` 부재는 전송 및 입력 포트에서 명시하고, 내부 계산 및 저장에는 `Optional`로 전달합니다. [실행 조립](../demo-container/src/main/java/demo/DemoConfiguration.java), [데이터 생명주기](DATA_LIFECYCLE.md)

## 실행 중 거절하는 경우

사가 전용 메시지의 식별자가 없는 경우 수신 어댑터가 요청을 거절합니다. Product가 현재 관측 ID를 보유했는데 저장소에서 해당 관측을 찾지 못하면 상태 불일치로 처리합니다. 회원 견적 금액이 없으면 알림 도메인이 실패 결과를 기록합니다. 가격 양수, 관측·유효 시각 순서, 회원 등급 범위와 같은 업무 조건은 해당 소유 경계에서 검증합니다.
