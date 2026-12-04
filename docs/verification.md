# 공개 데모 검증 원장 — 2026-12-04

## 대상 및 환경

- 입력 기준: 기존 보정 ZIP SHA-256 `3af0290f382c2eda36479998f508ef440338189b1948a2a1efe8a64f101545bc`.
- 작업 내용: Product 해석 Revision, Integration 단계 큐·타 BC DTO 격리, Product 합성 견적/Member 자격 판단, 11개 모듈 및 세 시연.
- 환경: 로컬 컨테이너 OpenJDK 21.0.12.1; Maven 미설치. GitHub CI 로그와 동일하다고 주장하지 않음.

## 직접 실행 결과

| 검증 명제 | 방법 | 판정 |
| --- | --- | --- |
| 변경한 생산 Java 전체 | `javac -encoding UTF-8` | 통과 |
| 기존 테스트 11개·신규 고유 검증 4개 | JUnit 5 어노테이션과 동등 어설션을 임시 대역으로 컴파일하고 실제 테스트 메서드 호출 | **15/15 통과**. JUnit 런타임 실행 아님 |
| 공개 회차·개인화·알림 | `java -cp ... demo.shoes.runner.DemoCli --case ...` | 세 사례 정상 종료 |
| Maven 의존·JUnit 실제 실행 | `mvn -B -ntp clean verify` | **미검증**: Maven 실행기 부재 |
| 동일 Git HEAD GitHub Actions | `.github/workflows/demo-ci.yml` 정의만 확인 | **미검증**: 워크플로 실행 결과 없음 |
| 공개 안전성 | 공개 후보 전체 Git 이력·운영 소스 유사성·권리 검문 | **인수 전 별도 심사** |

`javac` 직접 컴파일과 임시 테스트 실행은 Maven·JUnit·GitHub Actions 검증의 대체가 아닙니다.

## 신규 고유 검증의 소유권

| 검증 | 유일한 보호 명제 | 기존 중복 여부 |
| --- | --- | --- |
| `ObservationInterpretationTest` | 해석이 동등하면 Revision 보존, 변경일 때만 증가 | 기존 `ObservationServiceTest`는 eventId/순번과 원본 보존만 검사 |
| `PublishedContractTest.rejectsStaleObservationAndStaleInterpretationIndependently` | 현재 관측 ID와 해석 Revision의 **서로 다른 거절 이유** | 기존 PublicationLifecycleTest는 현재 관측 ID와 Catalog 매핑 Revision만 검사 |
| `PublishedContractTest.delaysEverySagaStepAndIgnoresDuplicateOrStaleResponses` | 큐 처리 전 상태 불변, 단계별 중복 응답·지연 승인 보상 | 기존 PublicationLifecycleTest는 동기 연속 호출과 조건부 복원만 검사 |
| `PublishedContractTest.isolatesFailedQuoteFromNormalRejectionAndRecipientDelivery` | 적격/정상 미달/계산 실패의 상태 차이와 적격자만 의무 생성 | 기존 MemberDeliveryServiceTest는 이미 생성된 전달 작업의 수신자 격리만 검사 |

실제 Maven 테스트가 실행되고 통과해야 최종 코드 인수 검증을 종료할 수 있습니다.
