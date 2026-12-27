# 신발 리셀 시스템 · 공개 Java 데모

구매가 10만 원, 판매가 15만 원인 신발이 있습니다. **두 가격은 정말 같은 사이즈의 가격일까요?** 같은 사이즈라면 **누구에게 수익 기회를 알려야 할까요?**

첫 질문의 답은 시장에서 읽은 가격과 상품 식별에 달려 있습니다. 두 번째 답은 회원의 구매 조건과 알림 설정에 따라 달라집니다. 같은 가격을 두고 판단이 달라지는 과정을 두 개의 독립된 Java 예제로 나눴습니다.

## [가격비교 · 늦은 취소 처리](price-comparison/README.md)

사이즈를 260에서 265로 고친 뒤 260에 대한 승인 요청이 도착합니다. 원래 가격을 다시 수집하지 않고도 265의 가격을 유지할 수 있을까요? [지연 승인 시험](price-comparison/demo/src/test/java/demo/DemoRuntimeTest.java)에서 실제로 전달 순서를 바꿔 봅니다.

## [개인화 · 계산할 회원 고르기](personalized-profit/README.md)

회원 세 명 중 두 명의 견적만 계산하고 한 명에게 알립니다. 구독 여부는 계산 전에 알 수 있지만, 최소 수익을 충족하는지는 할인을 적용한 뒤에 알 수 있습니다.

## 설계와 코드를 함께 읽으려면

포트폴리오 6~7쪽의 비동기 가격비교는 첫 번째 예제에서, 8쪽의 개인화는 두 번째 예제에서 확인할 수 있습니다. 9쪽의 모듈 경계는 [차액 조회가 저장소까지 이어지는 경로](price-comparison/README.md#코드에서-문제를-좁혀-가는-순서)를 따라가 보세요.

두 예제는 각각의 디렉터리에서 JDK 21과 Maven으로 실행합니다. 첫 예제를 실행하지 않아도 두 번째를 실행할 수 있습니다. 저장소 루트의 Maven 명령은 아래 통합 예제를 대상으로 합니다.

---

<details>
<summary>이전 통합 예제 보기 · 다섯 업무 영역과 회원 두 명</summary>

여러 시장에서 확보한 가격을 비교해 거래 기회를 공개하고, 회원마다 달라지는 구매 조건을 반영해 전달 여부를 결정하는 시스템입니다. 이 데모는 신발 리셀 시스템의 설계 판단을 **가상 상품 한 개, 구매·판매 시장 두 곳, 회원 두 명**으로 실행합니다.

## 1. 프로젝트 개요

구매시장과 판매시장의 데이터는 서로 다른 시각에 도착합니다. 동일 상품을 가리키는 식별 기준도 나중에 바뀔 수 있습니다. 시장 반영과 수익 공개 사이에 관측이나 해석이 바뀌면, 이미 반영한 상태를 조건에 따라 복원해야 합니다. 한 번 공개한 수익의 회원별 계산과 전달은 별도 작업으로 이어집니다.

메모리 실행기는 Java 21 단일 프로세스에서 다섯 업무의 Spring 빈을 시작합니다. 빈으로 등록한 입력 포트, 도메인 서비스, 저장소, Outbox 및 수신·발행 어댑터가 시나리오를 처리합니다. 실제 상품·사이즈 매칭, 쿠폰·적립·결제 정책, 외부 수집, 운영 DB·브로커, 인증·인가와 Discord 전송은 공개 범위에서 제외했습니다.

## 2. 실행 방법

JDK 21의 최신 패치 버전이 필요합니다. 저장소에 포함된 Maven Wrapper를 사용합니다. 첫 빌드에는 Maven과 의존성을 내려받을 네트워크 연결이 필요합니다.

```sh
git clone https://github.com/takeny1998/shoe-price-comparison-system-demo.git
cd shoe-price-comparison-system-demo
java -version
./mvnw -B -ntp clean install
java -jar infrastructure/memory-demo-runner/target/memory-demo-runner-1.0.0-SNAPSHOT.jar
```

Windows에서는 Maven 명령을 `mvnw.cmd -B -ntp clean install`로 실행합니다. 소스에서 시작하려면 [DemoApplication](infrastructure/memory-demo-runner/src/main/java/demo/DemoApplication.java)의 `main`을 실행하면 됩니다.

정상 시나리오는 가상 구매가 100,000원과 판매가 150,000원을 한 시장씩 반영합니다. 회원 A의 등급 2 할인은 5,000원이며 최소 수익은 50,000원입니다. 회원 B는 등급 0이며 최소 수익은 60,000원입니다.

```text
구매 시장만 확정했을 때 공개 결과 0건
공개 차액 50000.00원
회원 A 55000.00원, 전달 적격
회원 B 50000.00원, 최소 기준 미달
모의 전달 완료 1건
```

실패 시나리오는 오래된 기여, 견적 근거 관측 부재, 기여 가격 입력 누락을 각각 실행합니다.

```sh
java -jar infrastructure/memory-demo-runner/target/memory-demo-runner-1.0.0-SNAPSHOT.jar --failure-demo
```

```text
업무 실패 - 기여 실패 (CANCELLED): 현재 시장 상태보다 오래된 기여입니다.
업무 실패 - 회원 견적 실패 (FAILED): 견적 근거가 되는 관측을 찾을 수 없습니다.
입력 거절: 매도 가격이나 매수 가격이 필요합니다.
```

## 3. 핵심 문제 해결 · PublicationSaga

### 관측과 해석의 수명주기 분리

각 시장에서 확보한 가격과 관측 시각을 독립적인 `Observation`으로 저장합니다. 식별 기준이 바뀌면 관측의 ID·가격·시각은 보존하고, 해석의 `Revision`을 높여 새 통합 회차를 만듭니다. 최초 해석은 합성 시나리오가 요청합니다. 기존 바인딩을 다른 Catalog 항목으로 이전하면 영향을 받는 관측의 재해석 발행 의무가 자동으로 기록됩니다.

### 시장 상태 반영과 수익 공개 분리

| 단계 | 현재 데모에서 확인할 동작 |
| --- | --- |
| 기여 · Contribution | ID와 시각을 먼저 초기화합니다. 기존 시장보다 오래된 기여에는 실패 이벤트를 반환합니다. 통과한 기여만 이전 상태를 기록하고 시장에 적용한 뒤 완료 상태로 바꿉니다. |
| 승인 · Approval | Product가 현재 `ObservationId`와 `Revision`을 함께 확인합니다. 불일치하면 Integration이 보상을 요청합니다. 최신 회차의 상태를 보존하고, 이미 취소된 선행 기여는 복원하지 않습니다. |
| 공개 · Release | 승인된 회차의 영향을 받는 상품에서 현재 유효한 구매·판매 가격을 비교합니다. 공개 수익·알림 Outbox·회차의 공개 시각을 한 메모리 트랜잭션에서 확정합니다. |
| 회원별 계산과 전달 | Member가 회원별 견적을 요청하고, Product가 등급별 합성 할인으로 계산합니다. Member가 최소 수익에 도달한 회원의 전달 의무만 기록합니다. |

공개 확정이 PublicationSaga의 전환점입니다. 이후 기여 취소는 거절되며, 모의 전달이 실패하면 해당 회원의 전달 의무를 유지해 다시 시도할 수 있습니다. 공개 수익 조회는 읽기 포트에서 확정된 결과를 읽습니다. [호출 순서, 보상 조건과 검증 코드](docs/PUBLICATION_SAGA.md)

## 4. 코드 읽는 순서

[메모리 실행기](infrastructure/memory-demo-runner/src/main/java/demo/DemoConfiguration.java)는 다섯 업무 컨테이너의 설정을 한 JVM에서 시작하고 실행을 마치면 닫습니다. 각 컨테이너는 자기 업무의 포트·매퍼·저장 어댑터·수신기·발행기를 빈으로 등록합니다. Maven은 각 업무 영역과 도메인을 집계 모듈로 구성하고, 메모리 실행기는 인프라 아래에서 빌드합니다.

| 업무 영역 | 컨테이너 조립 | 읽기 시작점 |
| --- | --- | --- |
| Catalog · 상품 식별권 | [CatalogConfiguration](catalog-service/catalog-container/src/main/java/demo/catalog/container/CatalogConfiguration.java) | [CatalogApplicationServiceImpl](catalog-service/catalog-domain/catalog-application-service/src/main/java/demo/catalog/application/CatalogApplicationServiceImpl.java) |
| Product · 독립 관측, 승인, 견적 | [ProductConfiguration](product-service/product-container/src/main/java/demo/product/container/ProductConfiguration.java) | [ProductApplicationServiceImpl](product-service/product-domain/product-application-service/src/main/java/demo/product/application/ProductApplicationServiceImpl.java) · [ProductDomainServiceImpl](product-service/product-domain/product-domain-core/src/main/java/demo/product/domain/ProductDomainServiceImpl.java) |
| Integration · 회차와 두 사가 | [IntegrationConfiguration](integration-service/integration-container/src/main/java/demo/integration/container/IntegrationConfiguration.java) | [IntegrationMessageListenerImpl](integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationMessageListenerImpl.java) · [기여 사가](integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationContributionSaga.java) · [승인 사가](integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/IntegrationApprovalSaga.java) |
| Opportunity · 반영, 취소, 공개 조회 | [OpportunityConfiguration](opportunity-service/opportunity-container/src/main/java/demo/opportunity/container/OpportunityConfiguration.java) | [ContributionMessageListenerImpl](opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ContributionMessageListenerImpl.java) · [ProfitApplicationService](opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/ProfitApplicationService.java) |
| Member · 회원별 계산, 적격 판단, 전달 | [MemberConfiguration](member-service/member-container/src/main/java/demo/member/container/MemberConfiguration.java) | [MemberProfitCalculationSaga](member-service/member-domain/member-application-service/src/main/java/demo/member/application/saga/MemberProfitCalculationSaga.java) · [DiscordDeliveryOutboxScheduler](member-service/member-domain/member-application-service/src/main/java/demo/member/application/outbox/scheduler/delivery/DiscordDeliveryOutboxScheduler.java) |

## 5. 검증

전체 Maven 빌드는 생산 코드의 모듈 간 null 계약과 JUnit 검증을 실행합니다. [종단 간 테스트](infrastructure/memory-demo-runner/src/test/java/demo/DemoFlowAcceptanceTest.java)는 정상 공개와 회원별 계산, 바인딩 이전과 관측 재해석, 승인 실패와 보상, 동일 완료 응답의 재발행, 회원별 계산·전달 실패 격리를 실제 Spring 컨텍스트에서 검증합니다. 실행 수명 테스트는 두 컨텍스트의 저장·메시지 격리와 종료를 확인합니다. Product 승인 취소·응답 재발행은 Product 컨테이너에서, Integration 승인·보상 및 Opportunity 공개의 저장 실패는 각각의 컨테이너에서 검증합니다. [검증 경계와 테스트](docs/PUBLICATION_SAGA.md#재현할-수-있는-반례)

데모의 수익과 실패 사례는 합성 입력으로 재현합니다. 운영에서 사용한 처리량, 잠금 경합, 실제 배포와 실수익은 이 저장소의 검증 범위 밖입니다. [공개 데모 검증 워크플로](.github/workflows/verify.yml)

</details>
