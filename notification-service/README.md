# 회원별 알림

시장이 찾은 상품이 **이 회원에게도 남는지** 계산하고, 알릴지 판단합니다.

## 나온 이유

할인이 회원마다 다르기 때문에, 회원이 자기에게도 남는 상품만 받는 것을 중요하게 봤습니다. 모든 상품을 회원마다 계산하기는 어렵다고 판단해, **시장이 고른 상품만 넘겨받아** 회원 한 명씩 다시 계산하게 했습니다.

## 상품을 고를 때와 계산할 때 할인이 다른 이유

상품을 고를 때는 가장 좋은 할인을 씁니다. 그래야 누구에게든 남을 수 있는 상품을 놓치지 않습니다. 하지만 그 할인을 모든 회원이 쓸 수 있는 것은 아니므로, 계산할 때는 원래 구매가에서 그 회원이 쓸 수 있는 할인만 뺍니다.

```mermaid
sequenceDiagram
    participant M as 시장
    participant Q as 계산 요청
    participant E as 회원별 판단
    participant D as 전송

    M->>Q: 남는 상품
    Q->>Q: 구독한 회원마다 저장
    loop 회원 한 명씩, 한 트랜잭션
        Q->>E: 이 회원이 쓸 수 있는 할인으로 계산
        E->>E: 구독과 최소 수익으로 판단
        E->>E: 판단, 알림, 계산 완료를 함께 저장
    end
    E->>D: 저장한 알림 전송
    D->>D: 성공한 것만 완료
```

알리지 않을 때는 이유를 남깁니다. 구독 해제, 수익 없음, 최소 수익 미달, 보낼 곳 없음 순서로 확인해 처음 걸린 것을 적습니다.

- 계산과 저장: [NotificationApplicationService](notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java)의 `evaluateCurrent`
- 판단: [Member](notification-domain/notification-domain-core/src/main/java/demo/personal/domain/Member.java)의 `decideNotification`
- 테스트: [NotificationConfigurationTest](notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java)의 `rollsBackOnlyTheMemberWhoseDeliveryCannotBeStored`
- 직접 보기: `java Demo.java`의 4번부터 6번
