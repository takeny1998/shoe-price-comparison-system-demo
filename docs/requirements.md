# 요구사항

이 데모가 무엇을 위해 만들어졌고, 어떤 문제를 만나 어떻게 나눴는지 적습니다. README와 시연, 설계 문서는 모두 이 문서에서 나옵니다.

## 1. 목표

**한 플랫폼에서 산 신발을 다른 플랫폼에 되팔 때 남는 상품을 찾아, 회원에게 알립니다.** 회원마다 쓸 수 있는 할인이 달라, 같은 상품도 누구에게는 남고 누구에게는 남지 않습니다.

신발을 사는 플랫폼을 구매시장, 되파는 플랫폼을 판매시장이라고 부릅니다.

## 2. 문제를 나눈 과정

처음에는 문제 하나였습니다. 하나를 풀 때마다 그 안에서 풀 수 없는 문제가 남았고, 그것을 다음 서비스로 나눴습니다.

### 처음 구조

거래량이 많은 상품부터 골라 조회하고, 어떤 상품인지 식별한 뒤 비교했습니다. 호출 한도에 막히면 뒤의 일이 모두 멈췄고, 조회 순서를 정하고 대기열을 만들어도 기다리는 사이 가격이 바뀌었습니다.

```mermaid
flowchart LR
    subgraph IN["내부 업무"]
        direction LR
        S((" ")) --> A(["인기 상품 선정"])
        D(["상품 식별"]) --> F(["가격 비교"]) --> E(((" ")))
    end
    subgraph OUT["외부 구매시장 API"]
        direction LR
        W(["호출 대기"]) --> Q{"호출 가능?"}
        Q -->|"[초과]"| W
        Q -->|"[가능]"| P(["구매 가격 조회"])
    end
    A --> Q
    P --> D
    style W fill:#fbeee8,stroke:#b3441e,color:#7a2c10
    style S fill:#4b5b73,stroke:#4b5b73
    style E fill:#4b5b73,stroke:#4b5b73
```

**언제 올지 모르는 외부 데이터를 내부 흐름의 한 단계로 넣은 것이 근본 원인이라고 판단했습니다.** 대기열을 더 잘 만드는 대신 흐름을 바꾸기로 했습니다.

```mermaid
flowchart LR
    subgraph C["2. 수집"]
        S((" ")) -->|"가격 도착<br/>식별 변경"| I(["상품 식별"])
    end
    subgraph R["1. 교체와 시장"]
        U(["가격 반영"]) --> L{"아직<br/>맞는가?"}
        L -->|"[예]"| V(["저장한 가격끼리 비교"])
        L -->|"[아니오]"| Z(["되돌리기"])
    end
    subgraph P["3. 회원별 알림"]
        T(["회원별 계산"]) --> E(((" ")))
    end
    I --> U
    V -->|"[남음]"| T
    style Z fill:#fbeee8,stroke:#b3441e,color:#7a2c10
    style S fill:#4b5b73,stroke:#4b5b73
    style E fill:#4b5b73,stroke:#4b5b73
```

### 1. 교체와 시장

- **결정:** 외부 데이터를 가지러 가지 않고 **들어온 사건으로 받기로 했습니다.** 시장은 저장한 가격끼리 비교하고, 교체는 들어온 가격 한 건을 시작부터 끝까지 책임지게 했습니다.
- **중요하게 본 것:** 회원이 알림을 믿고 신발을 살 것이라고 생각했습니다. 보낸 알림은 취소할 수 없기 때문에 **틀린 수익을 알리지 않는 것을 중요하게 봤습니다.**
- **그래서:** 알리기 직전에 아직 맞는 가격인지 다시 확인하고, 아니면 되돌리게 했습니다([Saga](saga.md)).
- **남은 문제:** 가격이 그대로여도 상품을 잘못 알아봤을 수 있습니다.

### 2. 수집

- **본 것:** 상품명과 사이즈 표기가 제각각이라, 260으로 본 신발이 265로 밝혀지는 일이 상품 정보를 보완할 때마다 생길 것이라고 예상했습니다.
- **판단:** 식별을 교체 안에 두면, 바뀔 때마다 어디까지 되돌릴지 따져야 해서 감당하기 어렵다고 봤습니다.
- **결정:** 식별을 교체 앞으로 떼어 냈습니다. 식별이 바뀌면 진행하던 일을 되감지 않고 **새 교체를 시작하게 했습니다.** 수집은 한 번, 교체는 여러 번입니다.
- **남은 문제:** 남는 상품은 찾았지만, 쓸 수 있는 할인은 회원마다 다릅니다.

### 3. 회원별 알림

- **판단:** 처음부터 회원마다 계산하면 회원이 늘수록 계산이 너무 많아진다고 봤습니다. 그렇다고 평범한 할인으로 고르면, 누군가에게는 남는 상품을 놓칠 것이라고 생각했습니다.
- **결정:** **가장 좋은 할인으로 먼저 고르고**, 고른 상품만 회원마다 다시 계산하게 했습니다. 저장은 회원 한 명씩 끝내게 했습니다.

## 3. 요구사항

| 번호 | 요구사항 | 맡은 서비스 | 지킬 규칙 |
|---|---|---|---|
| **R1** | 한쪽 가격만 바뀌어도 외부 응답을 기다리지 않고 비교합니다 | 시장 | INV-8 |
| **R2** | 유효기간이 지난 가격은 비교하지 않습니다 | 시장 | INV-1, PRE-1 |
| **R3** | 식별한 결과가 바뀌면, 틀린 상품에 쓴 가격을 지우고 맞는 상품으로 옮깁니다 | 수집, 교체, 시장 | INV-2, INV-3, INV-7 |
| **R4** | 지난 결과는 비교하기 전에 취소합니다. 더 새로운 결과가 이미 있으면 건드리지 않습니다 | 수집, 교체, 시장 | INV-4, INV-5, INV-6, INV-7, INV-14, PRE-2, PRE-3 |
| **R5** | 가장 좋은 할인으로도 남지 않는 상품은 회원마다 계산하지 않습니다 | 시장, 회원별 알림 | PRE-4 |
| **R6** | 회원이 쓸 수 있는 할인으로 계산해, 회원이 정한 최소 수익 이상일 때만 알립니다 | 회원별 알림 | INV-10, INV-11, PRE-5 |
| **R7** | 한 회원의 실패가 다른 회원을 막지 않고, 실패한 알림은 사라지지 않습니다 | 회원별 알림 | INV-9, INV-12, INV-13 |

R7에는 남은 일이 있습니다. 시장이 찾은 상품을 회원별 알림에 넘기는 곳([ProfitRelay](../demo/src/main/java/demo/ProfitRelay.java))은 아직 메시지가 아니라 직접 호출입니다.

### 만들지 않는 것

- 실제 시장의 가격 수집과 상품 식별. 가격과 식별한 결과를 직접 입력합니다
- 결제수단, 쿠폰, 회원등급의 실제 할인 규칙. 정해진 금액의 할인으로 대신합니다
- 적립 혜택, 수수료, 거래량 조건
- 외부 메신저로 보내는 알림. 보낸 것으로 기록만 합니다
- 처리량과 응답 시간의 측정, 여러 서버의 동시 처리, 재시작 후 복구

## 4. 용어

| 용어 | 뜻 |
|---|---|
| 식별 차수 | 같은 수집을 몇 번째로 식별한 결과인지 나타내는 번호. 사이즈를 고치면 늘어납니다 |
| 변경 번호 | 시장이 가격을 한 번 반영할 때마다 붙이는 번호. 지금 가격을 누가 썼는지 알 수 있습니다 |
| 확정 | 최신인지 확인한 뒤 비교를 시작해, 더는 취소하지 않는 상태. 가격이 계속 맞다는 뜻은 아닙니다 |
| 차액 | 같은 상품의 판매가에서 구매가를 뺀 금액. 회원에게는 수익을 계산할 **기회**가 됩니다 |
| 할인 한도 | 회원이 쓸 수 있는 할인 금액의 상한 |

## 5. 불변식

어떤 순서로 처리해도 깨지지 않아야 하는 규칙입니다. 테스트는 규칙마다 하나씩 적었고, 이름이 `INV_번호`로 시작하는 테스트가 더 있습니다.

| 번호 | 서비스 | 규칙 | 테스트 |
|---|---|---|---|
| INV-1 | 수집 | 가격의 종료 시각은 수집 시각보다 늦다. | [PriceValidityPeriodTest](../common/common-domain/src/test/java/demo/common/domain/valueobject/PriceValidityPeriodTest.java)<br/>`INV_1_수집과_같거나_이른_시각에_만료되는_가격은_없다` |
| INV-2 | 수집 | 같은 수집 번호의 상품·방향·가격·기간은 바뀌지 않는다. | [CollectionDomainServiceImplTest](../collection-service/collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)<br/>`INV_2_재식별해도_관측값을_유지한다` |
| INV-3 | 수집 | 같은 수집에서 품목이 바뀔 때만 식별 차수가 증가한다. | [CollectionDomainServiceImplTest](../collection-service/collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)<br/>`INV_3_식별이_바뀔_때만_차수가_늘고_현재_차수만_승인한다` |
| INV-4 | 교체 | 한 교체는 허용된 상태로만 진행하며 승인·취소 후 다시 열리지 않는다. | [ReplacementDomainServiceImplTest](../replacement-service/replacement-domain/replacement-domain-core/src/test/java/demo/replacement/domain/ReplacementDomainServiceImplTest.java)<br/>`INV_4_재초기화하거나_승인을_번복할_수_없다` |
| INV-5 | 교체 | 교체 취소가 끝나도 처음 거절된 이유가 남는다. | [ReplacementDomainServiceImplTest](../replacement-service/replacement-domain/replacement-domain-core/src/test/java/demo/replacement/domain/ReplacementDomainServiceImplTest.java)<br/>`INV_5_보상_후에도_승인_거절_사유를_보존한다` |
| INV-6 | 시장 | 늦게 들어온 과거 변경이 더 최근 관측을 밀어내지 않는다. 같은 시각이면 식별 차수를 대조한다. | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)<br/>`INV_6_도착_순서와_무관하게_최신_가격을_유지한다` |
| INV-7 | 시장 | 확정된 변경은 보상하지 않는다. 취소 대상이 쓴 항목만 되돌리고 취소된 선행 가격을 다시 활성화하지 않는다. | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)<br/>`INV_7_늦은_보상은_새_가격을_덮거나_취소된_가격을_살리지_않는다` |
| INV-8 | 시장 | 차액 한 건은 같은 품목의 두 가격과 각 변경 번호를 보존하며 판매가가 더 높다. | [ComparisonDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/ComparisonDomainServiceImplTest.java)<br/>`INV_8_같은_품목의_활성_미만료_가격에서_양수_차액만_남긴다` |
| INV-9 | 회원별 알림 | 이미 접수한 기회 번호에 다른 가격을 붙일 수 없다. | [MemberApplicationServiceTest](../notification-service/notification-domain/notification-application-service/src/test/java/demo/notification/application/MemberApplicationServiceTest.java)<br/>`refusesChangedPricesBeforeReadingAnyNewSubscribers` |
| INV-10 | 회원별 알림 | 한 기회·회원의 최초 요청에 기록한 할인 한도는 이후 설정으로 바뀌지 않는다. | [NotificationDomainServiceTest](../notification-service/notification-domain/notification-domain-core/src/test/java/demo/notification/domain/NotificationDomainServiceTest.java)<br/>`INV_10_응답_순서와_무관하게_최초_할인과_현재_설정을_사용한다` |
| INV-11 | 회원별 알림 | 견적은 원래 기회와 회원에 속해야 한다. 계산 성공 시 실구매가와 수익은 평가 시 구매 기준가·적용 할인·후보 판매가와 일치한다. | [NotificationDomainServiceTest](../notification-service/notification-domain/notification-domain-core/src/test/java/demo/notification/domain/NotificationDomainServiceTest.java)<br/>`INV_11_요청_당시_할인으로_원가와_수익을_대조한다` |
| INV-12 | 회원별 알림 | 완료한 평가를 덮어쓰지 않는다. 전달 대상으로 결정한 건만 전송 대기에 넣는다. | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)<br/>`INV_12_실패한_A만_다시_전달한다` |
| INV-13 | 회원별 알림 | 접수된 차액 번호는 회원별 기회 번호와 같다. 같은 차액·회원의 견적은 반복 접수해도 늘지 않는다. 같은 금액의 새 차액은 별개다. | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)<br/>`INV_13_같은_금액의_새_차액은_각각_전달하고_이미_접수한_차액은_다시_보내지_않는다` |
| INV-14 | 시장 | 복원 가격은 시장 상품별 완료·취소 변경의 최신 수집 시각과 일치하고 출처 변경이 완료 상태일 때만 새 비교에 참여한다. 같은 수집의 식별 차수는 이 기준을 바꾸지 않는다. | [MarketConfigurationTest](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)<br/>`cancelledNewCollectionRestoresPriceButOnlyANewerCollectionCanCompare` |

## 6. 판단하는 때의 조건

시간이 지나면 답이 달라질 수 있어, 판단하는 때에만 확인합니다.

| 번호 | 확인하는 것 | 맞지 않으면 |
|---|---|---|
| PRE-1 | 시장에 반영된 최신 수집의 활성 가격이며 종료 시각 전인가 | 현재 값이나 이력을 지우지 않고 이번 비교에서 제외한다. |
| PRE-2 | 같은 상품의 더 늦은 수집인가 | 기존 최신 수집을 유지한다. 같은 번호의 재수신은 원본을 먼저 대조한다. |
| PRE-3 | 승인 시 현재 수집과 요청 차수가 모두 맞는가 | 어긋난 근거를 모두 회신한다. 승인 취소는 최초 승인과 대조한다. |
| PRE-4 | 판매가가 선별가보다 높은가 | 회원 조회와 요청을 생략한다. 이미 등록된 기회라면 가격 충돌부터 확인한다. |
| PRE-5 | 계산 성공 후 현재 구독 중이고 수익이 양수이며 기준 이상이고 전달처가 있는가 | 구독 해제, 수익 없음, 기준 미달, 전달처 없음 순으로 첫 사유를 남긴다. |
