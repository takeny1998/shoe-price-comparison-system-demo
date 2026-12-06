# 모듈 간 null 계약

Maven은 생산 코드를 JSpecify `@NullMarked` 패키지에서 컴파일합니다. 실제로 비어 있을 수 있는 값에는 `@Nullable`을 표시합니다. NullAway의 JSpecify 모드와 JDK 컬렉션 모델이 호출 인자, 반환, 구현체, 제네릭 원소를 검사합니다. 계약을 표시하지 않은 생산 클래스와 null 계약 위반은 컴파일 오류입니다. 기존 JUnit 소스는 정적 검사 범위에서 제외하며 Maven에서 실행합니다. [빌드 설정](../pom.xml), [NullAway 지원 범위와 JDK 요건](https://github.com/apache/nullaway/wiki/JSpecify-Support)

## 모듈 의존 방향

유효 POM의 내부 직접 의존을 계약 제공자에서 소비자로 읽으면 집계 루트를 포함해 24개 모듈, 생산 의존 35개, 테스트 전용 의존 2개입니다.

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
| 바인딩·상품 식별권 | `CatalogEntry.initializeIfNot` 및 `CatalogBinding.initializeIfNot` → 등록 결과와 `CatalogEntryDataAccessMapper` → 바인딩 소유권 조회 | 생성 중 식별자는 N3. 확립된 식별자가 필요한 접근·저장에서 초기화 누락은 N4 |
| 현재 관측과 해석 | `Product.changeCurrentObservation` → `ProductDataAccessMapper` → `ProductApplicationServiceImpl.collect` → `ProductDomainService.acceptCollection`. `Observation.updateCatalogEntry` → `ObservationDataAccessMapper`/조회 | 최초 관측 전과 해석 전은 N3. 현재 관측 ID가 있는데 저장소가 비었으면 N4. 해석 직후에는 요청의 확립된 ID를 통합 발행에 전달 |
| 통합 회차 | `Integration.initialize` → 생성 처리 및 `IntegrationDataAccessMapper`. `IntegrationWorkflowStore.Saga` → 기여·승인 사가 | 생성 전 회차 정보와 기여·승인 도달 전 일부 사가 상태는 N3. 개인 시장의 반대 거래 방향 가격은 N2 |
| 기여 및 공개 | `Contribution.initialize` 및 기여 결과 확정 → `ContributionCommitPort` → `MemoryOpportunityStore`. `Opportunity.State` → `OpportunityHistory` → 취소·공개 | 최초 상태와 공개 전 `releasedAt`은 N3. 시장 방향별 가격은 N2. 활성 이력의 선행 회차 또는 저장된 선행 기여 조회가 비어 있으면 N4 |
| 회원별 견적 | `Member.initialize` → 회원 저장 및 등록 결과. 견적 응답 → `MemberProfitCalculationSaga` → `NotificationDomainService` → 알림 저장과 전달 | 응답 실패 시 견적 금액, 평가 전 최소값은 N2 또는 N3. 발송 적격 상태에서 필요한 금액과 초기화된 알림 식별자가 비어 있으면 N4 |

## 비동기 경계

`DemoConfiguration.assemble`의 12개 구독을 기준으로 발행 자료형, 수신 메서드, 입력 포트를 대응했습니다. 사가가 없는 해석 및 통합 생성에서는 봉투의 `sagaId`가 선택 값입니다. 기여·취소·공개, 기여·승인 응답, 승인과 견적 요청 및 견적 응답에서 수신 어댑터가 사가 식별자를 확인한 뒤 응용 포트로 전달합니다. 공개 통지와 회원 후보는 원래 봉투의 값을 유지하고, 견적 요청은 회원별 사가에서 새로 확립한 식별자를 사용합니다.

| 발행 자료형 | 수신 메서드 | 응용 단계 |
| --- | --- | --- |
| `CatalogInterpretation` | `ProductInboundAdapter.receiveInterpretation` | 해석 변경과 통합 생성 요청 |
| `IntegrationCreation` | `IntegrationInboundAdapter.receiveCreation` | 회차 생성 또는 중복 회차 확인 |
| `ContributionRequest` / `CancellationRequest` / `ReleaseRequest` | `OpportunityInboundAdapter.receiveContribution` / `receiveCancellation` / `receiveRelease` | 기여, 조건부 보상, 공개 |
| `ContributionResponse` / `ApprovalResponse` | `IntegrationInboundAdapter.receiveContribution` / `receiveApproval` | 성공·실패·취소 응답과 사가 전이 |
| `ApprovalRequest` / `ProfitCalculationRequest` | `ProductInboundAdapter.receiveApproval` / `receiveCalculation` | 현재성·승인 취소, 회원 견적 |
| `ProfitNotice` / `NotificationCandidate` | `MemberNotificationMessageAdapter.routeProfit` / `receiveCandidate` | 회원별 후보와 견적 요청 |
| `ProfitCalculationResponse` | `MemberProfitResponseMessageAdapter.receive` | 알림 상태 확정 및 전달 의무 |

재전달은 같은 자료형과 수신 포트로 돌아옵니다. 기존 응답 재사용과 실패 목록의 재투입 경로는 새 값의 필수 여부를 바꾸지 않습니다. 회원 견적 실패의 `profit` 부재는 메시징, 응용 포트, 도메인, 스냅샷에 동일하게 표시합니다. [실행 조립](../demo-container/src/main/java/demo/DemoConfiguration.java), [데이터 생명주기](DATA_LIFECYCLE.md)

## 설치된 JAR을 사용하는 소비 프로젝트 확인

별도 Maven 프로젝트에서 로컬 저장소에 설치한 JAR을 사용했습니다. 정상 소비 1건은 컴파일됐고, 아래 6건은 지정된 검사에서 각각 실패했습니다.

| 사례 | 제공 계약 | 컴파일 오류 |
| --- | --- | --- |
| 필수 인자에 `null` | `common-domain`의 `ProductId` | `NullAway` |
| 선택 반환을 검사 없이 역참조 | `common-messaging`의 `MessageEnvelope.sagaId()` | `NullAway` |
| `List<@Nullable String>` 원소를 검사 없이 역참조 | 검증 전용 제공 JAR과 JDK `List.get` 모델 | `NullAway` |
| 구현에서 허용 입력을 좁힘 | `product-domain-core`의 `ProductDomainService.acceptCollection` | `NullAway` |
| 범위 표기 없이 생산 클래스 추가 | 어노테이션이 없는 별도 소비 패키지 | `RequireExplicitNullMarking` |
| Lombok 생성 접근자의 선택 반환을 검사 없이 역참조 | `product-domain-core`의 `Product.currentObservationId()` | `NullAway` |

## 중복 검사 삭제 원장

| 최초 런타임 검증이나 값의 확립 | 전달 경로 | 삭제한 검사 | 기존 실패 경계 |
| --- | --- | --- | --- |
| `MessageEnvelope`의 `flowId`, 원시 식별자를 검사하는 값 객체 생성자, `TradeType.valueOf` | `IntegrationInboundAdapter.receiveCreation` → `IntegrationMessageListener.CreationRequest` | `flowId`, `productId`, `observationId`, `market`, `tradeType`, `entryId`의 재검사 | 봉투 생성, 값 객체 생성, 열거값 변환. `CreationRequest`는 양수 가격과 관측·유효 시각을 검사 |
| `OpportunityInboundAdapter.receiveContribution`의 `sagaId` 확인, 원시 식별자를 검사하는 값 객체 생성자 | `OpportunityMessageListener.ContributionRequest` | `sagaId`, `integrationId`, `productId`, `observationId`, `marketId`, `entryId`의 재검사 | 사가 수신 경계와 값 객체 생성. `ContributionRequest`는 원시 시각을 검사하고 한쪽 가격의 부재를 허용 |
| `CatalogEntryId` 생성자 및 `MembershipGrade.fromLevel` | `ProductInboundAdapter` → `ReintegrationRequest`, `ProfitCalculationRequest` | 확립된 `catalogEntryId`와 등급 재검사 | 원시 ID는 값 객체에서 거절. 범위를 벗어난 등급은 `MembershipGrade.fromLevel`에서 거절 |

삭제한 검사의 응용 포트는 필수 타입 계약을 유지합니다. 그 포트를 검사 범위 밖에서 직접 호출한다면 호출자가 계약을 지켜야 합니다. 독립적인 공개 입력인 상품 수집, 식별권 이전, 수익 조회와 회원 설정의 생성 전제조건은 유지합니다. `Optional.empty()`, 최초 관측 부재, 한쪽 거래 가격 부재, 계산 실패, 저장 참조 불일치의 처리도 유지합니다.
