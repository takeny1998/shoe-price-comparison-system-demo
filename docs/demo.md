# 시연

가격이 들어온 뒤 서비스들이 어떻게 판단하는지 **Jupyter 노트북**으로 보여 줍니다. 이 시스템에는 회원이 누르는 기능보다 들어온 가격을 알아서 판단하는 흐름이 중요하기 때문에, 화면을 만들지 않고 값을 바꿔 실행할 수 있게 했습니다.

## 실행

설치하지 않아도 [demo.ipynb](../demo.ipynb)에 저장된 결과를 볼 수 있습니다. 값을 바꿔 실행하려면 JDK 21과 [uv](https://docs.astral.sh/uv/)가 필요합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

첫 셀이 데모를 빌드하고 서비스를 띄웁니다. 셀마다 나오는 요청과 응답을 펼치면 서비스가 실제로 돌려준 값이 보입니다.

## 상황마다의 코드와 테스트

상황과 결과는 노트북에 있습니다. 여기에는 AS-IS가 잘못되는 까닭과, 두 구조의 코드, 확인하는 테스트를 적었습니다. AS-IS 코드는 [asis](../demo/src/main/java/demo/asis) 패키지에 모았고 노트북만 씁니다.

### 0. 처음 구조로 비교했을 때

- **AS-IS:** 검색과 상세 조회가 한도를 함께 써서 밀리고, 기다리는 사이 식별이 바뀌면 상품마다 취소할 단계가 다릅니다.
- **AS-IS 코드:** 호출 한도가 있는 모의 시장: [LimitedMarketApi](../demo/src/main/java/demo/asis/LimitedMarketApi.java), 처음 구조: [SingleFlow](../demo/src/main/java/demo/asis/SingleFlow.java)의 `callMarkets`
- **테스트:** [상품이_하나면_여섯_번의_호출이_차례로_끝나야_비교한다](../demo/src/test/java/demo/asis/SingleFlowTest.java), [검색이_한도를_먼저_쓰면_상세_조회가_밀린다](../demo/src/test/java/demo/asis/SingleFlowTest.java)
- **바꾼 이유:** [처음 구조](requirements.md#처음-구조)

### 1. 한쪽 가격만 바뀌었을 때

- **AS-IS:** 다시 비교하려면 구매시장 A, B, C를 처음부터 조회해야 하고, 응답을 기다리는 사이 가격이 또 바뀔 수 있습니다.
- **AS-IS 코드:** [SingleFlow](../demo/src/main/java/demo/asis/SingleFlow.java)의 `run`
- **TO-BE 코드:** 시장: [ComparisonDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare`
- **테스트:** [INV_8_구매가만_바뀌면_같은_판매가로_다시_비교하고_만료된_구매가는_뺀다](../demo/src/test/java/demo/NotebookTest.java)
- **요구사항:** [R1, R2](requirements.md#3-요구사항)

### 2. 반영하는 사이 새 가격이 왔을 때

- **AS-IS:** 12만 원이 반영된 뒤에도 10만 원으로 구한 차액 50,000원이 알림으로 넘어갑니다.
- **AS-IS 코드:** [UncheckedPrices](../demo/src/main/java/demo/asis/UncheckedPrices.java)의 `resume`
- **TO-BE 코드:** 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement`, 교체: [ReplacementApprovalSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)의 `rollback`, 시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate`
- **테스트:** [INV_7_늦은_거절_후_유지된_새_가격만_회원별_계산에_사용한다](../demo/src/test/java/demo/NotebookTest.java), [restoredPriceFromAnOlderCollectionCannotReachMemberQuotes](../demo/src/test/java/demo/NotebookTest.java), [확인하지_않으면_새_가격이_온_뒤에도_지난_가격으로_차액을_구한다](../demo/src/test/java/demo/asis/UncheckedPricesTest.java)
- **요구사항:** [R4](requirements.md#3-요구사항)

### 3. 사이즈를 잘못 식별했을 때

- **AS-IS:** 265 신발의 구매가를 260 신발의 판매가와 계속 비교해, 살 수 없는 사이즈로 알립니다.
- **AS-IS 코드:** [UncheckedPrices](../demo/src/main/java/demo/asis/UncheckedPrices.java)의 `correct`
- **TO-BE 코드:** 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `updateItem`, 시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `createUpdate`
- **테스트:** [INV_8_사이즈를_고치면_이전_사이즈에서_빠지고_고친_사이즈로_비교한다](../demo/src/test/java/demo/NotebookTest.java), [사이즈를_고쳐도_틀린_사이즈의_가격이_남는다](../demo/src/test/java/demo/asis/UncheckedPricesTest.java)
- **요구사항:** [R3, R4](requirements.md#3-요구사항)

### 4. 같은 상품을 여러 회원이 볼 때

- **AS-IS:** 할인이 없어 아무도 남지 않는 상품까지 회원마다 계산합니다. 회원이 늘수록 계산이 너무 많아집니다.
- **AS-IS 코드:** [EveryMember](../demo/src/main/java/demo/asis/EveryMember.java)의 `calculate`
- **TO-BE 코드:** 회원별 알림: [PurchaseOffer](../notification-service/notification-domain/notification-domain-core/src/main/java/demo/notification/domain/valueobject/PurchaseOffer.java)의 `screeningPriceWon`, 시장: [ComparisonDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare`, 회원별 알림: [NotificationApplicationServiceImpl](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/NotificationApplicationServiceImpl.java)의 `evaluateCurrent`
- **테스트:** [INV_11_최대_할인이_같아도_A가_쓸_수_있는_할인이_없으면_알리지_않는다](../demo/src/test/java/demo/NotebookTest.java), [남는_회원이_없어도_모두_계산한다](../demo/src/test/java/demo/asis/EveryMemberTest.java)
- **요구사항:** [R5, R6](requirements.md#3-요구사항)

### 5. 한 회원의 설정이 바뀌거나 저장이 실패했을 때

- **AS-IS:** 최소 수익을 올린 B에게 옛 설정으로 알립니다. 저장할 때는 한 명만 실패해도 아무 알림도 저장되지 않아, 두 명을 모두 다시 계산합니다.
- **AS-IS 코드:** [MembersTogether](../demo/src/main/java/demo/asis/MembersTogether.java)의 `evaluate`, `save`
- **TO-BE 코드:** 회원별 알림: [NotificationApplicationServiceImpl](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/NotificationApplicationServiceImpl.java)의 `evaluateCurrent`, [QuoteRequestOutboxScheduler](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/outbox/scheduler/QuoteRequestOutboxScheduler.java)의 `processPending`
- **테스트:** [회원_전체를_먼저_읽으면_바뀐_설정을_놓치고_한_명씩_읽으면_반영한다](../demo/src/test/java/demo/NotebookTest.java), [INV_12_앞선_A의_저장이_실패해도_B를_계산하고_A만_다시_계산한다](../demo/src/test/java/demo/NotebookTest.java), [회원_전체를_한_트랜잭션에_저장하면_한_명의_실패로_아무_알림도_남지_않는다](../demo/src/test/java/demo/NotebookTest.java)
- **요구사항:** [R7](requirements.md#3-요구사항)

### 6. 알림 전송이 실패했을 때

- **AS-IS:** 실패를 남기지 않으면 A는 알림을 받지 못하고, 모두 다시 보내면 B는 같은 알림을 두 번 받습니다.
- **AS-IS 코드:** [UnsavedDelivery](../demo/src/main/java/demo/asis/UnsavedDelivery.java)의 `send`
- **TO-BE 코드:** 회원별 알림: [DeliveryOutboxScheduler](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/outbox/scheduler/DeliveryOutboxScheduler.java)의 `deliverPending`
- **테스트:** [INV_12_실패한_A만_다시_전달한다](../demo/src/test/java/demo/NotebookTest.java), [보낼_알림을_저장하지_않으면_실패한_A에게_다시_보내지_못한다](../demo/src/test/java/demo/NotebookTest.java)
- **요구사항:** [R7](requirements.md#3-요구사항)
