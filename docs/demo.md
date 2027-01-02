# 시연

시연은 [요구사항](requirements.md#3-요구사항) 가운데 눈으로 봐야 알 수 있는 것을 보여 줍니다. 장면은 세 개이고, **장면 하나에서 알아챌 것도 하나입니다.**

## 시연 대본

질문을 먼저 읽고, 직접 누르고, 달라진 곳을 확인한 뒤 이유를 봅니다. 직접 누르는 화면은 아직 없습니다. 그 전에는 아래의 터미널 번호로 같은 내용을 확인합니다.

### 장면 1. 구매가만 바뀌었을 때

| | |
|---|---|
| 질문 | 구매가만 바뀌었는데 판매가도 다시 조회해야 하는가? |
| 시작 | 판매가 15만 원, 구매가 12만 원. 차액 3만 원 |
| 누르는 것 | **구매가를 10만 원으로 바꾸기** |
| 달라지는 것 | 차액이 5만 원이 됩니다 |
| 그대로인 것 | 판매가. 수집한 횟수도 한 번 그대로입니다 |
| 알아챌 것 | 기다리지 않고 저장한 가격으로 비교합니다 |
| 요구사항 | R1. 서비스는 [시장](../market-service/README.md), 터미널은 1번 |

### 장면 2. 사이즈를 잘못 알아봤을 때

260 칸과 265 칸을 나란히 두고, 가격이 어느 칸에 있는지 봅니다. 수집, 교체, 시장이 주고받는 메시지도 차례로 보여 줍니다.

| | 첫 번째 | 두 번째 |
|---|---|---|
| 질문 | 265에 새로 쓰면, 260에 잘못 쓴 가격은 사라지는가? | 옮기는 도중에 260이 맞았다고 밝혀지면? |
| 시작 | 260으로 보고 10만 원을 썼습니다 | 가격을 265로 옮겼고, 아직 비교하기 전입니다 |
| 누르는 것 | **265로 바로잡기** | **다시 260으로 밝혀짐** |
| 달라지는 것 | 260 칸의 가격이 지워지고 265 칸에 나타납니다 | 수집이 "그 뒤에 다시 식별했습니다"라고 답하고, 265 칸이 지워지고 260 칸이 되살아납니다 |
| 알아챌 것 | 가격을 다시 수집하지 않고, 교체만 새로 시작해 옮깁니다 | 알리기 전에 확인하고, 아니면 되돌립니다 |
| 요구사항 | R3 | R4 |

서비스는 [수집](../collection-service/README.md), [교체](../replacement-service/README.md), [시장](../market-service/README.md)이고, 터미널은 3번입니다. 터미널에는 아직 첫 번째 질문만 있습니다.

### 장면 3. 같은 상품을 두 회원이 볼 때

| | |
|---|---|
| 질문 | 같은 상품인데 왜 한 명에게만 알림이 오는가? |
| 시작 | 구매가와 판매가가 모두 12만 원이라 남지 않습니다. A는 5천 원까지 할인받고, B는 할인이 없습니다. 최소 수익은 둘 다 5천 원입니다 |
| 누르는 것 | **5천 원, 1만 6천 원 할인 추가하기** |
| 달라지는 것 | 가장 좋은 할인으로 1만 6천 원이 남아 회원별로 계산합니다. A의 수익은 5천 원, B는 0원이고, A의 알림함에만 알림이 옵니다 |
| 그대로인 것 | 누르기 전에는 계산한 회원이 없습니다 |
| 알아챌 것 | 상품을 먼저 고르고, 회원마다 다시 계산합니다 |
| 요구사항 | R5, R6. 서비스는 [회원별 알림](../notification-service/README.md), 터미널은 4번 |

### 보여 주지 않는 것

R2(유효기간)와 R7(실패한 회원만 다시 처리)은 장면으로 만들지 않고 [테스트](testing.md)로 확인합니다. 누르고 바뀌는 것보다 바뀌지 않는 것이 중요해, 장면이 늘수록 앞의 세 가지가 흐려지기 때문입니다.

## 실행

JDK 21만 있으면 됩니다. 처음에는 의존성을 받고 빌드하므로 잠시 걸립니다.

```sh
java Demo.java         # 번호를 골라 하나씩
java Demo.java cases   # 여섯 상황을 차례로
```

가격을 바꿔 가며 보려면 노트북을 엽니다. JDK 21과 [uv](https://docs.astral.sh/uv/)가 필요합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

## 터미널의 업무 상황

회원 A는 할인을 받을 수 있고 B는 받을 수 없습니다. 최소 수익은 둘이 같아, 결과가 다르면 할인 때문입니다.

| | 질문 | 상황 | 결과 | 이유 |
|---|---|---|---|---|
| 1 | 구매가만 바뀌었는데 판매가도 다시 조회해야 하는가? | 판매가 15만 원을 한 번 수집하고, 구매가가 12만 원에서 10만 원으로 바뀝니다 | 같은 판매가로 차액 3만 원, 5만 원이 나옵니다. 유효기간이 끝난 구매가는 저장돼 있어도 비교하지 않습니다 | 외부 응답을 기다리는 사이 수익 기회를 놓칠 것이라고 생각했습니다. 그래서 저장한 가격끼리 비교하고, 오래된 가격은 유효기간으로 걸러 내게 했습니다 |
| 2 | 지난 가격을 취소하면 먼저 반영된 새 가격도 사라지는가? | 반영한 가격이 최신인지 확인하기 전에 새 가격이 도착합니다 | 새 가격이 이미 반영됐으면 그대로 두고, 아니면 이전 가격으로 되돌립니다. 되돌린 가격은 비교에서 뺍니다 | 보낸 알림은 취소할 수 없기 때문에 틀린 수익을 알리지 않는 것을 중요하게 봤습니다. [가격 반영과 취소](saga.md) |
| 3 | 260으로 본 신발이 265였다면, 이미 반영한 가격은 어떻게 되는가? | 구매가의 사이즈를 260에서 265로 고칩니다 | 260에서는 빠지고 265로 비교합니다. 이미 기록한 260의 차액은 남습니다 | 상품을 잘못 알아보는 일이 계속 생길 것이라고 예상했습니다. 그래서 가격을 다시 수집하지 않고 새 교체를 시작하게 했습니다 |
| 4 | 같은 상품인데 왜 회원마다 결과가 다른가? | 구매가와 판매가가 모두 12만 원이고, 할인은 5천 원과 1만 6천 원입니다. A는 5천 원까지 쓸 수 있습니다 | 가장 좋은 할인으로는 1만 6천 원이 남지만, A의 수익은 5천 원이고 B는 0원입니다. A에게만 알립니다 | 할인이 회원마다 다르기 때문에, 자기에게도 남는 상품만 알리는 것을 중요하게 봤습니다 |

## 터미널의 기술 상황

| | 질문 | 상황 | 결과 | 이유 |
|---|---|---|---|---|
| 5 | 한 명이 실패하면 모두 다시 처리해야 하는가? | B의 알림을 저장할 때만 실패하게 합니다 | A의 알림은 남고 B만 다시 계산합니다 | 한 회원의 실패가 다른 회원의 알림을 늦추면 안 된다고 판단했습니다 |
| 6 | 전송에 실패하면 이미 받은 회원에게도 다시 보내는가? | A의 첫 전송만 실패하게 합니다 | 다음 전송에서 A에게만 다시 보냅니다 | 전송에 실패해도 회원이 알림을 놓치지 않아야 한다고 봤습니다. 그래서 보낼 알림을 저장해 두고 실패한 것만 다시 보내게 했습니다 |

## 그 판단이 없다면

상황마다 판단을 빼면 무엇이 잘못되는지와, 그 판단을 하는 코드입니다.

| | 없다면 | 코드 |
|---|---|---|
| 1 | 매번 판매가까지 다시 조회해야 하고, 응답을 기다리는 사이 구매가가 또 바뀔 수 있습니다. 유효기간을 보지 않으면 이미 만료된 10만 원으로 50,000원이 남는다고 알립니다. | 시장: [ComparisonDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare` |
| 2 | 누가 쓴 가격인지 보지 않고 되돌리면, 먼저 반영된 12만 원까지 지워집니다. 다시 확인하지 않으면, 13만 원이 나온 뒤에도 12만 원으로 계산해 10,000원을 더 남는다고 알립니다. | 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement`<br/>교체: [ReplacementApprovalSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)의 `rollback`<br/>시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate` |
| 3 | 265 신발의 구매가를 260 신발의 판매가와 계속 비교해, 살 수 없는 사이즈로 알립니다. | 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `updateItem`<br/>시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `createUpdate` |
| 4 | 가장 좋은 할인으로 구한 16,000원을 그대로 알리면, A에게는 11,000원을 부풀리고 B에게는 남지 않는 상품을 알립니다. | 회원별 알림: [PurchaseOffer](../notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java)의 `screeningPriceWon`<br/>회원별 알림: [NotificationApplicationService](../notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java)의 `evaluateCurrent` |
| 5 | B의 실패로 A의 알림까지 사라지고, 두 명을 모두 다시 계산합니다. | 회원별 알림: [NotificationApplicationService](../notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java)의 `evaluateCurrent` |
| 6 | 실패를 남기지 않으면 A는 알림을 받지 못하고, 모두 다시 보내면 B는 같은 알림을 두 번 받습니다. | 회원별 알림: [DeliveryOutboxScheduler](../notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/outbox/DeliveryOutboxScheduler.java)의 `deliverPending` |

확인하는 테스트의 이름은 실행 결과의 마지막 줄에 나옵니다. 모두 [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)에 있습니다.

## 값을 바꿔 실행하기

메뉴 없이 값을 직접 넣을 수도 있습니다. 금액은 원 단위입니다.

| 명령 | 확인하는 것 |
|---|---|
| `java Demo.java integrated 120000 164999` | 구매 기준가와 판매가를 넣고 회원별 알림까지 봅니다. 판매가가 1원만 높으면 A의 최소 수익을 채웁니다 |
| `java Demo.java late 100000 120000 150000` | 첫 구매가의 확인이 늦어지는 사이 새 구매가가 먼저 반영됩니다 |
| `java Demo.java restore 100000 120000 150000` | 새 구매가를 취소하고 첫 구매가로 되돌립니다 |
| `java Demo.java markets 100000 120000 150000` | 구매시장 두 곳의 가격을 서로 덮어쓰지 않습니다 |
| `java Demo.java member 5000 50000 0 1` | A의 할인, B의 최소 수익, C의 구독 여부, A의 상황(1은 첫 전송 실패)을 넣습니다 |
