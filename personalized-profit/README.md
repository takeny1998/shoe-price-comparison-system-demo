# 차액이 5만 원이면 누구에게 알릴까

[가격비교 예제](../price-comparison/README.md)와 같은 구매가 10만 원, 판매가 15만 원을 사용한다. 세 회원의 구매 조건과 알림 설정은 서로 다르다.

시장 가격이 바뀔 때마다 결제수단 20종, 쿠폰 30종, 회원등급 9단계를 모두 조합하면 기회 하나에 후보가 5,400개다. 실제 구독자가 그중 몇 가지 조건만 사용한다면 어떻게 될까? 여기서는 가격 두 개를 공통으로 두고, **구독자에게 필요한 견적만 요청한다.** 예제에서는 혜택을 정액 할인 하나로 단순화했다.

|회원|할인 후 수익|최소 수익|판정|
|---|---:|---:|---|
|A|55,000원|50,000원|전달|
|B|50,000원|60,000원|미달|
|C|계산 생략|30,000원|미구독|

A는 구매가에서 5천 원을 뺀 9만 5천 원을 낸다. 판매가 15만 원과의 차이는 5만 5천 원이다. B는 할인이 없어 5만 원이 남는다. C의 할인액은 1만 원이지만 견적 요청 자체가 없다.

## 계산 전과 계산 후에 구독을 두 번 보는 이유

1. **요청할 때** [QuoteRequests](application/src/main/java/demo/personal/application/QuoteRequests.java)는 구독자만 고른다. 같은 기회와 회원에 대해서는 최초 요청의 할인액을 유지하고, 같은 기회에 다른 원천 가격이 오면 거절한다.
2. **계산할 때** [QuoteRequest](domain/src/main/java/demo/personal/domain/QuoteRequest.java)는 그 할인액을 구매가에서 뺀다. 할인액이 음수이거나 구매가를 넘으면 해당 견적만 거절한다.
3. **응답을 처음 평가할 때** [NotificationDecision](domain/src/main/java/demo/personal/domain/NotificationDecision.java)은 그동안 회원이 구독을 해제했는지 확인한다. 수익이 양수이고 현재 최소 기준 이상이며 전달 대상이 있어야 알림을 만든다.

예를 들어 A가 견적을 기다리는 동안 구독을 해제하면 계산한 55,000원은 그대로여도 알림은 만들지 않는다. [판정 시험](domain/src/test/java/demo/personal/domain/NotificationDecisionTest.java)에서 같은 견적에 회원 상태만 바꿔 확인한다.

## 전달 실패가 계산을 다시 일으키지 않도록

[Notifications](application/src/main/java/demo/personal/application/Notifications.java)는 평가 결과와 전달 대기 목록을 분리한다. 전달 대상이 없는 회원은 대기 목록에 들어오지 않는다. 대상은 있지만 전송 함수가 `false`를 반환하면 그 건만 남기고 다음 회원으로 넘어간다.

[전달 시험](application/src/test/java/demo/personal/application/NotificationsTest.java)에서는 첫 회원의 전송을 실패시키고 두 번째 회원에게 먼저 전달한다. 다음 호출에서는 첫 회원에게만 다시 보낸다. 같은 견적 응답을 다시 받아도 완료한 알림을 다시 열지 않는다.

## 실행해 보기

저장소 루트에서 JDK 21과 Maven으로 실행한다.

```sh
cd personalized-profit
mvn -B -ntp clean verify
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

[실행 입력](demo/src/main/java/demo/personal/demo/DemoApplication.java)과 [출력 시험](demo/src/test/java/demo/personal/demo/DemoApplicationTest.java)은 합성 데이터를 사용한다. 가격비교 프로젝트의 실행 결과를 자동 수신하지 않는다. 실제 결제·수수료·세금·외부 발송은 제외했다. 한 프로세스에서 순차 처리하므로 브로커 분배나 회원별 데이터베이스 트랜잭션을 검증하지 않는다. 프로세스 종료 시 기록은 사라지며 전송 예외 복구는 다루지 않는다.
