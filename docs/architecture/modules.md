# 11개 Maven 모듈과 실제 의존 경계

대안 6개는 Domain과 Application의 독립 컴파일을 불가능하게 합니다. 기존 8개는 `Integration`만 물리 분리하고 다른 네 업무는 한 POM에 혼재합니다. **11개를 채택**하여 다섯 업무의 Domain/Application을 물리 분리하고, 모든 구체 구현은 단일 `demo-runner`에서 조립합니다.

| 업무 | Domain 소유 | Application 소유 |
| --- | --- | --- |
| Catalog | `catalog-domain` | `catalog-application` → `catalog-domain` |
| Product | `product-domain` | `product-application` → `product-domain` |
| Integration | `integration-domain` | `integration-application` → `integration-domain` |
| Opportunity | `opportunity-domain` | `opportunity-application` → `opportunity-domain` |
| Member | `member-domain` | `member-application` → `member-domain` |
| 실행 대역 | 없음 | `demo-runner` → 다섯 업무의 Domain/Application |

`integration-application`은 다른 네 업무의 도메인/응용 클래스나 DTO를 컴파일 의존하지 않습니다. 자체 단계 계약 `PublicationOutput`를 정의하고 `demo-runner`의 `PublicationLinks`가 Product/Catalog/Opportunity의 입력·출력으로 변환합니다.

실제 메모리 저장소는 `demo-runner`에만 존재하므로 DB·브로커 연동 구조와 운영 배포 환경을 재현했다고 주장하지 않습니다.
