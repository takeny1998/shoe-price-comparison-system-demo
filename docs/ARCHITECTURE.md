# 아키텍처

| 업무 영역 | 상태 소유자 | 업무 판단 | 외부 협력 |
| --- | --- | --- | --- |
| Catalog | `CatalogEntry`, `CatalogBinding` | 등록 대상, 바인딩 중복과 이전 | Product 해석 |
| Product | `Product`, `Observation`, `IntegrationApproval` | 최신 관측 선별, 해석 변경, 관측 ID와 Revision 승인, 합성 견적 | Catalog, Integration, Member |
| Integration | `Integration`, `IntegrationLine` | 통합 회차와 업무 상태 전이 | Product, Opportunity |
| Opportunity | `Contribution`, `Opportunity`, `OpportunityHistory`, `Profit` | 지연 기여 거절, 조건부 복원, 유효 시장 재평가 | Integration, Member |
| Member | `Member`, `Notification`, `NotificationSettings` | 구독과 최소 수익 기준, 모의 전달 대상 적격성 | Product, 모의 전달 |

업무 영역마다 `domain-core`, `application-service`, `data-access`, `messaging`을 Maven 모듈로 분리합니다. 도메인은 공통 값 타입에 의존합니다. 응용 계층은 자기 업무 영역의 도메인과 출력 포트를 사용합니다. 데이터 어댑터가 전체 상태를 메모리 스냅샷으로 쓰고 복원합니다. 메시지 어댑터가 전송 자료와 입력 계약 사이를 변환합니다. 조립은 `DemoConfiguration.assemble`에서 수행합니다. [루트 Maven 구성](../pom.xml), [실행 조립](../demo-container/src/main/java/demo/DemoConfiguration.java)

- Catalog의 `CatalogApplicationServiceImpl.registerEntry`가 요청을 검증하고 `CatalogEntry.registrationTarget`과 `CatalogEntryDataMapper.toCatalogEntry`에 위임합니다. 도메인은 새 항목·바인딩만 초기화합니다. `transferBindings`에서는 기존 바인딩 ID를 유지하며, 응용이 해당 ID에 연결된 관측의 재해석 의무를 소유권 변경과 함께 저장합니다. [Catalog 도메인](../catalog-service/catalog-domain/catalog-domain-core/src/main/java/demo/catalog/domain/CatalogDomainServiceImpl.java)
- Product 입력은 `ProductApplicationService`와 `ProductMessageListener`를 사용합니다. 관측 수용은 `ProductDomainServiceImpl.acceptCollection`, 해석 변경은 `ResolutionMessageListenerImpl`과 `Observation.updateCatalogEntry`, 승인은 `ProductApprovalRequestHelper`를 거칩니다. [Product 도메인](../product-service/product-domain/product-domain-core/src/main/java/demo/product/domain/ProductDomainServiceImpl.java)
- Integration은 `IntegrationDataMapper.toIntegration`에서 회차·행의 생성 자료를 조립합니다. 도메인은 회차와 자식의 식별자를 확립하고 `IntegrationCreatedEvent`를 반환합니다. `IntegrationContributionSaga`와 `IntegrationApprovalSaga`는 같은 상관 ID를 사용하면서 각자의 상태를 저장합니다. [기여 Saga](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationContributionSaga.java), [승인 Saga](../integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationApprovalSaga.java)
- Opportunity 명령은 `OpportunityMessageListener`로 들어갑니다. 취소 시 `ContributionMessageListenerImpl`이 기존 저장 포트에서 선행 기여 상태를 읽고 `ContributionDomainServiceImpl`에 전달합니다. 도메인이 복원·비활성화를 결정합니다. 응용 리스너가 취소된 기여, 시장 상태, 응답 의무를 각 저장 포트로 전달하고 한 메모리 트랜잭션에서 확정합니다. 조회는 `ProfitQueryHandler`와 `ProfitApplicationService`를 거쳐 공개 확정에 사용한 동일 메모리 상태를 읽습니다. [Opportunity 수신](../opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ContributionMessageListenerImpl.java), [메모리 저장](../opportunity-service/opportunity-data-access/src/main/java/demo/opportunity/dataaccess/MemoryOpportunityStore.java)
- Member의 알림 후보는 큐에서 회원별로 분배됩니다. `MemberProfitCalculationSaga`가 견적 응답과 최초 요청을 연결하고, 도메인이 적격으로 판단한 경우 전달 의무를 저장합니다. [회원별 라우팅](../member-service/member-messaging/src/main/java/demo/member/messaging/MemberNotificationMessageAdapter.java), [알림 도메인](../member-service/member-domain/member-domain-core/src/main/java/demo/member/domain/NotificationDomainServiceImpl.java)

`MemoryMessageBus.enqueue`는 메시지를 보관합니다. `dispatchNext`가 별도 단계에서 어댑터를 호출하며, 명시적으로 일시 실패로 분류한 수신 메시지만 같은 ID로 재투입합니다. 입력 거절, 도메인 거절과 미분류 오류는 큐의 진단 기록에 남습니다. [메모리 메시지 큐](../common/common-messaging/src/main/java/demo/common/messaging/MemoryMessageBus.java)

`DemoConfiguration`은 각 발행 어댑터에 큐를 연결합니다. Catalog와 Product 발행 어댑터가 대기 기록을 전송하고, 전송 성공 뒤 완료를 표시합니다. Product 응용 처리는 중복 요청에서 기존 응답을 조회해 같은 식별자로 다시 대기열에 넣습니다. 메모리 어댑터는 응용 자료를 보관하고, 메시징 어댑터가 전송 자료로 변환합니다. [Product 발행 어댑터](../product-service/product-messaging/src/main/java/demo/product/messaging/ProductOutboundAdapter.java), [Product 저장 및 발행 기록](../product-service/product-data-access/src/main/java/demo/product/dataaccess/MemoryProductAccess.java)

`ProductMessageListenerImpl`은 해석 요청을 내부 응용 처리자 `ResolutionMessageListenerImpl`에 위임합니다. 첫 해석은 합성 실행의 요청에서 시작하고, 이후 바인딩 이전은 Catalog 응용 서비스가 연결된 관측의 재해석을 요청합니다. [합성 실행](../demo-container/src/main/java/demo/DemoRuntime.java)

응용이 트랜잭션의 시작과 종료를 정하고 Repository와 Outbox를 각각 호출합니다. Catalog의 이전과 해석 참조 기록, Product의 수집·재해석·승인·견적, Integration의 생성과 두 사가, Opportunity의 기여·보상·공개, Member의 견적 시작과 알림 평가는 각자의 메모리 트랜잭션에서 처리합니다. 발행 어댑터는 확정된 대기 항목을 읽어 전송한 뒤 완료를 표시합니다.
