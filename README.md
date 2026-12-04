# SRS 공개 데모 — 합성 데이터로 검증하는 업무 경계

> **비공개 검증 후보.** 운영 저장소의 소스·설정·사업 정책·실거래 자료를 사용하지 않습니다. 운영 동작을 재현하는 제품이 아니라 업무 상태 소유권과 실패 처리 판단을 보여주는 독립 Java 21 예제입니다. 공개 여부는 별도 검토 대상입니다.

## 해결하고자 한 문제

외부에서 도착한 관측 사실, 나중에 바뀔 수 있는 상품 식별, 여러 업무가 참가하는 공개 승인, 회원별 수신 자격, 알림 재시도는 서로 다른 책임입니다. 이를 하나의 동기 메서드나 전역 상태에 섞으면 오래된 회차가 최신 결과를 되살리거나, 한 회원의 실패가 다른 회원에게 영향을 줄 수 있습니다.

**배제한 대안:** 운영 코드를 단순 복사하거나 DB·메시징 브로커를 모두 설치하는 방식, 전역 Saga 프레임워크, 수익·쿠폰·적립 계산 공식의 재현. 이 데모에는 작은 메모리 저장소와 단계별 `ArrayDeque` 전달 대역만 있습니다.

## 실행

Java 21 및 Maven을 사용합니다.

```bash
mvn -B -ntp clean verify
java -jar demo-runner/target/demo-runner-1.0.0-demo.jar --case publication
java -jar demo-runner/target/demo-runner-1.0.0-demo.jar --case personalization
java -jar demo-runner/target/demo-runner-1.0.0-demo.jar --case notification
java -jar demo-runner/target/demo-runner-1.0.0-demo.jar --case all
```

`--case all`은 세 개의 독립 실행 사례입니다. 기존의 소규모 내부 사례 `S01`~`S07`은 `java -jar ... legacy-all` 또는 각각 `S01` 형태로 실행할 수 있습니다. Maven 및 JUnit의 실제 실행 여부는 [검증 원장](docs/verification.md)의 확인 상태와 분리합니다.

## 세 가지 독립 시연

| 실행 사례 | 실제로 보는 상태 | 소유 책임 | 범위의 한계 |
| --- | --- | --- | --- |
| `publication` | PENDING → CONTRIBUTED → APPROVED → RELEASED를 **각각의 큐 전달 단계**로 관찰. 구매 129,000원, 판매 135,000원의 **합성 차액 6,000원** | Product 원본/해석, Catalog 식별, Integration 회차, Opportunity 시장·Release | 실제 금융 수익 공식과 영속 트랜잭션 미재현 |
| `personalization` | 공통 후보 ID 보존, 회원 A `ELIGIBLE`, B `BELOW_THRESHOLD` 및 B의 미발송 | Product 합성 견적 포트, Member 자격 판단 | 실제 할인·적립·회원 데이터 미사용 |
| `notification` | A 전달 실패, B 전송 성공, A만 재시도; B 상태 불변 | Member 수신자별 전송 상태 | 실제 메시징 네트워크·송신 서비스 미사용 |

## 권위 경계와 주요 소스

1. **Catalog**: 시장별 목록과 정규 상품의 연결. [카탈로그 연결 상태](catalog-domain/src/main/java/demo/shoes/catalog/domain/ListingBinding.java)
2. **Product**: 원본 Observation 불변, 해석 Revision과 최신 관측의 별도 검증. [도메인 해석](product-domain/src/main/java/demo/shoes/product/domain/ObservationInterpretation.java), [승인 입력 포트](product-application/src/main/java/demo/shoes/product/application/port/ObservationInput.java)
3. **Integration**: 회차·단계 요청/응답 권위. [상태 기계](integration-domain/src/main/java/demo/shoes/integration/domain/PublicationJob.java), [응용 서비스](integration-application/src/main/java/demo/shoes/integration/application/PublicationService.java)
4. **Opportunity**: 최신 시장 상태, 조건부 보상, Release 시 전체 유효 BUY/SELL 비교. [응용 서비스](opportunity-application/src/main/java/demo/shoes/opportunity/application/OpportunityService.java)
5. **Member**: 적격·정상 미발송·견적 실패를 구분하고 적격 회원에게만 전송 의무 생성. [판단](member-domain/src/main/java/demo/shoes/member/domain/MemberEligibility.java), [전달](member-application/src/main/java/demo/shoes/member/application/MemberDeliveryService.java)

[실행 대역](demo-runner/src/main/java/demo/shoes/runner/ScenarioQueue.java)은 단계 요청을 보관하고 `runNext()` 호출마다 하나씩 수행합니다. [BC 변환 어댑터](demo-runner/src/main/java/demo/shoes/adapters/PublicationLinks.java)만 다른 업무의 입출력 자료형을 이해합니다. 총 **11개 Maven 모듈**은 5개 BC의 Domain/Application 분리와 단일 실행 모듈로 구성됩니다. 자세한 의존 방향은 [구조 설명](docs/architecture/modules.md)을 참조합니다.

## 관찰할 실패 조건

- 동일 이벤트는 처음 관측한 원본을 유지하며, 새 관측은 순번에 따라 현재 관측을 변경합니다.
- 재해석 결과가 동일하면 Revision을 유지하고, 통합에 영향을 주는 식별 변경에만 Revision을 증가시킵니다.
- 이전 관측 ID 또는 이전 해석 Revision은 각각 독립적으로 거절됩니다.
- 오래된 회차를 취소해도 최신 시장 상태를 복원하지 않습니다. Release 승인 전에는 공개되지 않습니다.
- 공통 후보 생성과 회원별 자격 판단을 분리합니다. 정상 기준 미달과 견적 실패를 동일하게 처리하지 않습니다.
- 전달 실패는 이미 확정된 공개 상태와 다른 수신자의 성공을 취소하지 않습니다.

## 검증 수준과 공개 범위

현재 검증 원장의 생산 코드 컴파일·임시 실행·영구 테스트 소스 검사와 GitHub Actions 결과는 서로 다른 증거입니다. 성공하지 않은 항목은 [검증 원장](docs/verification.md)에서 미검증으로 표시합니다.

포트폴리오 **3~5쪽**의 아키텍처 판단을 읽는 예제입니다. 포트폴리오 6~7쪽의 SQL 실행 계획, CPU, OCI 운영·배포 성능은 이 코드가 검증하지 않습니다. 본 저장소의 코드·Git 이력을 사용자 승인 없이 공개 전환하지 않습니다.
