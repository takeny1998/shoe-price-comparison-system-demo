# 신발 가격비교와 회원별 수익 알림

두 플랫폼에서 **같은 신발·사이즈**의 구매가와 판매가를 비교하고, 되팔 때 예상 수익이 회원의 기준을 충족하면 알려 줍니다.

[설치 없이 두 사례의 결과 보기](demo.ipynb) · [Jupyter에서 입력 바꾸기](#직접-실행) · [테스트 실행](docs/testing.md#대표-사례)

터미널에서는 저장소 루트에서 **JDK 21**로 실행합니다. 처음에는 Maven과 의존성을 내려받습니다.

```sh
java Demo.java cases
```

## 업무 목표와 설계 결정

|기존 방식의 한계|설계 결정|검증 코드|
|---|---|---|
|[가격비교](price-comparison/README.md) · 두 시장을 매번 조회하면 판매가를 기다리는 동안 구매가가 바뀝니다.|**수집과 비교를 분리**합니다. 구매가만 바뀌면 [활성 상태이고 만료 전인 판매가](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L38-L60)를 다시 씁니다.|[판매가 한 건으로 두 번 비교](demo/src/test/java/demo/NotebookTest.java#L22-L54)|
|[개인화](personalized-profit/README.md) · 모든 상품을 회원마다 계산하면 회원 수만큼 일이 늘어납니다.|**최대 할인으로 수익이 나는 상품만** 추립니다. 그중 [회원이 쓸 수 있는 할인](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java#L14-L20)으로 수익을 다시 계산합니다.|[5천 원 할인 유무에 따른 알림 차이](demo/src/test/java/demo/NotebookTest.java#L239-L276)|

가상 가격과 회원 두 명으로 시연합니다. 운영 환경의 처리량과 응답 시간은 측정하지 않습니다. [설계와 한계](docs/architecture.md)

## 전체 구조

```mermaid
flowchart LR
    B["구매 조건"] -->|"최대 할인 적용"| C["수집<br/>상품·사이즈 식별"]
    S["판매 시장"] --> C
    C -->|"가격 교체 요청"| R["교체<br/>반영과 승인 조율"]
    R -->|"반영·확정·취소"| M["시장<br/>저장한 가격 비교"]
    R -->|"최신 수집 확인"| C
    M -->|"양수 차액"| N["개인화<br/>회원별 수익 계산"]
    B -.->|"최신 기준가·할인 목록"| N
    U["회원 설정"] -->|"할인 한도·최소 수익"| N
    N -->|"조건 충족"| D["모의 전달"]
```

실선은 가격을 비교해 알림을 정하는 흐름입니다. 점선은 회원별 원가를 다시 계산할 때 읽는 구매 조건입니다.

## 두 사례 따라가기

### 1. 저장한 판매가를 언제까지 쓸 수 있는가

[노트북 1절](demo.ipynb#reuse)에서 판매가 15만 원을 저장합니다. 구매가가 12만 원에서 10만 원으로 바뀌면 **같은 판매가**로 차액 3만 원과 5만 원을 기록합니다. [판매가 변경 번호를 대조하는 시험](demo/src/test/java/demo/NotebookTest.java#L22-L54)

[시장에서 최신 가격을 조회](price-comparison/market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ItemJpaRepository.java#L22-L34)하고 [만료된 가격을 제외한 뒤 차액을 계산](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L38-L64)합니다. [만료 시각과 비교 시각이 같은 경우도 제외합니다](price-comparison/market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/ComparisonDomainServiceImplTest.java#L67-L96).

수집과 비교를 나누면 승인 대기 중에 새 가격이 들어올 수 있습니다. [수집](price-comparison/collection-service/README.md)은 이전 요청의 근거가 여전히 최신인지 확인하고, [교체](price-comparison/replacement-service/README.md)는 거절된 요청의 취소를 지시합니다. [시장](price-comparison/market-service/README.md)은 변경 번호가 같은 가격만 되돌려 후속 가격을 보호합니다. **취소 대상은 이전 가격의 반영입니다.** 반대쪽 판매가가 먼저 승인돼 [이미 기록한 차액은 남습니다](demo/src/test/java/demo/NotebookTest.java#L200-L237). 이때 견적에는 최신 구매가와 차액에 기록된 판매가를 씁니다.

[승인 거절 조건](price-comparison/collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L136-L141) · [후속 가격 보호](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L108-L131)

### 2. 같은 후보인데 왜 회원마다 알림이 다른가

[노트북 2절](demo.ipynb#members)에서 구매 기준가와 판매가가 모두 12만 원이면 할인 없이 접수할 후보는 없습니다. 최대 할인 1만 6천 원으로 후보가 생겨도 A의 할인 한도와 최소 수익은 각각 5천 원이고 B는 할인을 쓸 수 없습니다. [회원별 알림](personalized-profit/notification-service/README.md)은 기준가에서 A가 쓸 수 있는 할인 하나만 뺍니다. **5천 원 할인만 빼면** 후보 차액은 1만 6천 원 그대로지만 A의 수익은 5천 원에서 0원으로 떨어져 알림이 사라집니다.

판정을 한꺼번에 저장하면 한 회원의 실패로 모두 다시 처리해야 합니다. [견적 요청을 한 건씩 처리](personalized-profit/notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/outbox/QuoteRequestScheduler.java#L33-L45)합니다. [판정·전달 예약·견적 완료를 한 트랜잭션에 저장](personalized-profit/notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java#L69-L88)하므로 B의 예약만 실패하면 [B만 다시 평가합니다](demo/src/test/java/demo/NotebookTest.java#L56-L83). [재시도와 모의 전달 결과](demo.ipynb#split-result)

[후보 선별과 할인 선택](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java#L14-L20) · [회원별 수익 계산](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13-L32)

## 직접 실행

저장소를 복제하거나 ZIP을 풀고 `Demo.java`가 있는 폴더에서 시작합니다.

**Jupyter · JDK 21과 uv**

첫 셀을 실행한 뒤 원하는 실험의 `reset`부터 시작합니다. 입력을 바꿀 때도 해당 실험의 `reset`부터 다시 실행합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

**터미널 · JDK 21**

```sh
java Demo.java cases
```

**가격비교** · 두 시장을 매번 기다리지 않도록 [판매가 15만 원을 한 번만 저장](demo/src/test/java/demo/NotebookTest.java#L22-L54)합니다. 구매가가 12만 원에서 10만 원으로 바뀌면 차액은 3만 원에서 5만 원이 됩니다.

**회원별 수익 알림** · 후보 차액이 같아도 실제 구매 조건에 따라 알림 대상이 달라집니다. B의 최소 수익은 6만 원입니다.

|실험|바꾸는 입력|A의 최소 수익|A의 수익|모의 전달|
|---|---|---|---|---|
|[이전 구매가 취소 후 견적](demo/src/test/java/demo/NotebookTest.java#L200-L237)|새 수집 가격 12만 원 → 10만 원|5만 원|3만 원 → 5만 원|없음 → A|
|[후보 차액 1만 6천 원 유지](demo/src/test/java/demo/NotebookTest.java#L239-L276)|5천 원 할인 제공 → 제외|5천 원|5천 원 → 0원|A → 없음|

두 회원의 수익이 각각 6만 5천 원일 때 [B의 예약 저장만 실패](demo/src/test/java/demo/NotebookTest.java#L56-L83)합니다. [견적을 한 건씩 호출](personalized-profit/notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/outbox/QuoteRequestScheduler.java#L33-L45)해 [회원별로 저장](personalized-profit/notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java#L69-L88)하므로 A의 예약은 남습니다. B만 재평가하고 두 회원에게 한 번씩 모의 전달합니다.

[같은 흐름을 테스트로 실행](docs/testing.md#대표-사례)

[기존 Python 환경에서 실행](docs/demo.md#jupyter) · [터미널에서 다른 입력 실험](docs/replay.md) · [두 사례의 Java 실행 코드](demo/src/main/java/demo/IntegratedWalkthrough.java#L15-L100)

## 추가 실험

[명령과 응답](docs/demo.md) · [트랜잭션 경계와 한계](docs/architecture.md) · [테스트](docs/testing.md)

|시연|관찰할 결과|
|---|---|
|3·4. 알림 기준과 설정 변경|최소 수익 1원 차이, 요청 당시 할인 한도와 판정 당시 구독 조건|
|5·6. 전달 실패와 차액 없음|전송에 실패한 회원만 재시도. 양수 차액이 없으면 견적 생략|
|7·8. 가격 복원|새 수집 취소와 같은 수집의 사이즈 정정 취소에서 복원 가격의 비교 자격이 달라짐|
|9. 재수집과 재발행|같은 금액의 새 관측은 별도 기록. 이미 접수한 차액은 발행 대상에서 제외|
|10. 취소 후 판매가 도착|승인 취소 후 도착한 판매가와 최신 구매가만 비교|

## 업무 경계

각 경계는 별도 H2 데이터베이스를 사용합니다. 시장은 차액을 기록하고 [중계 코드](demo/src/main/java/demo/ProfitRelay.java)가 차액 번호와 선별가·판매가를 개인화에 넘깁니다. 두 저장소를 묶는 전역 트랜잭션은 없습니다.

[수집](price-comparison/collection-service/README.md) · [교체](price-comparison/replacement-service/README.md) · [시장](price-comparison/market-service/README.md) · [회원별 알림](personalized-profit/notification-service/README.md)

[요구사항과 불변식](docs/requirements.md) · [가격 변경과 보상](price-comparison/README.md) · [회원별 견적과 재시도](personalized-profit/README.md)

## 검증 범위

`./mvnw clean verify`는 도메인부터 H2 저장·롤백과 통합 실행까지 확인합니다. [노트북 검증](notebooks/verify.py)은 저장된 출력을 비우고 새 커널에서 응답을 대조합니다.

시연은 합성 가격·정액 할인·메모리 메시지·모의 전달을 사용합니다. 외부 메시지 분배와 처리량은 검증 범위에서 제외했습니다. 한 품목의 최신 구매 조건은 세션에 보관하며 판매가는 후보 생성 당시 값으로 고정합니다. 실제 상품 매칭과 시장별 정책은 생략했습니다. 발송 시점의 거래 가능성, 프로세스 재시작 후 복구, 외부 채널의 중복 없는 수신은 보장하지 않습니다.
