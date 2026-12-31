# 신발 가격비교와 회원별 수익 알림

같은 신발을 사고팔 때 **비교 시점의 차액**과 **회원별 예상 수익**은 다를 수 있습니다. 가상 상품 하나와 회원 두 명으로 가격 변경과 할인 조건이 알림에 미치는 영향을 재현합니다.

[실행 없이 Jupyter 결과 보기](demo.ipynb) · [직접 실행](#직접-실행) · [설계와 한계](docs/architecture.md) · [테스트](docs/testing.md)

## 1. 구매가 반영을 취소해도 기존 차액은 남습니다

구매가 10만 원을 먼저 반영하고 승인을 보류합니다. 그사이 판매가 15만 원이 승인돼 **차액 5만 원**이 기록됩니다. 새 구매가를 수집만 하고 보류했던 승인을 재개하면 10만 원을 반영한 변경만 취소됩니다. 시장에 남은 구매가가 없어도 회원 견적은 [수집할 때 따로 저장한 최신 구매가](demo/src/main/java/demo/Notebook.java#L117-L120)를 사용합니다.

|새로 수집한 구매가|기존 차액|회원별 수익|모의 전달|
|---:|---:|---:|---|
|12만 원|5만 원|3만 원|없음|
|10만 원|5만 원|5만 원|A만|

같은 금액도 다시 수집하면 새 관측입니다. 최소 수익은 A가 5만 원, B가 6만 원입니다.

[취소부터 전달까지 검증](demo/src/test/java/demo/NotebookTest.java#L186-L223) · [승인 거절 조건](price-comparison/collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L69-L85) · [후속 가격 보호](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L108-L131)

## 2. 같은 후보라도 회원이 쓸 수 있는 할인에 따라 수익이 달라집니다

이번에는 구매 기준가와 판매가가 모두 12만 원입니다. 할인 없이는 후보가 없습니다. 최대 할인으로 차액이 생기면 회원별 계산을 시작합니다. 각 회원이 쓸 수 있는 가장 큰 할인 하나를 **구매 기준가에서** 뺍니다. A의 할인 한도와 최소 수익은 각각 5천 원입니다. B는 할인이 없습니다.

|제공 할인|후보 차액|A 수익|B 수익|모의 전달|
|---|---:|---:|---:|---|
|5천 원과 1만 6천 원|1만 6천 원|5천 원|0원|A만|
|1만 6천 원만|1만 6천 원|0원|0원|없음|

[선별부터 전달까지 검증](demo/src/test/java/demo/NotebookTest.java#L225-L262) · [후보 선별](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java#L14-L20) · [회원별 원가](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13-L32) · [회원별 저장 실패와 재시도](demo/src/test/java/demo/NotebookTest.java#L49-L68)

## 직접 실행

저장소를 내려받은 뒤 루트 디렉터리에서 아래 두 방법 중 하나를 선택합니다. 처음 실행할 때 의존성을 내려받습니다.

**터미널 · JDK 21**

두 표의 네 가지 입력을 순서대로 실행합니다. 모의 전달 결과는 **없음 → A → A → 없음**입니다. [같은 흐름을 테스트로 실행](docs/testing.md#대표-사례)

```sh
java Demo.java cases
```

**Jupyter · JDK 21과 uv**

첫 코드 셀에서 Java 빌드가 끝나면 1절 또는 2절의 `reset`부터 실행합니다. 각 실험은 독립적입니다. 입력을 바꿔 다시 실행할 때도 해당 실험의 `reset`부터 시작합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

[기존 Python 환경에서 실행](docs/demo.md#jupyter) · [터미널에서 다른 입력 실험](docs/replay.md) · [두 사례의 Java 실행 코드](demo/src/main/java/demo/IntegratedWalkthrough.java#L13-L45)

## 추가 실험

[명령과 응답](docs/demo.md) · [트랜잭션 경계와 한계](docs/architecture.md) · [테스트](docs/testing.md)

|시연|관찰할 결과|
|---|---|
|후속 가격 보호|12만 원이 먼저 승인된 경우, 이전 요청을 취소해도 12만 원 유지|
|회원별 저장과 재시도|B의 예약 저장이 실패해도 A의 판정과 예약 유지. B만 재평가한 뒤 두 회원에게 한 번씩 모의 전달|
|3·4. 알림 기준과 설정 변경|최소 수익 1원 차이, 요청 당시 할인 한도와 판정 당시 구독 조건|
|5·6. 전달 실패와 차액 없음|전송에 실패한 회원만 재시도. 양수 차액이 없으면 견적 생략|
|7·8. 가격 복원|새 수집 취소와 같은 수집의 사이즈 정정 취소에서 복원 가격의 비교 자격이 달라짐|
|9. 재수집과 재발행|같은 금액의 새 관측은 별도 기록. 이미 접수한 차액은 발행 대상에서 제외|
|10. 취소 후 판매가 도착|승인 취소 후 도착한 판매가와 최신 구매가만 비교|

## 전체 구조

```mermaid
flowchart LR
    B[구매 기준가와 할인 목록] -->|최대 할인 적용| C
    V[판매가] --> C
    C[수집 · 품목 식별] -->|교체 요청| R[교체]
    R -->|가격 반영| M[시장]
    R -->|수집 번호와 차수 확인| C
    R -->|확정 또는 취소| M
    M -->|양수 차액 저장| P[(차액 이력)]
    P -->|미접수 차액| A[회원별 견적]
    B -->|최신 구매 조건| Q[회원별 원가 재계산]
    A -->|당시 판매가와 요청 시 할인 한도| Q
    Q --> N[알림 판정]
    S[현재 회원 설정] --> N
    N -->|전달 대상만| D[(전달 대기)]
    D --> T[모의 전송]
```

각 경계는 별도 H2 데이터베이스를 사용합니다. 시장은 차액을 기록하고 [중계 코드](demo/src/main/java/demo/ProfitRelay.java)가 차액 번호와 선별가·판매가를 개인화에 넘깁니다. 두 저장소를 묶는 전역 트랜잭션은 없습니다.

## 업무 경계

[수집](price-comparison/collection-service/README.md) · [교체](price-comparison/replacement-service/README.md) · [시장](price-comparison/market-service/README.md) · [회원별 알림](personalized-profit/notification-service/README.md)

[요구사항과 불변식](docs/requirements.md) · [가격 변경과 보상](price-comparison/README.md) · [회원별 견적과 재시도](personalized-profit/README.md)

## 검증 범위

`./mvnw clean verify`는 도메인부터 H2 저장·롤백과 통합 실행까지 확인합니다. [노트북 검증](notebooks/verify.py)은 저장된 출력을 비우고 새 커널에서 응답을 대조합니다.

시연은 합성 가격·정액 할인·메모리 메시지·모의 전달을 사용합니다. 외부 메시지 분배와 처리량은 검증 범위에서 제외했습니다. 한 품목의 최신 구매 조건은 세션에 보관하며 판매가는 후보 생성 당시 값으로 고정합니다. 실제 상품 매칭과 시장별 정책은 생략했습니다. 발송 시점의 거래 가능성, 프로세스 재시작 후 복구, 외부 채널의 중복 없는 수신은 보장하지 않습니다.
