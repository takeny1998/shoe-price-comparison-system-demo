# 회원별 알림

신발 가격비교 시스템은 푸는 문제에 따라 네 서비스로 나뉩니다. 회원별 알림은 **시장이 찾은 상품이 이 회원에게도 남는지 계산하고, 알릴지 판단합니다.**

`notification-service` · [전체 소개](../README.md)

## 나온 이유

[문제를 나눈 과정](../README.md#문제를-나눈-과정)의 마지막 단계입니다.

같은 상품도 쓸 수 있는 할인에 따라 누구에게는 남고 누구에게는 남지 않습니다. 그래서 회원이 **자기에게도 남는 상품만 받는 것을 중요하게 봤습니다.**

- 모든 상품을 회원마다 계산하면 회원이 늘수록 계산이 너무 많아진다고 봤습니다.
- 평균적인 할인으로 미리 고르면, 더 좋은 할인을 쓰는 회원에게 남는 상품을 놓친다고 생각했습니다.

그래서 **가장 좋은 할인으로 남는 상품만 넘겨받아**, 회원마다 실제로 쓸 수 있는 할인으로 다시 계산하게 했습니다. 지난 가격을 되돌리는 일은 시장에서 끝나, 여기서는 되돌리지 않습니다.

## 문제별 모델

| 문제 | 푸는 모델 | 지킬 것 |
|---|---|---|
| 상품을 고르는 할인과 회원의 할인이 다르면? | [구매 조건](#계산-quoterequest)이 둘을 따로 구합니다 | 회원 수익은 회원이 쓸 수 있는 할인으로만 계산합니다 |
| 한 회원이 실패하면 모두 다시 해야 하나? | [계산 요청](#계산-quoterequest)을 회원마다 하나씩 저장합니다 | 끝난 회원은 다시 계산하지 않습니다 |
| 왜 알리지 않았는지 알 수 있나? | [판단](#판단-notification)이 처음 걸린 이유를 남깁니다 | 알리지 않은 것도 기록합니다 |
| 전송이 실패하면 알림을 놓치나? | [보낼 알림](#전송-outbox)을 저장해 두고 성공할 때까지 보냅니다 | 판단과 보낼 알림을 함께 저장합니다 |

## 요구사항

- 가장 좋은 할인으로도 남지 않는 상품은 회원마다 계산하지 않습니다. ([R5](../docs/requirements.md#3-요구사항))
- 쓸 수 있는 할인으로 계산해, 회원이 정한 최소 수익 이상일 때만 알립니다. ([R6](../docs/requirements.md#3-요구사항))
- 한 회원의 실패가 다른 회원을 막지 않고, 실패한 알림은 사라지지 않습니다. ([R7](../docs/requirements.md#3-요구사항))

결제수단, 쿠폰, 회원등급의 실제 할인 규칙은 만들지 않고 정해진 금액의 할인으로 대신합니다.

## 모델

```mermaid
classDiagram
    direction LR
    class Opportunity["기회 Opportunity"] {
        buyingWon: 가장 좋은 할인의 구매가
        sellingWon: 판매가
    }
    class QuoteRequest["계산 요청 QuoteRequest"] {
        memberId: 회원
        discountWon: 할인 한도
    }
    class PurchaseOffer["구매 조건 PurchaseOffer"] {
        baseWon: 할인 전 구매가
        discounts: 나온 할인들
    }
    class Member["회원 Member"] {
        subscribed: 구독하는가
        minimumProfitWon: 최소 수익
    }
    class Notification["판단 Notification"] {
        quote: 실구매가와 수익
        decision: 알림 또는 이유
    }
    Opportunity "1" <-- "*" QuoteRequest : 회원마다 하나
    QuoteRequest ..> PurchaseOffer : 쓸 수 있는 할인을 고른다
    QuoteRequest "1" <-- "0..1" Notification : 계산이 끝나면 남긴다
    Notification ..> Member : 기준과 대조한다
```

## 처리 과정

```mermaid
sequenceDiagram
    participant M as 시장
    participant Q as 계산 요청
    participant J as 판단
    participant D as 전송
    M-)Q: 가장 좋은 할인으로 남는 상품
    Q->>Q: 구독한 회원마다 저장
    loop 회원 한 명씩, 한 트랜잭션
        Q->>J: 이 회원이 쓸 수 있는 할인으로 계산
        J->>J: 판단, 보낼 알림, 계산 완료를 함께 저장
    end
    D->>D: 저장한 알림 전송, 성공한 것만 완료
```

## 계산 `QuoteRequest`

상품 하나를 회원 한 명에게 계산하는 일입니다. 구매가 12만 원, 판매가 12만 원이고 할인이 5천 원과 1만 6천 원일 때입니다.

| | 쓰는 할인 | 실구매가 | 수익 |
|---|---|---|---|
| 상품을 고를 때 | 가장 좋은 1만 6천 원 | 104,000원 | 16,000원 |
| 회원 A(한도 5천 원) | 5천 원 | 115,000원 | 5,000원 |
| 회원 B(할인 없음) | 없음 | 120,000원 | 0원 |

### 핵심 불변식

- **이미 접수한 상품의 가격은 바뀌지 않습니다.** 같은 번호로 다른 가격이 오면 거절합니다. (INV-9)
- **수익은 그 회원의 할인과 실구매가로 다시 맞춰 봅니다.** 맞지 않는 계산은 저장하지 않습니다. (INV-11)
- **같은 상품을 여러 번 접수해도 계산은 늘지 않습니다.** (INV-13)

## 판단 `Notification`

알리지 않을 이유를 순서대로 보고, 처음 걸린 것을 남깁니다.

```mermaid
flowchart LR
    S((" ")) --> A{"구독 중?"}
    A -->|"[예]"| B{"남는가?"}
    B -->|"[예]"| C{"최소 수익<br/>이상?"}
    C -->|"[예]"| D{"보낼 곳이<br/>있나?"}
    D -->|"[예]"| OK(["알림 저장"]) --> E(((" ")))
    A & B & C & D -->|"[아니오]"| NO(["이유 저장"]) --> E
    style S fill:#4b5b73,stroke:#4b5b73
    style E fill:#4b5b73,stroke:#4b5b73
```

### 핵심 불변식

- **끝난 판단을 덮어쓰지 않고, 알리기로 한 것만 보냅니다.** (INV-12)

## 전송 outbox

보낼 알림을 판단과 같은 트랜잭션에 저장합니다. 전송에 실패하면 그 알림만 남아 다음에 다시 보내고, 이미 받은 회원에게는 보내지 않습니다. 실제 메신저로 보내지는 않고 보낸 것으로 기록합니다.

## 코드와 테스트

| 판단 | 코드 | 테스트 |
|---|---|---|
| 할인 고르기 | [PurchaseOffer](notification-domain/notification-domain-core/src/main/java/demo/notification/domain/valueobject/PurchaseOffer.java)의 `screeningPriceWon`, `bestDiscountWithin` | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)의 `INV_11_최대_할인이_같아도_A가_쓸_수_있는_할인이_없으면_알리지_않는다` |
| 남는 상품 접수 | [ProfitFoundMemoryListener](notification-messaging/src/main/java/demo/notification/messaging/listener/memory/ProfitFoundMemoryListener.java)의 `receive` | [NotificationConfigurationTest](notification-container/src/test/java/demo/notification/container/NotificationConfigurationTest.java)의 `INV_13_남는_상품을_알리는_메시지가_다시_와도_회원마다_한_번만_계산한다` |
| 알릴지 판단 | [Member](notification-domain/notification-domain-core/src/main/java/demo/notification/domain/entity/Member.java)의 `decideNotification` | [NotificationDomainServiceTest](notification-domain/notification-domain-core/src/test/java/demo/notification/domain/NotificationDomainServiceTest.java) |
| 회원 한 명씩 저장 | [NotificationApplicationServiceImpl](notification-domain/notification-application-service/src/main/java/demo/notification/application/NotificationApplicationServiceImpl.java)의 `evaluateCurrent` | [NotificationConfigurationTest](notification-container/src/test/java/demo/notification/container/NotificationConfigurationTest.java)의 `INV_12_앞_회원의_저장이_실패해도_뒤_회원을_계산하고_실패한_회원만_다시_계산한다` |
| 끝난 판단 덮어쓰지 않기 | [InsertOnceEntity](notification-data-access/src/main/java/demo/notification/dataaccess/entity/InsertOnceEntity.java) | [NotificationStorageTest](notification-container/src/test/java/demo/notification/container/NotificationStorageTest.java)의 `INV_12_같은_요청이나_판단을_다시_저장하면_덮어쓰지_않고_실패한다` |

[시연 노트북](../demo.ipynb)의 4번부터 6번에서 볼 수 있습니다.
