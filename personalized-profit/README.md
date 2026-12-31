# 회원별 수익 계산과 알림

최대 할인으로 후보를 고른 뒤 회원별 수익을 다시 계산한다. [선별](notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/PurchaseOffer.java)에는 모든 할인을 고려한다. [회원 견적](notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13)은 최신 구매 기준가와 할인 목록, 최초 요청의 한도, 후보의 판매가를 사용한다. 구독과 최소 수익은 평가할 때 확인한다.

[모델과 처리 순서](notification-service/README.md) · [메서드별 판정과 시험](../docs/domain/notification.md)

[노트북](../demo.ipynb) 2절과 `java Demo.java cases`에서 같은 할인 목록 두 가지를 비교한다. 아래 명령은 구매가와 회원 할인액을 직접 지정해 비교하는 단독 시나리오다.

```sh
java Demo.java member
```

A는 할인 후 수익이 55,000원이라 알림을 받는다. B는 기준에 미달한다. 구독하지 않은 C는 계산에서 빠진다.

세 번째 값인 C의 구독 설정을 `0`에서 `1`로 바꾸면 A와 C가 알림을 받는다.

```sh
java Demo.java member 5000 60000 1 0
```

[두 실행의 출력](../docs/replay.md#회원별-계산) · [계산 대상](notification-service/notification-data-access/src/main/java/demo/personal/dataaccess/JdbcMemberRepository.java#L36) · [회원별 판정](notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/Member.java#L16) · [실패와 재처리 시험](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L337)

<picture>
  <source media="(max-width: 800px)" srcset="../docs/member-activity.svg">
  <img alt="구독자만 견적을 요청하고, 응답을 받으면 현재 구독과 최소 수익을 기준으로 전달을 결정한다." src="../docs/member-components.svg">
</picture>

[한 회원의 처리 과정](../docs/member-activity.svg) · [모듈별 책임과 호출 경로](../docs/member-components.svg)

설정을 바꿔가며 비교하려면 `java Demo.java 7`로 시작한다. 다음 실험도 **7번**을 고르면 다시 빌드하지 않는다.

|바꾸는 값|확인할 결과|
|---|---|
|B 최소 수익 `40000`|B도 전달|
|A 상황 `2`|견적은 계산했지만 A에게 전달하지 않음|
|B 기준 `50000`, A 상황 `3`|[A의 할인은 요청 당시 5천 원, 최소 수익은 새 기준 6만 원](../docs/replay.md#견적을-기다리는-동안-설정이-바뀌면). B만 전달|

7번은 구매가 10만 원, 판매가 15만 원으로 고정한다. **두 가격을 바꾸려면 [10번](../docs/replay.md#같은-가격으로-회원별-수익-비교)**을 고른다. [중계 코드](../demo/src/main/java/demo/ProfitRelay.java)가 저장된 두 가격과 차액 번호를 넘긴다. 개인화는 [공개할 양수 차액이 있을 때만](notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/MemberApplicationService.java#L56) 견적을 요청한다.

할인은 정액으로 한정한다. 단독 실행 기본값에서는 회원 3명 중 **2명만 계산하고 1명에게 전달한다.**

|회원|수익과 최소 기준|판정|
|---|---|---|
|A|55,000원 ≥ 50,000원|전달|
|B|50,000원 < 60,000원|미달|
|C|계산 생략|미구독|

## 견적 요청과 응답 사이에 회원 설정이 바뀌는 경우

1. [요청](notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/MemberApplicationService.java#L47) 시점의 구독자 중 아직 접수하지 않은 회원만 선택한다. 기회와 회원을 키로 [할인액을 저장](notification-service/notification-data-access/src/main/java/demo/personal/dataaccess/JdbcQuoteRequestOutbox.java#L20)한다. [같은 기회에 다른 가격을 보내면](notification-service/notification-domain/notification-application-service/src/test/java/demo/personal/application/MemberApplicationServiceTest.java#L50) 새 회원의 요청도 거절한다.
2. [견적 계산](notification-service/notification-domain/notification-domain-core/src/main/java/demo/personal/domain/QuoteRequest.java#L13)에는 저장한 할인액을 적용한다. 구매가를 초과한 할인은 해당 회원의 견적만 거절한다.
3. [응답 처리](notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java#L44) 시점에 회원을 다시 읽는다. 대기 중 구독을 해제하면 [계산된 수익이 기준 이상이어도 발송하지 않는다](notification-service/notification-domain/notification-domain-core/src/test/java/demo/personal/domain/NotificationDecisionTest.java#L30).

**회원별 트랜잭션**에서 평가 결과, 적격 회원의 전달 요청, 견적 처리 완료를 함께 저장한다. [B의 전달 요청 저장을 실패시키는 시험](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L337)에서 A는 확정되고 B만 미처리로 남는다. [견적 완료 기록에 실패해도](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L368) 해당 회원의 평가와 전달 요청이 함께 취소된다.

[요청하지 않은 회원의 응답](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L209)은 평가하지 않는다. 같은 견적의 응답이 다시 오면 처음 저장한 판정을 반환한다. [판정 후 최소 수익을 낮추면 다음 기회부터 적용한다](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L468).

## 계산 거절과 전달 실패의 재시도 범위

A의 첫 전송은 실패하도록 설정한다. 두 번째 실행에서는 A의 할인액만 구매가보다 1원 높인다.

```sh
java Demo.java member 5000 50000 0 1
java Demo.java member 100001 50000 0 1
```

|A 할인액|처리 순서|
|---|---|
|5,000원|A 실패 → B 완료 → A 완료|
|100,001원|[A 견적 거절](../demo/src/test/java/demo/personal/demo/DemoApplicationTest.java#L132) → B만 완료|

[전달 처리기](notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/outbox/DeliveryOutboxScheduler.java#L23)는 [모의 전송](notification-service/notification-messaging/src/main/java/demo/personal/messaging/SimulatedDeliveryPublisher.java#L19)에 성공한 요청만 완료한다. [실패](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L382)하거나 [전송 중 예외](notification-service/notification-domain/notification-application-service/src/test/java/demo/personal/application/outbox/DeliveryOutboxSchedulerTest.java#L29)가 발생한 요청은 다음 전송 때 다시 시도한다. [같은 회원과 금액이라도 기회가 다르면 별개로 처리한다](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L443).

[조립 코드](notification-service/notification-container/src/main/java/demo/personal/container/NotificationConfiguration.java#L43) · [저장 구조](notification-service/notification-data-access/src/main/resources/notification.sql) · [요청 중단 후 이어서 접수](notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L307)

[회원 단독 실행](../demo/src/main/java/demo/personal/demo/DemoApplication.java) · [출력 시험](../demo/src/test/java/demo/personal/demo/DemoApplicationTest.java) · [통합 실행 시험](../demo/src/test/java/demo/NotebookTest.java)

모의 전송은 평가 트랜잭션 밖에서 일어난다. 전송 성공과 완료 기록 사이에 장애가 생기면 중복 발송될 수 있다. [전체 경계와 한계](../docs/architecture.md)
