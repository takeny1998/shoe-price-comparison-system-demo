# 가격 변경 취소와 회원별 수익 알림

같은 상품의 구매가와 판매가가 따로 도착한다. [Jupyter 시연](demo.ipynb)에서 **가격을 취소해도 어떤 차액이 남는지**, **회원별 수익을 다시 계산해 누구에게 알림을 보낼지** 두 가지를 확인할 수 있다. [실행](#실행) · [설계](docs/architecture.md) · [테스트](docs/testing.md)

## 1. 승인 순서에 따라 달라지는 가격과 차액 이력

가격을 시장에 먼저 반영하고, 승인할 때 수집 근거를 다시 확인한다. 더 최근 수집이 있으면 **승인을 보류했던 변경만 번호로 찾아 취소**한다. 같은 금액을 새로 수집하면 다른 번호가 붙는다. 이미 다른 변경이 쓴 가격과 앞서 기록한 차액은 보존한다.

|판매가 15만 원과 구매가 10만 원의 처리 순서|취소 후 현재 구매가|남은 차액|
|---|---:|---:|
|판매가 승인 → 10만 원 승인 보류 → **12만 원 승인** → 10만 원 취소|12만 원|15만 − 12만 = **3만 원**|
|10만 원 승인 보류 → **판매가 승인** → 12만 원 수집만 → 10만 원 취소|없음|15만 − 10만 = **5만 원**|

두 번째 경우 판매가를 승인할 때는 10만 원이 시장에 있었다. 회원 견적에서는 새로 수집한 12만 원을 사용해 수익을 3만 원으로 다시 계산한다.

[취소 조건](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L107-L130) · [후속 가격 보호 시험](demo/src/test/java/demo/NotebookTest.java#L22-L47) · [판매가 선승인 시험](demo/src/test/java/demo/NotebookTest.java#L186-L223)

## 2. 최대 할인으로 후보 선별 후 회원별 수익 재계산

가상 할인 5,000원과 16,000원 중 하나만 쓸 수 있다. 최대 할인으로 **선별가 104,000원**을 얻으면 차액 16,000원이 생겨 회원별 계산을 시작한다. 각 회원은 최신 구매 기준가에서 한도 안에 드는 할인 하나만 뺀다.

|회원|할인 한도|적용 할인|실구매가|수익|최소 수익|모의 전달|
|---|---:|---:|---:|---:|---:|---|
|A|5,000원|5,000원|115,000원|5,000원|5,000원|전달|
|B|0원|없음|120,000원|0원|60,000원|제외|

[최적 조건 선별](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java) · [회원별 원가](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13-L15) · [같은 가격에서 결과가 갈리는 시험](demo/src/test/java/demo/NotebookTest.java#L225-L262)

## 실행

JDK 21과 Python 3.12 기준이다. 처음 실행할 때 Maven과 Python 의존성을 내려받는다. 저장소 루트에서 다음 명령으로 [demo.ipynb](demo.ipynb)를 연다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

[기존 Jupyter 환경에서 실행](docs/demo.md) · [터미널 시나리오](docs/replay.md)

터미널에서는 A의 기본 최소 수익이 5만 원이다. 다음 입력으로 선별 차액 61,000원과 A의 수익 50,000원, B의 수익 45,000원을 비교할 수 있다.

```sh
java Demo.java integrated 120000 165000
```

## 노트북 실행 순서

첫 코드 셀에서 Java 프로세스를 시작한 뒤 각 절의 `reset`부터 실행한다. [명령과 응답](docs/demo.md) · [트랜잭션 경계와 한계](docs/architecture.md) · [테스트](docs/testing.md)

|시연|관찰할 결과|
|---|---|
|1. 늦은 승인 취소|후속 구매가 보호와 판매가 승인 때 이미 만든 차액 보존|
|2. 선별과 회원별 재계산|같은 후보에서 A만 적격. 별도 저장 실패 실험에서는 A의 판정과 전달 예약 유지. B만 재평가한 뒤 두 회원에게 한 번씩 모의 전달|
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

각 경계는 별도 H2 데이터베이스를 사용한다. 시장은 차액을 기록하고 [중계 코드](demo/src/main/java/demo/ProfitRelay.java)가 차액 번호와 선별가·판매가을 개인화에 넘긴다. 두 저장소를 묶는 전역 트랜잭션은 없다.

## 업무 경계

[수집](price-comparison/collection-service/README.md) · [교체](price-comparison/replacement-service/README.md) · [시장](price-comparison/market-service/README.md) · [회원별 알림](personalized-profit/notification-service/README.md)

[요구사항과 불변식](docs/requirements.md) · [가격 변경과 보상](price-comparison/README.md) · [회원별 견적과 재시도](personalized-profit/README.md)

## 검증 범위

`./mvnw clean verify`는 도메인부터 H2 저장·롤백과 통합 실행까지 확인한다. [노트북 검증](notebooks/verify.py)은 저장된 출력을 비우고 새 커널에서 응답을 대조한다.

시연은 합성 가격·정액 할인·메모리 메시지·모의 전달을 사용한다. 한 품목의 최신 구매 조건은 세션에 보관하며 판매가는 후보 생성 당시 값으로 고정한다. 실제 상품 매칭과 시장별 정책은 생략했다. 발송 시점의 거래 가능성, 프로세스 재시작 후 복구, 외부 채널의 중복 없는 수신은 보장하지 않는다.
