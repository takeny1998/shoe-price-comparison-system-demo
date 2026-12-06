# SRS 공개 데모

Java 21로 가상 시장 두 곳의 가격 관측부터 공개 수익 조회, 회원별 견적과 모의 전달까지 실행합니다. 운영 SRS에서 선택한 식별권, 독립 관측, 비동기 승인, 조건부 보상, 수익 공개의 책임 경계를 따라갈 수 있습니다. [원본 메서드와 보정 근거](docs/SOURCE_ALIGNMENT.md)

빌드에는 OpenJDK 21.0.8 이상인 Java 21을 사용합니다. Maven은 생산 코드의 모듈 간 null 계약을 검사합니다. [모듈 간 null 계약](docs/NULL_CONTRACTS.md)

```sh
./mvnw -B -ntp install
java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar
```

구매 시장의 관측 가격은 100,000원이고 판매 시장의 관측 가격은 150,000원입니다. 두 시장을 각각 반영한 뒤 공개 차액 50,000원을 조회합니다. 등급 2인 회원 A의 개인화 차액은 55,000원으로 전달 기준을 충족합니다. 등급 0인 회원 B의 개인화 차액은 50,000원으로 회원이 설정한 최소 기준에 미달합니다.

| 업무 영역 | 시작할 코드 |
| --- | --- |
| Catalog 식별권, 중복 바인딩과 이전 | [CatalogApplicationServiceImpl](catalog-service/catalog-domain/catalog-application-service/src/main/java/demo/catalog/application/CatalogApplicationServiceImpl.java) |
| Product 관측, 해석 변경, 승인과 견적 | [ProductApplicationServiceImpl](product-service/product-domain/product-application-service/src/main/java/demo/product/application/ProductApplicationServiceImpl.java), [ProductMessageListenerImpl](product-service/product-domain/product-application-service/src/main/java/demo/product/application/ProductMessageListenerImpl.java) |
| Integration 회차와 두 Saga | [IntegrationMessageListenerImpl](integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationMessageListenerImpl.java) |
| Opportunity 기여·보상·공개 및 공개 Profit 조회 | [ContributionMessageListenerImpl](opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ContributionMessageListenerImpl.java), [ProfitApplicationService](opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ProfitApplicationService.java) |
| Member 견적 응답, 적격 판단과 전달 의무 | [MemberProfitCalculationSaga](member-service/member-domain/member-application-service/src/main/java/demo/member/application/MemberProfitCalculationSaga.java) |

실행은 양수 관측 가격과 단일 JVM의 메모리 저장소·모의 큐를 사용합니다. 첫 해석은 합성 시나리오가 요청합니다. Catalog 이전은 해당 바인딩을 사용한 관측의 재해석 발행 의무를 기록합니다. 통합 생성 요청을 같은 흐름으로 다시 받으면 생성 완료 응답을 같은 식별자로 발행합니다. 연속 취소 시 현재 회차의 소유권과 선행 회차의 복원 적격성을 각각 확인합니다. 두 회차가 모두 취소되면 해당 시장 상태는 비활성입니다. [아키텍처](docs/ARCHITECTURE.md), [데이터 생명주기](docs/DATA_LIFECYCLE.md), [설계 판단과 한계](docs/DECISIONS_AND_LIMITATIONS.md), [검증 기록](docs/VERIFICATION.md)

`java -jar demo-container/target/demo-container-1.0.0-SNAPSHOT.jar --failure-demo`를 실행하면 저장된 업무 실패 사유와 입력 거절을 확인할 수 있습니다. [실패 처리와 전파](docs/FAILURE_HANDLING.md)
