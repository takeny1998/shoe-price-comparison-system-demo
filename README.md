# 신발 멀티마켓 가격 비교 데모

독립적으로 들어오는 시장 관측을 식별하고, 더 최신인 관측이나 식별 변경과 충돌한 회차를 취소합니다. 공개가 확정되면 같은 후보를 회원별로 평가하고 각각 전달합니다. 입력은 가상의 신발·시장·회원이며 값은 시나리오에 고정돼 있습니다.

## 실행

JDK 21과 Maven이 필요합니다. 첫 빌드에서는 Maven 의존성을 내려받습니다. 완성된 JAR는 JDK로 실행하며 계정과 외부 서비스 연결이 필요 없습니다.

```sh
mvn -B -ntp clean verify
java -jar demo-container/target/demo-container-1.0.0-standalone.jar --case publication
java -jar demo-container/target/demo-container-1.0.0-standalone.jar --case personalization
java -jar demo-container/target/demo-container-1.0.0-standalone.jar --case notification
java -jar demo-container/target/demo-container-1.0.0-standalone.jar --case all
```

각 시연은 새 메모리 상태에서 시작합니다. 결과나 단계의 상태가 예상과 다르면 프로세스가 실패합니다. [GitHub Actions](.github/workflows/verify.yml)도 Maven 빌드에서 생성한 JAR로 같은 명령을 실행합니다.

## 시장 관측에서 공개까지

1. **Catalog**가 외부 목록과 정규 상품·사이즈의 연결을 소유합니다. 같은 대상으로 재등록하면 기존 연결을 유지하고, 이미 연결된 목록을 다른 대상으로 등록하려는 요청은 거절합니다. 귀속을 바꾸려면 명시적으로 이전해야 합니다. [연결 규칙](catalog-service/catalog-domain/catalog-domain-core/src/main/java/demo/catalog/domain/CatalogBinding.java) · [충돌 테스트](catalog-service/catalog-domain/catalog-domain-core/src/test/java/demo/catalog/domain/CatalogBindingTest.java)
2. **Product**는 시장에서 받아 둔 관측 ID·가격·시각을 보존하고 현재 해석을 갱신합니다. 이미 받은 이벤트의 원본은 다시 들어와도 유지합니다. 시장 반영에 영향이 있는 해석 변경만 Revision을 올립니다. [관측과 승인](product-service/product-domain/product-domain-core/src/main/java/demo/product/domain/Observation.java) · [중복·현재성 테스트](product-service/product-domain/product-application-service/src/test/java/demo/product/application/ProductServiceTest.java)
3. **Integration**은 기여 응답을 받아 승인 요청을 넣습니다. 승인 응답은 공개 요청 또는 보상 요청으로 이어집니다. 단계와 회차를 함께 확인해 지연·중복 응답의 효과를 막습니다. [요청·응답 입력](integration-service/integration-domain/integration-application-service/src/main/java/demo/integration/application/PublicationService.java) · [순서·중복 테스트](integration-service/integration-domain/integration-application-service/src/test/java/demo/integration/application/PublicationServiceTest.java)
4. **Opportunity**는 목록별 현재 시장 상태를 관리합니다. 현재 상태의 소유 회차만 복구할 수 있고, 복구 대상이 이미 취소됐다면 그 이전의 취소되지 않은 회차를 찾습니다. 공개 시점에 관련 정규 상품·사이즈의 유효 BUY/SELL 조합을 모두 평가합니다. [기여·보상·공개](opportunity-service/opportunity-domain/opportunity-domain-core/src/main/java/demo/opportunity/domain/MarketBook.java) · [시장 상태 테스트](opportunity-service/opportunity-domain/opportunity-domain-core/src/test/java/demo/opportunity/domain/MarketBookTest.java)
5. **Member**는 공통 후보를 받아 회원 조건으로 Product에 가상 견적을 요청합니다. 견적을 받은 뒤 기준 미달·계산 실패·적격을 구별합니다. 적격이면 후보와 회원을 키로 전달 의무를 기록하고, 실패한 회원의 다음 전달 시도만 진행합니다. [회원 결정](member-service/member-domain/member-domain-core/src/main/java/demo/member/domain/MemberNotification.java) · [후보와 견적 응답](member-service/member-domain/member-application-service/src/main/java/demo/member/application/MemberService.java) · [자격·재시도 테스트](member-service/member-domain/member-domain-core/src/test/java/demo/member/domain/MemberNotificationTest.java)

첫 회차의 기여와 승인이 끝나도 공개 전에는 조회 결과가 비어 있습니다. 후속 회차를 진행하는 동안 조회는 마지막 공개 기록을 사용합니다. Opportunity는 기여 회차의 공개 완료 상태·공개 후보·발행 의무를 하나의 메모리 상태 교체로 확정합니다. Integration은 별도로 공개 응답을 받아 조정 회차를 완료합니다. 이후 공개 후보 전달이 실패하면 의무가 남습니다. 조회는 마지막 공개의 후보만 읽고, 양쪽 가격 중 하나라도 만료 시각에 도달했거나 연결 세대가 바뀌면 후보를 제외합니다. 원본과 과거 공개 이력은 보관합니다. 재연결된 목록의 가격을 다시 공개하려면 새 해석으로 회차를 진행합니다. [CQRS 조회](opportunity-service/opportunity-domain/opportunity-application-service/src/main/java/demo/opportunity/application/OpportunityQuery.java) · [모의 Outbox 확정](demo-container/src/main/java/demo/runner/MemoryOpportunityStore.java)

## 시연에서 보는 실패

| 실행 | 관찰할 입력과 결과 |
|---|---|
| `publication` S01 | BUY 129000과 SELL 135000에서 기여·승인 후 조회는 0건, 공개 후 합성 차이는 6000이고 발행 의무가 1건입니다. 별도의 전체 시장 평가에서는 유효한 네 조합이 나옵니다. |
| `publication` S02 | 미식별 관측에 연결을 추가하면 원본이 유지되고 해석 Revision이 바뀝니다. 같은 해석을 반복하면 Revision이 유지됩니다. |
| `publication` S03 | 오래된 관측 ID와 같은 ID의 오래된 Revision을 각각 거절합니다. B가 반영된 뒤 A와 B를 차례로 취소하면 A의 임시 가격이 부활하지 않습니다. |
| `publication` S04 | 이미 연결된 외부 목록을 다른 상품에 신규 등록하려 하면 충돌하고 처음 연결이 남습니다. |
| `publication` S05 | 확정에 실패한 회차의 공개 이력과 발행 의무는 0건이고, 공개 조회는 직전 결과인 0건을 유지합니다. 재시도 후 전달 실패에서는 공개가 남으며 재전달해도 의무가 늘지 않습니다. |
| `publication` S06 | 고정 시계에서 만료 직전·경계·이후를 조회합니다. 원본은 보존되며 재식별하고 이전 상품으로 돌아와도 옛 연결 세대의 후보는 노출되지 않습니다. |
| `personalization` | 공통 후보가 유지됩니다. 기준 4000에 A의 견적 7000은 적격, B의 견적 2000은 정상 미발송, C의 견적 부재는 계산 실패입니다. |
| `notification` | A와 B 모두 적격입니다. A의 첫 전달 실패 중 B는 성공하고, 재시도 결과 송신 기록은 A1·B1·A2입니다. |

[실제 시연과 상태 단언](demo-container/src/main/java/demo/runner/DemoScenarios.java) · [큐와 업무 경계 자료 변환](demo-container/src/main/java/demo/runner/DemoRuntime.java)

## 선택한 경계와 비용

연쇄 시장 조회를 사용하면 먼저 조회한 시장이 다음 시장의 탐색 범위를 결정하고, 한 시장의 실패가 다른 시장의 관측까지 막습니다. 관측과 식별을 분리하면 한쪽 시장의 사실을 먼저 기록하고 새 기준으로 다시 해석할 수 있습니다. 그 결과 동시에 진행되는 회차의 현재성을 명시적으로 검사해야 합니다.

승인과 공개를 나누면 승인 전에 바뀐 관측을 거절할 수 있고, 공개 직전에는 한 시장의 변경분에 한정하지 않고 관련 시장 상태를 읽을 수 있습니다. 응답을 독립 단계로 두었기 때문에 단계 상태와 재전달 검문이 필요합니다. 회원 조건을 공통 공개에 적용하면 다른 회원에게 유효한 후보를 놓칠 수 있어, 공개 뒤에 견적과 전달을 회원별로 나눴습니다.

| Maven 하위 모듈 후보 | 다섯 업무 간 컴파일 차단 | 도메인에서 같은 업무 응용으로의 역의존 차단 | 비용 |
|---|---|---|---|
| 6개 | 가능 | 0개 업무 | 하위 POM 6개 |
| 8개 | 가능 | 분리한 두 업무 | 하위 POM 8개 |
| 11개 채택 | 가능 | 다섯 업무 모두 | 하위 POM 11개, 각 업무의 응용·도메인 소스를 따로 열어야 함 |

각 응용 모듈은 자기 도메인에만 의존합니다. 실행 모듈은 각 업무가 선언한 입력 포트를 호출하며, 읽기·저장·발행 출력은 그 업무가 선언한 포트로 나갑니다. 다른 업무의 자료형 변환과 대역을 연결하는 코드는 실행 모듈에 있습니다. 메모리 저장과 메시지 모의를 실행 모듈에 함께 배치해 외부 기술별 모듈 비용을 줄였습니다. [루트 POM](pom.xml) · [실행 모듈 의존성](demo-container/pom.xml)

## 검증 범위

데모의 차이 계산은 두 가상 가격의 차이이고 회원 견적은 입력 조건별 고정값입니다. 한 JVM에서 큐 단계 단절, 회차별 중복 효과 방지, 메모리 상태 교체, 만료와 독립 재시도를 관찰합니다. 프로세스 종료 뒤의 저장 내구성, 실제 브로커 전달, 데이터베이스 잠금 및 동시성, 운영 가격 정책과 성능은 검증 범위 밖입니다.

포트폴리오 3쪽의 독립 관측·식별, 4쪽의 회차 충돌·공개 경계, 5쪽의 개인화·실패 격리가 위 명령에 대응합니다. 6쪽 데이터베이스 조회 개선과 7쪽 클라우드 배포는 별도의 운영 사례입니다. 운영 수치와 도식은 각각의 원 자료에 보존합니다.
