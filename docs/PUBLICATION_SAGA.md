# PublicationSaga · 공개 데모 설계와 검증

[README로 돌아가기](../README.md)

## 독립 관측에서 공개까지

운영 설계 문서 V3.27의 핵심은 외부 시장 조회, 식별, 시장 상태 반영과 수익 공개를 각각의 수명주기로 분리하는 것입니다. 공개 데모에서는 독립적으로 도착하는 가상 양수 가격이 입력입니다. 식별은 Catalog 바인딩으로 표현합니다. 한 시장의 교체는 별도 회차이며, 수익 공개 때 같은 상품의 유효한 구매·판매 시장을 비교합니다.

```mermaid
flowchart LR
    C["Catalog · 바인딩 소유권"] --> P["Product · 관측과 해석 Revision"]
    P --> I["Integration · 새 회차"]
    I --> G["Opportunity · 시장 적용과 이전 상태 기록"]
    G --> A["Product · 관측 ID와 Revision 승인"]
    A -->|승인| R["Opportunity · Release와 공개 수익 저장"]
    A -->|거절| K["Opportunity · 조건부 보상"]
    R --> Q["Profit 조회"]
    R --> M["Member · 회원별 견적 사가"]
    M -->|견적 요청| U["Product · 등급별 합성 계산"]
    U -->|견적 결과| M
    M -->|기준 충족| D["Delivery Outbox · 모의 전달"]
```

### 관측과 해석

[수집 응용](../product-service/product-domain/product-application-service/src/main/java/demo/product/application/ProductApplicationServiceImpl.java)이 수집 입력을 확인하고, [Product 도메인](../product-service/product-domain/product-domain-core/src/main/java/demo/product/domain/ProductDomainServiceImpl.java)이 관측 소속과 현재성을 판단합니다. 같은 관측의 재수신은 최초 관측 사실을 유지합니다. [Catalog 이전](../catalog-service/catalog-domain/catalog-application-service/src/main/java/demo/catalog/application/CatalogApplicationServiceImpl.java)은 이동한 바인딩을 사용한 관측을 찾아 재해석 의무를 저장합니다. [Product 재해석](../product-service/product-domain/product-application-service/src/main/java/demo/product/application/ResolutionMessageListenerImpl.java)은 현재 관측에 실제 해석 변경이 있을 때만 수정한 Revision과 새 통합 요청을 저장합니다.

### 기여와 승인

[통합 수신 응용](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationMessageListenerImpl.java)이 생성 입력을 검증하고 회차 생성을 조정합니다. 이미 완료된 흐름에는 기존 완료 응답을 같은 메시지 식별자로 다시 발행합니다. [기여 사가](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationContributionSaga.java)는 시장 반영 결과에서 승인 단계로 진행하고, [승인 사가](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationApprovalSaga.java)는 승인 결과에 따라 Release 또는 취소 의무를 저장합니다. Integration의 상태와 두 사가의 상관 상태는 별개로 저장합니다.

[기여 도메인](../opportunity-service/opportunity-domain/opportunity-domain-core/src/main/java/demo/opportunity/domain/ContributionDomainServiceImpl.java)은 현재 시장이 취소 대상 회차의 적용 결과인지 확인합니다. 현재 회차가 더 최신이면 시장을 건드리지 않습니다. 이전 상태를 적용한 기여가 유효한 경우 그 상태를 복원합니다. 선행 기여도 이미 취소됐거나 복원할 활성 이력이 없으면 시장을 비활성화합니다. 서로 다른 회차를 연달아 취소해도 먼저 취소한 상태가 되살아나지 않도록 하는 조건은 공개 데모에 추가했습니다.

### 공개 확정과 회원별 후속 처리

[공개 응용](../opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ContributionMessageListenerImpl.java)의 `releaseProfits`는 공개하지 않은 완료 기여를 대상으로 동작합니다. 도메인이 현재 유효한 시장 후보에서 양수 차액을 계산하고, 응용이 수익과 알림 후보 Outbox, 기여의 공개 시각을 함께 저장합니다. [공개 조회](../opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ProfitApplicationService.java)는 확정 수익의 저장소를 읽습니다.

[회원별 견적 사가](../member-service/member-domain/member-application-service/src/main/java/demo/member/application/saga/MemberProfitCalculationSaga.java)는 Product 계산 결과를 받아 해당 회원의 알림을 평가합니다. 견적 실패는 `FAILED`, 계산에 성공했으나 기준 미달이면 `CALCULATED`, 기준을 충족하면 `SATISFIED`입니다. 적격 알림에는 별도 전달 의무가 기록됩니다. [전달 스케줄러](../member-service/member-domain/member-application-service/src/main/java/demo/member/application/outbox/scheduler/delivery/DiscordDeliveryOutboxScheduler.java)는 전송이 실패한 의무를 동일 ID로 보존하며 다음 회원의 전송을 계속합니다.

## 초기화와 업무 상태 확정

응용 매퍼는 생성에 필요한 값으로 실제 엔티티를 조립합니다. 생성 시각과 업무에 따라 최초 ID는 해당 엔티티의 초기화에서 확정합니다. Repository는 저장된 ID·상태·자식을 Builder에 전달해 복원합니다. 응용은 도메인 이벤트를 받아 저장·발행 자료로 바꿉니다. 구체 이벤트는 Builder로 생성합니다.

| 업무 | 초기화, 판정, 저장 순서 |
| --- | --- |
| Catalog | 입력의 중복과 소유권 충돌을 확인한 뒤 신규 부모를 초기화합니다. 후보별로 기존 텍스트를 비교하고 실제 추가할 자식에만 ID를 부여합니다. [CatalogDomainServiceImpl](../catalog-service/catalog-domain/catalog-domain-core/src/main/java/demo/catalog/domain/CatalogDomainServiceImpl.java#L18) |
| Product | 응용이 신규 상품을 준비합니다. 수집 도메인은 관측 소속과 최신성을 검사한 뒤 관측 초기화와 현재 참조 변경을 수행합니다. 데모의 관측 ID는 이미 입력에서 확정되며 재수신에 사용됩니다. [ProductDomainServiceImpl](../product-service/product-domain/product-domain-core/src/main/java/demo/product/domain/ProductDomainServiceImpl.java#L30) |
| Integration | 가격을 확인하고 회차를 조립합니다. 초기화에서 회차 ID와 시각 및 `PENDING`을 설정한 뒤 소유 행을 초기화합니다. 완성된 생성 이벤트를 받은 후 응용이 회차·사가·Outbox를 기록합니다. [Integration](../integration-service/integration-domain/integration-domain-core/src/main/java/demo/integration/domain/entity/Integration.java#L66) · [IntegrationCreateHelper](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationCreateHelper.java#L23) |
| Opportunity | 기여 초기화에서는 ID와 시각을 채우고 결과 상태를 비워 둡니다. 현재성 실패는 `FAILED`와 실패 이벤트로 반환합니다. 시장 적용을 시작할 때도 상태는 미결정이며, 이력 캡처와 시장 적용이 끝난 뒤 `COMPLETED`를 확정합니다. [ContributionDomainServiceImpl](../opportunity-service/opportunity-domain/opportunity-domain-core/src/main/java/demo/opportunity/domain/ContributionDomainServiceImpl.java#L30) |
| Member | 최초 등록인지 판단한 뒤 회원 ID를 부여합니다. 알림은 초기화 전제를 확인하고 견적 상태를 받습니다. 실패 견적은 사유를 먼저 검사해 `FAILED`로 초기화합니다. 완료 견적은 `PENDING`에서 회원별 조건을 평가하고 최종 이벤트가 만들어진 뒤에만 저장합니다. [MemberDomainServiceImpl](../member-service/member-domain/member-domain-core/src/main/java/demo/member/domain/MemberDomainServiceImpl.java#L17) · [NotificationDomainServiceImpl](../member-service/member-domain/member-domain-core/src/main/java/demo/member/domain/NotificationDomainServiceImpl.java#L24) |

운영 대조 기준은 `a49bc682c46ff678a1160fac9c7c9ff466ff04ad`입니다. 특히 운영의 `ContributionDomainServiceImpl.createContribution`과 `NotificationDomainServiceImpl.createNotification`에서 초기화와 최종 상태의 시점을 대조했습니다. 관측의 입력 ID와 메모리 전송은 데모의 실행 계약입니다.

승인·기여·견적의 업무 실패는 사유를 담은 도메인 결과로 전달합니다. 입력 검증 위반, 수집 전제 위반, 이미 등록된 회원의 재등록, 공개된 기여의 취소 시도는 각 경계에서 예외로 거절합니다. 수신 실패의 분류와 기술 재시도는 [메모리 수신 큐](../common/common-messaging/src/main/java/demo/common/messaging/MemoryMessageBus.java#L45)에서 확인할 수 있습니다.

## 저장과 전송의 완료 경계

업무 데이터를 확정할 때 Application Mapper는 도메인 결과를 발행용 자료로 바꿉니다. OutboxHelper는 메시지 ID와 흐름·사가 정보를 붙이고, 업무 저장과 같은 메모리 트랜잭션에서 Outbox를 `STARTED`로 저장합니다. Messaging Mapper는 Publisher의 메모리 전송 자료로 변환합니다. [공개 결과 매퍼](../opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/mapper/ProfitDataMapper.java) · [알림 OutboxHelper](../opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/outbox/scheduler/notification/NotificationOutboxHelper.java)

[스케줄러 계약](../infrastructure/outbox/src/main/java/demo/outbox/OutboxScheduler.java)에 따라 대기 메시지를 읽고, Publisher에 메시지와 Helper의 콜백을 함께 넘깁니다. 메모리 전송 큐에 넣으면 콜백이 `COMPLETED`를 기록하고, 일반 발행 호출이 실패하면 `FAILED`를 기록합니다. 일반 스케줄러는 `STARTED`만 읽습니다. 기존 응답을 재발행할 때는 같은 식별자를 다시 `STARTED`로 등록합니다. Discord 모의 전달 실패는 완료 콜백을 호출하지 않으므로 다음 전달 차례에 다시 처리할 수 있습니다. [메모리 발행](../common/common-messaging/src/main/java/demo/common/messaging/MemoryPublication.java) · [모의 전달](../member-service/member-messaging/src/main/java/demo/member/messaging/publisher/memory/DiscordDeliveryMemoryPublisher.java)

사가의 상태는 업무 응답을 받은 `SagaStep.process` 또는 `SagaStep.rollback`에서 바뀝니다. Integration은 발행 상태와 사가 상태를 함께 확인해 기여·승인·취소 요청을 선별합니다. Member는 견적 요청의 발행 완료와 회원 계산의 성공·실패를 각각 기록합니다. 메모리 큐의 수신 재시도는 명시적 일시 실패에서만 같은 봉투를 다시 넣습니다. [사가 계약](../infrastructure/saga/src/main/java/demo/saga/SagaStep.java) · [기여 발행 스케줄러](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/outbox/scheduler/contribution/IntegrationContributionOutboxScheduler.java) · [관측 발행 스케줄러](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/outbox/scheduler/observation/ObservationOutboxScheduler.java) · [수신 큐](../common/common-messaging/src/main/java/demo/common/messaging/MemoryMessageBus.java)

[메모리 실행 설정](../demo-runtime/memory-demo-runner/src/main/java/demo/DemoConfiguration.java#L42)이 업무별 Spring 빈을 연결하고, 실행기는 스케줄러를 순서대로 호출합니다. 각 컨텍스트의 검증기와 버스 및 저장 상태는 실행 단위로 생성됩니다. 각 저장소는 같은 종류의 준비된 메시지를 대기 순서대로 반환하며, 여러 종류를 담는 Outbox는 종류별로 조회합니다. 전송 성공은 메모리 전송 함수의 반환을 뜻합니다. 운영 브로커의 확인 응답, 주기 실행, Outbox 보존 기간과 정리 작업, 프로세스 간 내구성은 별도 운영 범위입니다.

## 업무별 Outbox 저장 단위

| 소유 업무 | 데모에서 저장하고 발행하는 단위 |
| --- | --- |
| Catalog | Product 재해석 요청 전용 Outbox |
| Product | Integration 통합 생성 요청·승인 응답은 하나의 저장소에서 두 `type`으로 읽습니다. Member 견적 응답은 전용 저장소와 스케줄러가 맡습니다. |
| Integration | 기여·취소는 하나의 기여 Outbox와 전송 계약을 사용하며 요청 상태로 구분합니다. 관측 Outbox는 승인 요청·생성 응답·공개 요청을 세 `type`으로 읽습니다. |
| Opportunity | Integration 기여 응답과 수익 공개 알림을 각각 저장합니다. 기여 응답의 재전달 조회에는 사가 ID와 기여 상태를 사용합니다. |
| Member | Product 견적 요청, Opportunity 확인 응답, 전달 의무를 별도로 저장합니다. Product 행에서는 견적 사가 상태와 발행 상태가 함께 유지됩니다. |

각 응용 진입점이 `@Transactional`로 저장 범위를 선언합니다. 다섯 서브컨테이너는 각자 자기 메모리 저장 상태에 연결된 관리자 빈과 적용할 응용 구현을 조립합니다. 실행부는 다섯 설정을 하나의 Spring 문맥에 등록합니다. [Integration 빈 설정](../integration-service/integration-container/src/main/java/demo/integration/container/IntegrationConfiguration.java) · [공통 Spring 트랜잭션 관리자](../infrastructure/transaction/src/main/java/demo/transaction/memory/MemoryTransactionManager.java)

각 저장 어댑터는 Outbox 자료를 자기 스냅샷으로 왕복합니다. 저장 메서드는 Spring이 시작한 쓰기 트랜잭션의 작업 상태만 변경합니다. 트랜잭션이 없거나 읽기 전용이면 저장을 거절합니다. 같은 관리자의 쓰기는 하나의 작업 상태를 공유합니다. 다른 스레드의 조회에는 확정 상태가 보이고 쓰기는 업무 영역별로 직렬화됩니다. JDBC 없이 메모리에서 `READ_COMMITTED`의 미확정 읽기 방지를 적용합니다. 쓰기가 성공하면 업무 상태와 Outbox 작업 상태를 함께 확정하고, 실패하면 작업 상태를 폐기합니다. 발행은 저장 확정 뒤에 수행하고, 전송 콜백은 Helper를 통해 원래 Outbox 행의 발행 상태를 별도 저장합니다. [메모리 저장 상태](../infrastructure/transaction/src/main/java/demo/transaction/memory/MemoryTransaction.java) · [Integration 빈의 실패 복원 검증](../integration-service/integration-container/src/test/java/demo/integration/container/IntegrationTransactionWiringTest.java)

운영 Product의 Catalog 해석 요청·수집 생성 응답과 Member의 구독 채널 등록 응답은 공개 범위에서 생략했습니다. 통합 생성 응답의 재요청은 입력을 먼저 확인하고 보관한 응답을 동일 ID로 다시 대기시킵니다. 운영은 완료 행을 찾아 즉시 재발행합니다. [데모 재요청 구현](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationMessageListenerImpl.java) · [운영 재요청 구현](https://github.com/takeny1998/shoes-reselling-system/blob/a49bc682c46ff678a1160fac9c7c9ff466ff04ad/integration-service/integration-domain/integration-application-service/src/main/java/kr/system/reselling/shoes/service/integration/domain/IntegrationMessageListenerImpl.java#L39-L47)

## 재현할 수 있는 반례

| 명제 | 검증 코드 |
| --- | --- |
| 구매 시장만 적용한 상태에서는 수익이 보이지 않고, 두 시장 공개 후 회원별 적격과 기준 미달이 나뉩니다. | [DemoFlowAcceptanceTest](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L71) |
| 새 관측이 도착한 뒤 과거 관측 ID와 일치하지 않는 Revision으로 승인을 요청하면 두 불일치가 실패 사유에 남고 공개 전에 보상합니다. | [DemoFlowAcceptanceTest](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L124) |
| 바인딩 이전은 동일 관측의 Revision을 높여 새 회차를 만들고, 통합 생성 요청 재전달은 처음의 완료 응답을 다시 보냅니다. | [이전 후 재해석](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L281) · [완료 응답 재전달](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L256) |
| 최신 상태를 보호하고 유효한 이력은 복원하며, 두 회차를 연속 취소해도 선행 기여가 되살아나지 않습니다. | [ContributionDomainServiceTest](../opportunity-service/opportunity-domain/opportunity-domain-core/src/test/java/demo/opportunity/domain/ContributionDomainServiceTest.java#L53) |
| 공개 저장 중 오류가 나면 공개 시각, 수익, 알림 후보가 모두 이전 상태로 남습니다. | [OpportunityReleaseApplicationTest](../opportunity-service/opportunity-data-access/src/test/java/demo/opportunity/dataaccess/OpportunityReleaseApplicationTest.java#L69) |
| Publisher가 콜백을 호출할 때까지 Outbox는 `STARTED`이며, 이전 사가 상태에 속한 기여 요청은 발행되지 않습니다. | [콜백 지연 검증](../product-service/product-messaging/src/test/java/demo/product/messaging/ProductOutboxSchedulerTest.java) · [사가 발행 적격 검증](../integration-service/integration-domain/integration-application-service/src/test/java/demo/integration/application/IntegrationSagaTest.java) |
| 한 회원의 계산 또는 전달 실패에도 다른 회원의 결과가 유지됩니다. | [계산 실패 격리](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L220) · [전달 실패 격리](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L188) |
| 기여는 시장 적용에 들어올 때도 결과 상태가 비어 있으며, 오래된 기여는 시장 반영 없이 실패합니다. | [기여 전이 경계](../opportunity-service/opportunity-domain/opportunity-domain-core/src/test/java/demo/opportunity/domain/ContributionDomainServiceTest.java#L151) |
| 잘못된 견적 상태와 실패 사유는 알림 ID와 상태를 쓰기 전에 거절됩니다. | [알림 초기화 경계](../member-service/member-domain/member-domain-core/src/test/java/demo/member/domain/NotificationDomainServiceTest.java#L59) |
| 실행별 저장 상태는 분리되고, 한 실행을 닫아도 다른 문맥은 활성 상태를 유지합니다. | [Spring 실행 수명](../demo-runtime/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java#L53) |

## 로컬 검증 기록

코드 커밋 `83205037382861770a2052997ae34b25f852f4e3`에서 Java 21.0.12와 Maven 3.9.11로 전체 Maven 빌드와 기존 실행물의 정상·실패 모드를 검증했습니다. 로컬 Maven 저장소를 지정하고 오프라인 캐시로 `clean install`을 실행했습니다.

- 32개 Reactor 모듈, 테스트 57건, 실패 0건, 오류 0건, 건너뜀 0건.
- 실행부 검증 8건은 기존 종단 간 6건과 Product 승인 취소 수신 및 Spring 실행 수명 검증을 포함합니다.
- 정상 실행에서 공개 차액 50,000원, 회원 A 55,000원과 전달 적격, 회원 B 50,000원과 기준 미달, 모의 전달 1건을 확인했습니다.
- 실패 실행에서는 기여 취소, 견적 근거 부재, 가격 입력 거절을 각각 확인했습니다.
