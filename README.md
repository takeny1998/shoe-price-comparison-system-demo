# 신발 가격비교 데모

**구매가가 바뀔 때마다 판매가를 다시 수집해야 할까요?**

같은 신발 260 사이즈의 판매가 **15만 원**을 한 번 수집합니다. 유효기간 안에 구매가만 바꾸면 이렇게 됩니다.

|첫 실행|구매가|차액|
|---|---:|---:|
|변경 전|10만 원|5만 원|
|변경 후|12만 원|3만 원|

[실행 기록](docs/replay.md#구매가-변경과-차액-이력) · [비교 조건](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L34) · [판매가 재사용 시험](price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L329)

**JDK 21**로 저장소 루트에서 실행하세요. 첫 빌드에는 인터넷 연결이 필요합니다.

```sh
java Demo.java
```

새 구매가를 **16만 원**으로 올리면 이전 차액도 사라질까요? 메뉴에서 **Enter**를 누르고 새 구매가에 `160000`을 입력해 [변경 전후 기록](price-comparison/README.md#구매가가-올랐는데-왜-차액이-남을까)을 비교하세요.

<picture>
  <source media="(max-width: 600px)" srcset="docs/market-arrival-compact.svg">
  <img alt="구매가나 판매가 한 건을 수집하고 식별한 뒤 변경을 확정합니다. 별도 비교에서 판매가가 구매가보다 높은 유효한 쌍만 저장합니다." src="docs/market-arrival.svg">
</picture>

[처리 흐름 확대](docs/market-arrival.svg) · [승인이 거절되면](price-comparison/README.md) · [260에 265의 차액이 섞인다면](price-comparison/README.md#코드에서-문제를-좁혀-가는-순서)

[같은 차액인데 왜 A에게만 알릴까?](personalized-profit/README.md) 회원별 계산만 보려면 `java Demo.java member`를 실행하세요.

## 직접 바꿔 보기

원하는 번호부터 시작할 수 있습니다. `java Demo.java 7`은 회원 설정을 바로 묻습니다.

|메뉴|실험|확인할 코드|
|---|---|---|
|1 · 2 · 3|승인 순서를 바꾸면 취소 결과가 어떻게 달라질까?|[가격을 되돌리는 조건](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L90)|
|4 · 12|[260에서 265로 정정하기 전에 판매가가 도착하면?](docs/replay.md#사이즈-정정과-판매가-도착-순서)|[식별 변경](price-comparison/collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L46)|
|5 · 6 · 8|도착 순서와 유효기간 중 무엇이 결과를 바꿀까?|[비교할 가격 선택](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L25)|
|2 · 9|두 번째 구매가가 다른 시장에서 왔다면 첫 가격도 남을까?|[시장 구분과 차액](price-comparison/README.md#구매시장을-하나-더-연결하면)|
|7|회원 C의 구독을 켜면 누구의 계산이 추가될까?|[회원별 견적](personalized-profit/README.md)|
|10|공통 차액이 4만 5천 원인데 A는 왜 5만 원을 벌까?|[가격 입력](Demo.java#L61) · [할인 적용](personalized-profit/domain/src/main/java/demo/personal/domain/QuoteRequest.java#L10)|
|2 · 11|구매가가 판매가를 넘어도 왜 5만 원이 조회될까?|[현재 가격과 차액 이력](price-comparison/README.md#구매가가-올랐는데-왜-차액이-남을까)|

**10번**에서 두 번 Enter를 누르세요. 다시 10번을 고르고 판매가만 `154999`로 낮춰 보세요. 공통 차액은 여전히 양수인데 A의 알림이 사라집니다. [같은 두 가격으로 계산한 결과](docs/replay.md#같은-가격으로-회원별-수익-비교)

각 실험은 새 데이터로 시작합니다. 합성 가격과 메모리 저장소를 사용하며 실제 거래·발송이나 운영 성능 측정은 하지 않습니다.

[실행기](Demo.java)는 가격비교와 개인화를 처음 선택할 때 각각 빌드합니다. 실행이 막히면 `java -version`으로 버전을, 다운로드 오류가 나면 인터넷 연결을 확인한 뒤 같은 명령을 다시 실행하세요.

## 두 프로젝트 검증하기

[가격비교](price-comparison/)는 어느 가격을 비교할지, [개인화](personalized-profit/)는 그 가격으로 누구에게 알릴지 결정합니다. 10번은 같은 두 금액을 각 프로젝트에 입력합니다. 한쪽의 저장소나 실행 결과에 다른 쪽이 의존하지 않습니다.

저장소 루트에서 `./mvnw clean verify`를 실행하면 [두 프로젝트](pom.xml)를 함께 검사합니다. Windows에서는 `.\mvnw.cmd clean verify`를 사용하세요. [자동 검증 절차](.github/workflows/verify.yml)는 메뉴 입력과 오류 복구도 확인합니다.
