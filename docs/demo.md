# 시연

가격이 들어온 뒤 서비스들이 어떻게 판단하는지 **Jupyter 노트북**으로 보여 줍니다. 이 시스템에는 회원이 누르는 기능보다 들어온 가격을 알아서 판단하는 흐름이 중요하기 때문에, 화면을 만들지 않고 값을 바꿔 실행할 수 있게 했습니다.

## 실행

설치하지 않아도 [demo.ipynb](../demo.ipynb)에 저장된 결과를 볼 수 있습니다. 값을 바꿔 실행하려면 JDK 21과 [uv](https://docs.astral.sh/uv/)가 필요합니다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

첫 셀이 데모를 빌드하고 서비스를 띄웁니다. 셀마다 나오는 요청과 응답을 펼치면 서비스가 실제로 돌려준 값이 보입니다.

JDK만 있으면 터미널에서도 같은 여섯 상황을 볼 수 있습니다.

```sh
java Demo.java         # 번호를 골라 하나씩
java Demo.java cases   # 여섯 상황을 차례로
```

## 업무 상황

회원 A는 할인을 받을 수 있고 B는 받을 수 없습니다. 최소 수익은 둘이 같아, 결과가 다르면 할인 때문입니다.

| | 상황 | 확인하는 것 | 결과 | 이유 | 요구사항 |
|---|---|---|---|---|---|
| 1 | 판매가 15만 원을 한 번 수집하고, 구매가가 12만 원에서 10만 원으로 바뀝니다 | 판매가를 다시 수집하지 않고 비교하는가. 유효기간이 끝난 가격은 빠지는가 | 차액 3만 원, 5만 원이 나옵니다. 만료된 구매가는 저장돼 있어도 비교하지 않습니다 | 외부 응답을 기다리는 사이 수익 기회를 놓칠 것이라고 생각했습니다 | R1, R2 |
| 2 | 반영한 가격을 확인하기 전에 새 가격이 도착합니다 | 지난 가격만 취소하고 새 가격은 남기는가 | 새 가격이 이미 있으면 그대로 두고, 아니면 이전 가격으로 되돌립니다 | 보낸 알림은 취소할 수 없기 때문에 틀린 수익을 알리지 않는 것을 중요하게 봤습니다. [가격 반영과 취소](saga.md) | R4 |
| 3 | 260 사이즈로 본 구매가를 265로 고칩니다. 확인하기 전에 다시 260으로 고치기도 합니다 | 틀린 사이즈의 가격까지 지우는가. 도중에 또 바뀌면 되돌리는가 | 260에서 지우고 265로 옮깁니다. 도중에 바뀌면 265를 지우고 260으로 되돌립니다 | 상품을 잘못 알아보는 일이 계속 생길 것이라고 예상했습니다 | R3, R4 |
| 4 | 구매가와 판매가가 모두 12만 원이고, 할인은 5천 원과 1만 6천 원입니다 | 쓸 수 있는 할인에 따라 알릴 회원이 달라지는가 | 가장 좋은 할인으로 1만 6천 원이 남아 계산을 시작하고, 5천 원이 남는 A에게만 알립니다 | 자기에게도 남는 상품만 알리는 것을 중요하게 봤습니다 | R5, R6 |

## 기술 상황

| | 상황 | 확인하는 것 | 결과 | 이유 | 요구사항 |
|---|---|---|---|---|---|
| 5 | B의 알림을 저장할 때만 실패하게 합니다 | 한 회원의 실패가 다른 회원에게 번지지 않는가 | A의 알림은 남고 B만 다시 계산합니다 | 한 회원의 실패가 다른 회원의 알림을 늦추면 안 된다고 판단했습니다 | R7 |
| 6 | A의 첫 전송만 실패하게 합니다 | 실패한 알림만 다시 보내는가 | 다음 전송에서 A에게만 다시 보냅니다 | 전송에 실패해도 회원이 알림을 놓치지 않아야 한다고 봤습니다 | R7 |

## 그 판단이 없다면

상황마다 판단을 빼면 무엇이 잘못되는지와, 그 판단을 하는 코드입니다.

| | 없다면 | 코드 |
|---|---|---|
| 1 | 매번 판매가까지 다시 조회해야 하고, 응답을 기다리는 사이 구매가가 또 바뀔 수 있습니다. 유효기간을 보지 않으면 이미 만료된 10만 원으로 50,000원이 남는다고 알립니다. | 시장: [ComparisonDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)의 `compare` |
| 2 | 누가 쓴 가격인지 보지 않고 되돌리면, 먼저 반영된 12만 원까지 지워집니다. 다시 확인하지 않으면, 13만 원이 나온 뒤에도 12만 원으로 계산해 10,000원을 더 남는다고 알립니다. | 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement`<br/>교체: [ReplacementApprovalSaga](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)의 `rollback`<br/>시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `cancelUpdate` |
| 3 | 265 신발의 구매가를 260 신발의 판매가와 계속 비교해, 살 수 없는 사이즈로 알립니다. | 수집: [CollectionDomainServiceImpl](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `updateItem`<br/>시장: [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)의 `createUpdate` |
| 4 | 가장 좋은 할인으로 구한 16,000원을 그대로 알리면, A에게는 11,000원을 부풀리고 B에게는 남지 않는 상품을 알립니다. | 회원별 알림: [PurchaseOffer](../notification-service/notification-domain/notification-domain-core/src/main/java/demo/notification/domain/valueobject/PurchaseOffer.java)의 `screeningPriceWon`<br/>회원별 알림: [NotificationApplicationService](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/NotificationApplicationService.java)의 `evaluateCurrent` |
| 5 | B의 실패로 A의 알림까지 사라지고, 두 명을 모두 다시 계산합니다. | 회원별 알림: [NotificationApplicationService](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/NotificationApplicationService.java)의 `evaluateCurrent` |
| 6 | 실패를 남기지 않으면 A는 알림을 받지 못하고, 모두 다시 보내면 B는 같은 알림을 두 번 받습니다. | 회원별 알림: [DeliveryOutboxScheduler](../notification-service/notification-domain/notification-application-service/src/main/java/demo/notification/application/outbox/scheduler/DeliveryOutboxScheduler.java)의 `deliverPending` |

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
