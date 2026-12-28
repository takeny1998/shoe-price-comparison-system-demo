# 누구에게 알릴까?

저장소 루트에서 `java Demo.java`를 실행하고 **7번**을 고른다. 처음에는 Enter로 기본값 네 개를 쓴다. 다시 7번을 고르고 이번에는 C의 구독만 `1`로 바꾼다.

[두 실행의 출력](../docs/replay.md#회원별-계산) · [계산 대상 선택](application/src/main/java/demo/personal/application/QuoteRequests.java#L16) · [알림 판단](domain/src/main/java/demo/personal/domain/NotificationDecision.java#L6)

<picture>
  <source media="(max-width: 600px)" srcset="../docs/member-activity.svg">
  <img alt="구독자만 견적을 요청하고, 응답을 받으면 현재 구독과 최소 수익을 기준으로 전달을 결정한다." src="../docs/member-components.svg">
</picture>

[한 회원의 처리 과정](../docs/member-activity.svg) · [모듈 사이의 정보 흐름](../docs/member-components.svg)

|바꾸는 값|확인할 결과|
|---|---|
|B 최소 수익 `40000`|B도 전달|
|B 기준 `40000`, A 상황 `1`|B가 먼저 전달되고 A만 다시 시도|
|A 할인 `100001`, B 기준 `50000`, A 상황 `1`|A는 구매가보다 할인이 커서 견적 거절. B만 전달하고 재시도 표시 없음|
|A 상황 `2`|견적은 계산했지만 A에게 전달하지 않음|
|B 기준 `50000`, A 상황 `3`|[A의 할인은 요청 당시 5천 원, 최소 수익은 새 기준 6만 원](../docs/replay.md#견적을-기다리는-동안-설정이-바뀌면). B만 전달|

7번은 구매가 10만 원, 판매가 15만 원으로 고정한다. **두 가격을 바꾸려면 [10번](../docs/replay.md#같은-가격으로-회원별-수익-비교)**을 고른다. [실행기](../Demo.java#L44)가 같은 값을 두 프로젝트에 따로 입력한다. 개인화 예제는 [공개할 양수 차액이 있을 때만](demo/src/main/java/demo/personal/demo/DemoApplication.java#L57) 견적을 요청한다.

시장 가격이 바뀔 때마다 결제수단 20종, 쿠폰 30종, 회원등급 9단계를 모두 조합하면 기회 하나에 후보가 5,400개다. 실제 구독자가 그중 몇 가지 조건만 사용한다면 어떻게 될까? 여기서는 가격 두 개를 공통으로 두고, **구독자에게 필요한 견적만 요청한다.** 예제에서는 혜택을 정액 할인 하나로 단순화했다.

|회원|할인 후 수익|최소 수익|판정|
|---|---:|---:|---|
|A|55,000원|50,000원|전달|
|B|50,000원|60,000원|미달|
|C|계산 생략|30,000원|미구독|

A는 구매가에서 5천 원을 뺀 9만 5천 원을 낸다. 판매가 15만 원과의 차이는 5만 5천 원이다. B는 할인이 없어 5만 원이 남는다. C의 할인액은 1만 원이지만 견적 요청 자체가 없다.

## 계산 전과 계산 후에 구독을 두 번 보는 이유

1. **요청할 때** [QuoteRequests](application/src/main/java/demo/personal/application/QuoteRequests.java)는 기회 ID가 같으면 회원을 고르기 전에 구매가와 판매가가 모두 같은지 확인한다. [신규 회원도 다른 가격으로 요청할 수 없다](application/src/test/java/demo/personal/application/QuoteRequestsTest.java#L31). [접수 도중 중단](application/src/test/java/demo/personal/application/QuoteRequestsTest.java#L43)되면 재호출 시 이미 접수한 회원을 건너뛴다. 가격이 같아도 [다른 기회](application/src/test/java/demo/personal/application/QuoteRequestsTest.java#L71)라면 다시 계산한다.
2. **계산할 때** [QuoteRequest](domain/src/main/java/demo/personal/domain/QuoteRequest.java)는 그 할인액을 구매가에서 뺀다. 할인액이 음수이거나 구매가를 넘으면 해당 견적만 거절한다.
3. **응답을 처음 평가할 때** [NotificationDecision](domain/src/main/java/demo/personal/domain/NotificationDecision.java)은 그동안 회원이 구독을 해제했는지 확인한다. 수익이 양수이고 현재 최소 기준 이상이며 전달 대상이 있어야 알림을 만든다.

예를 들어 A가 견적을 기다리는 동안 구독을 해제하면 계산한 55,000원은 그대로여도 알림은 만들지 않는다. [판정 시험](domain/src/test/java/demo/personal/domain/NotificationDecisionTest.java)에서 같은 견적에 회원 상태만 바꿔 확인한다.

## 전달 실패가 계산을 다시 일으키지 않도록

[Notifications](application/src/main/java/demo/personal/application/Notifications.java)는 평가 결과와 전달 대기 목록을 분리한다. 전달 대상이 없는 회원은 대기 목록에 들어오지 않는다. 대상은 있지만 전송 함수가 `false`를 반환하면 그 건만 남기고 다음 회원으로 넘어간다.

[전달 시험](application/src/test/java/demo/personal/application/NotificationsTest.java#L36)에서는 B에게 먼저 전달한 뒤 실패한 A만 다시 보낸다. [전송 중 예외가 발생해도](application/src/test/java/demo/personal/application/NotificationsTest.java#L73) 같은 원칙을 적용한다. 같은 견적을 다시 받아도 완료한 알림은 그대로 둔다. [A의 견적에 B의 정보를 붙이면](application/src/test/java/demo/personal/application/NotificationsTest.java#L20) 최초 평가와 재수신 모두 거절한다.

## 개인화만 실행하기

저장소 루트에서 `java Demo.java member 5000 60000 1 0`을 실행하면 C가 구독한 경우만 확인할 수 있다. [입력 순서와 출력](../docs/replay.md#회원별-계산)을 비교해 보자.

<details>
<summary>기본값으로 전체 시험과 실행 파일 확인</summary>

저장소 루트에서 JDK 21로 시작한다. Windows에서는 `sh ../price-comparison/mvnw` 대신 `..\price-comparison\mvnw.cmd`를 사용한다.

```sh
cd personalized-profit
sh ../price-comparison/mvnw -B -ntp clean verify
java -jar demo/target/personalized-profit.jar
```

```text
공개 차액 50000원
회원 3명 중 견적 요청 2건
회원 A 수익 55000원, 기준 50000원, 전달 적격
회원 B 수익 50000원, 기준 60000원, 최소 수익 미달
회원 A 모의 전달 완료
전달 1건
```

</details>

[실행 입력](demo/src/main/java/demo/personal/demo/DemoApplication.java)과 [출력 시험](demo/src/test/java/demo/personal/demo/DemoApplicationTest.java)은 합성 데이터를 사용한다. 가격비교 프로젝트의 실행 결과를 자동 수신하지 않는다. 실제 결제·수수료·세금·외부 발송은 제외했다. 한 프로세스에서 순차 처리하므로 브로커 분배나 회원별 데이터베이스 트랜잭션을 검증하지 않는다. 프로세스 종료 시 기록은 사라진다.
