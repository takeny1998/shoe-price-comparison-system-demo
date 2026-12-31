# 신발 가격비교와 회원별 수익 알림

같은 신발의 **비교 당시 차액**이 그대로여도 **회원별 수익**은 달라집니다. 가상 가격으로 두 회원의 알림을 비교합니다.

|상황|판단 기준|모의 전달 결과|
|---|---|---|
|구매가 10만 원 승인 대기 중 판매가 15만 원 승인|새 수집으로 번호가 바뀌면 이전 승인 요청을 거절합니다. 후속 가격을 지우지 않도록 **변경 번호가 같은 가격만 취소**합니다. 차액 이력 5만 원은 남습니다.|최소 수익은 A 5만 원, B 6만 원입니다. 새 구매가 12만 원 → 수익 3만 원, **전달 없음**. 10만 원 → 수익 5만 원, **A만 전달**.|
|구매 기준가와 판매가가 모두 12만 원|수익이 날 수 있는 거래를 놓치지 않도록 최대 할인으로 후보를 고릅니다. 회원마다 쓸 수 있는 할인이 달라 **한도 내 최대 할인 하나**로 다시 계산합니다.|후보 차액은 1만 6천 원으로 같습니다. A의 할인 한도와 최소 수익은 각각 5천 원입니다. 5천 원 할인 제공 시 **A만 전달**, 제외 시 **전달 없음**.|

**가격비교** · [승인 거절 조건](price-comparison/collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L136-L141) · [후속 가격 보호](price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L108-L131) · [취소 후 차액과 알림 검증](demo/src/test/java/demo/NotebookTest.java#L193-L223)

**개인화** · [후보 선별과 회원 한도 내 최대 할인 선택](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java#L14-L20) · [할인 적용 후 수익 계산](personalized-profit/notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13-L32) · [할인별 결과 검증](demo/src/test/java/demo/NotebookTest.java#L231-L262)

[Jupyter 실행 결과 보기](demo.ipynb) · [직접 실행](#직접-실행) · [설계와 한계](docs/architecture.md) · [테스트 실행](docs/testing.md)

## 직접 실행

저장소 루트에서 **JDK 21**로 실행하면 네 결과가 표 순서대로 나옵니다. 첫 실행 때 의존성을 내려받습니다.

```sh
java Demo.java cases
```

[같은 흐름을 테스트로 실행](docs/testing.md#대표-사례)

**Jupyter · JDK 21과 uv**

첫 코드 셀에서 네 결과가 출력되면 1절 또는 2절의 `reset`부터 실행합니다. 각 실험은 독립적입니다. 입력을 바꿔 다시 실행할 때도 해당 실험의 `reset`부터 시작합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

[기존 Python 환경에서 실행](docs/demo.md#jupyter) · [터미널에서 다른 입력 실험](docs/replay.md) · [두 사례의 Java 실행 코드](demo/src/main/java/demo/IntegratedWalkthrough.java#L15-L51)

## 추가 실험

[명령과 응답](docs/demo.md) · [트랜잭션 경계와 한계](docs/architecture.md) · [테스트](docs/testing.md)

|시연|관찰할 결과|
|---|---|
|[후속 가격 보호](demo/src/test/java/demo/NotebookTest.java#L22-L46)|12만 원이 먼저 승인된 경우, 이전 요청을 취소해도 12만 원 유지|
|[회원별 저장과 재시도](demo/src/test/java/demo/NotebookTest.java#L49-L68)|B의 예약 저장이 실패해도 A의 판정과 예약 유지. B만 재평가한 뒤 두 회원에게 한 번씩 모의 전달|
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
