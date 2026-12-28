# 신발 가격비교 데모

**구매가가 바뀔 때마다 판매가를 다시 수집해야 할까요?** 같은 신발과 사이즈라면 유효한 판매가 15만 원을 한 번만 받아도 됩니다. 구매가가 10만 원에서 12만 원으로 오르면 차액은 5만 원에서 3만 원으로 줄어듭니다.

[실행 결과](docs/replay.md) · [승인 거절과 복원](price-comparison/README.md) · [회원별 수익](personalized-profit/README.md) · [조회 구조](price-comparison/README.md#코드에서-문제를-좁혀-가는-순서)

**JDK 21**과 첫 빌드에 필요한 인터넷 연결을 준비하세요. 저장소를 내려받아 `Demo.java`가 있는 폴더에서 실행합니다. Maven은 포함된 래퍼가 설치합니다.

```sh
java Demo.java
```

<picture>
  <source media="(max-width: 600px)" srcset="docs/market-arrival-compact.svg">
  <img alt="구매가나 판매가 한 건을 수집하고 식별한 뒤 변경을 확정합니다. 별도 비교에서 판매가가 구매가보다 높은 유효한 쌍만 저장합니다." src="docs/market-arrival.svg">
</picture>

첫 실행은 **5번**입니다. 차액 5만 원을 확인한 뒤 **11번**을 고르세요. 첫 구매가는 Enter, 새 구매가는 `120000`, 판매가는 Enter로 입력하세요. [실행 기록](docs/replay.md#구매가-변경과-차액-이력) · [같은 판매가를 썼는지 확인하는 시험](price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L273)

[승인된 가격 한 건의 처리 흐름 확대](docs/market-arrival.svg) · [8번은 판매가 먼저, 6번은 구매가 만료](docs/replay.md#두-시장의-도착-순서)

## 직접 바꿔 보기

|메뉴|실험|확인할 코드|
|---|---|---|
|1 · 2 · 3|승인 순서를 바꾸면 취소 결과가 어떻게 달라질까?|[가격을 되돌리는 조건](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L90)|
|4 · 12|[260에서 265로 정정하기 전에 판매가가 도착하면?](docs/replay.md#사이즈-정정과-판매가-도착-순서)|[식별 변경](price-comparison/collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L46)|
|5 · 6 · 8|도착 순서와 유효기간 중 무엇이 결과를 바꿀까?|[비교할 가격 선택](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L22)|
|2 · 9|두 번째 구매가가 다른 시장에서 왔다면 첫 가격도 남을까?|[시장 구분과 차액](price-comparison/README.md#구매시장을-하나-더-연결하면)|
|7|회원 C의 구독을 켜면 누구의 계산이 추가될까?|[회원별 견적](personalized-profit/README.md)|
|10|공통 차액이 4만 5천 원인데 A는 왜 5만 원을 벌까?|[가격 입력](Demo.java#L44) · [할인 적용](personalized-profit/domain/src/main/java/demo/personal/domain/QuoteRequest.java#L10)|
|2 · 11|구매가가 판매가를 넘어도 왜 5만 원이 조회될까?|[현재 가격과 차액 이력](price-comparison/README.md#구매가가-올랐는데-왜-차액이-남을까)|

**10번**에서 두 번 Enter를 누르세요. 다시 10번을 고르고 판매가만 `154999`로 낮춰 보세요. 공통 차액은 여전히 양수인데 A의 알림이 사라집니다. [같은 두 가격으로 계산한 결과](docs/replay.md#같은-가격으로-회원별-수익-비교)

각 실험은 새 데이터로 시작합니다. 합성 가격과 메모리 저장소를 사용하며 실제 거래·발송이나 운영 성능 측정은 하지 않습니다.

[실행기](Demo.java)는 가격비교와 개인화를 처음 선택할 때 각각 빌드합니다. 실행이 막히면 `java -version`으로 버전을, 다운로드 오류가 나면 인터넷 연결을 확인한 뒤 같은 명령을 다시 실행하세요. [자동 검증 절차](.github/workflows/verify.yml)는 메뉴와 두 프로젝트를 각각 검사합니다. 루트의 `pom.xml`은 아래 이전 예제용입니다.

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
