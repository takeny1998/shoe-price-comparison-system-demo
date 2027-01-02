# 시연

상황 여섯 개를 직접 실행하며 설계를 확인합니다. README와 터미널, [노트북](../demo.ipynb)이 같은 번호를 씁니다.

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

## 업무 상황

회원 A는 할인을 받을 수 있고 B는 받을 수 없습니다. 최소 수익은 둘이 같아, 결과가 다르면 할인 때문입니다.

| | 질문 | 상황 | 결과 | 이유 |
|---|---|---|---|---|
| 1 | 구매가만 바뀌었는데 판매가도 다시 조회해야 하는가? | 판매가 15만 원을 한 번 수집하고, 구매가가 12만 원에서 10만 원으로 바뀝니다 | 같은 판매가로 차액 3만 원, 5만 원이 나옵니다. 유효기간이 끝난 구매가는 저장돼 있어도 비교하지 않습니다 | 외부 응답을 기다리는 사이에도 가격은 바뀝니다. 저장한 가격끼리 비교하고, 오래된 가격은 유효기간으로 걸러 냅니다 |
| 2 | 맞는 사이즈에 새로 쓰면, 잘못 쓴 가격은 저절로 사라지는가? | 260으로 보고 반영한 신발이 265였다고 밝혀집니다. 반대로 맞게 본 260이 265로 잘못 바뀌기도 합니다 | 틀린 사이즈는 지우고 맞는 사이즈로 옮깁니다. 잘못 바뀐 것은 취소해 두 사이즈를 모두 되돌립니다 | 새로 쓰기만 하면 틀린 사이즈의 가격이 남습니다. [가격 반영과 취소](saga.md) |
| 3 | 지난 가격을 취소하면 먼저 반영된 새 가격도 사라지는가? | 10만 원을 확인하기 전에 새로 수집한 12만 원이 먼저 반영됩니다 | 10만 원을 취소해도 12만 원은 그대로 둡니다 | 되돌리는 사이에도 가격은 앞으로 나아갑니다 |
| 4 | 같은 상품인데 왜 회원마다 결과가 다른가? | 구매가와 판매가가 모두 12만 원이고, 할인은 5천 원과 1만 6천 원입니다. A는 5천 원까지 쓸 수 있습니다 | 가장 좋은 할인으로는 1만 6천 원이 남지만, A의 수익은 5천 원이고 B는 0원입니다. A에게만 알립니다 | 가장 좋은 할인으로 상품을 먼저 골라 계산을 줄이고, 수익은 각자 쓸 수 있는 할인으로 다시 계산합니다 |

## 기술 상황

| | 질문 | 상황 | 결과 | 이유 |
|---|---|---|---|---|
| 5 | 한 명이 실패하면 모두 다시 처리해야 하는가? | B의 알림을 저장할 때만 실패하게 합니다 | A의 알림은 남고 B만 다시 계산합니다 | 회원 전체를 한 트랜잭션으로 묶으면 한 명의 실패로 모두 되돌아갑니다 |
| 6 | 전송에 실패하면 이미 받은 회원에게도 다시 보내는가? | A의 첫 전송만 실패하게 합니다 | 다음 전송에서 A에게만 다시 보냅니다 | 보낼 알림을 저장해 두고 전송에 성공한 것만 완료로 바꿉니다 |

## 그 판단이 없다면

상황마다 판단을 빼면 무엇이 잘못되는지와, 그 판단을 하는 코드입니다.

| | 없다면 | 코드 |
|---|---|---|
| 1 | 매번 판매가까지 다시 조회해야 하고, 응답을 기다리는 사이 구매가가 또 바뀔 수 있습니다. 유효기간을 보지 않으면 이미 만료된 10만 원으로 50,000원이 남는다고 알립니다. | 시장: [ComparisonDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare` |
| 2 | 260에 남은 가격으로, 살 수 없는 사이즈를 계속 알립니다. 되돌리지 않으면 265에 틀린 가격이 남고, 260의 맞는 가격은 사라집니다. | 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement`<br/>교체: [ReplacementApprovalSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)의 `rollback`<br/>시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate` |
| 3 | 무조건 되돌리면, 방금 반영된 12만 원까지 지워집니다. | 시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate` |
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
