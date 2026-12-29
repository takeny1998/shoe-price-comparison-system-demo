# 신발 가격비교 데모

판매가를 수집할 때마다 구매 시장의 API 응답을 기다리던 구조를 바꿨습니다. **시장별로 가격을 따로 갱신하고 유효한 가격을 재사용합니다.**

[가격비교](price-comparison/README.md)는 같은 신발·사이즈의 차액을, [개인화](personalized-profit/README.md)는 할인 적용 후 수익과 알림 대상을 결정합니다. 두 예제는 독립적으로 실행됩니다.

## 실행

JDK 21과 첫 빌드 시 인터넷 연결이 필요합니다. 저장소 루트에서 실행합니다.

```sh
java Demo.java
```

260 사이즈 판매가 15만 원을 한 번 수집합니다. 구매가가 10만 원에서 12만 원으로 바뀌면 같은 판매가로 계산한 차액 **5만 원과 3만 원**이 이력에 남습니다. 메뉴에서 Enter를 두 번 누르면 새 구매가가 16만 원이 되어 기존 5만 원만 남습니다.

[실행 기록](docs/replay.md#구매가-변경과-차액-이력) · [비교 대상 선택](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L34) · [두 차액의 판매가 ID가 같은지 검증](price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L331)

<picture>
  <source media="(max-width: 800px)" srcset="docs/market-arrival-compact.svg">
  <img alt="구매가나 판매가 한 건을 수집하고 식별한 뒤 변경을 확정합니다. 별도 비교에서 판매가가 구매가보다 높은 유효한 쌍만 저장합니다." src="docs/market-arrival.svg">
</picture>

[가격 갱신 흐름 확대](docs/market-arrival.svg)

## 설계별 실행과 검증

`java Demo.java 1`처럼 번호를 지정하면 해당 시나리오부터 실행합니다. 각 실행은 새 데이터로 시작합니다. 10번은 같은 두 가격을 각 예제에 따로 입력합니다.

|설계|메뉴|구현과 시험|
|---|---|---|
|독립 수집|5 · 8 · 6|[유효기간 검사](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L35) · [판매가가 먼저 도착한 경우](price-comparison/demo/src/test/java/demo/DemoRuntimeTest.java#L156)|
|승인 순서 역전과 조건부 보상|[2 · 1](price-comparison/README.md) · 3|[취소 대상이 현재 가격일 때만 복원](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L90) · [유지와 복원 비교](price-comparison/demo/src/test/java/demo/DemoRuntimeTest.java#L129)|
|공통 차액과 개인화 수익|7 · 10|[알림 대상 결정](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/Quote.java#L13) · [회원별 롤백](personalized-profit/notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L126) · [최소 수익 경계값](personalized-profit/demo/src/test/java/demo/personal/demo/DemoApplicationTest.java#L25)|
|조회 경로 추적|4 · 12|[상품·사이즈별 조회 조건](price-comparison/market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ComparisonJpaRepository.java#L13) · [정정 전후 이력 분리](price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L418)|

[구매시장 추가(2·9번)](price-comparison/README.md#구매시장-추가) · [현재 가격과 차액 이력(2·11번)](price-comparison/README.md#현재-가격과-차액-이력) · [회원별 계산 결과](docs/replay.md#같은-가격으로-회원별-수익-비교)

합성 가격과 메모리 저장소를 사용합니다. 외부 API 호출, 실제 알림 발송, 운영 데이터베이스 성능 측정은 포함하지 않습니다.

## 테스트

두 프로젝트를 함께 검증하려면 루트에서 `./mvnw clean verify`를 실행합니다. Windows에서는 `.\mvnw.cmd clean verify`를 사용합니다. [자동 검증 절차](.github/workflows/verify.yml)에는 메뉴 입력과 오류 복구도 포함됩니다.
