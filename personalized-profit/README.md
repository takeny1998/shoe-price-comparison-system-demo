# 누구에게 견적을 만들고 누구에게 알릴까

구매가 100,000원, 판매가 150,000원인 기회 하나를 세 회원에게 적용한다. 먼저 구독자를 골라 계산 횟수를 줄인다. 계산한 뒤에야 확인할 수 있는 최소 수익 조건은 그 다음에 평가한다.

|회원|구독|구매 할인|최소 수익|계산과 전달 결과|
|---|---|---:|---:|---|
|A|예|5,000원|50,000원|55,000원으로 모의 전달|
|B|예|0원|60,000원|50,000원으로 기준 미달|
|C|아니요|10,000원|30,000원|견적 요청 생략|

## 실행

저장소 루트에서 JDK 21과 Maven으로 실행한다. 다른 프로젝트나 외부 서비스가 필요 없다.

```sh
cd personalized-profit
mvn -B -ntp clean verify
java -jar demo/target/personalized-profit.jar
```

마지막 출력은 `전달 1건`이다. [실행 입력](demo/src/main/java/demo/personal/demo/DemoApplication.java)과 [출력 시험](demo/src/test/java/demo/personal/demo/DemoApplicationTest.java)을 함께 볼 수 있다.

## 판단 순서

1. 응용 계층의 [QuoteRequests](application/src/main/java/demo/personal/application/QuoteRequests.java)는 기회와 회원 조합별로 최초 요청의 할인액을 보존한다. 같은 키에 다른 가격 근거가 오면 거절한다.
2. 도메인의 [QuoteRequest](domain/src/main/java/demo/personal/domain/QuoteRequest.java)는 판매가에서 할인 후 구매가를 뺀다. 할인액이 음수이거나 구매가를 넘으면 해당 회원의 견적만 거절하고 다른 회원의 계산을 계속한다.
3. [NotificationDecision](domain/src/main/java/demo/personal/domain/NotificationDecision.java)은 최초 응답 평가 시점의 구독 상태, 양수 수익, 최소 수익 이상 여부, 전달 대상 유무를 확인한다.
4. [Notifications](application/src/main/java/demo/personal/application/Notifications.java)는 적격 결과만 전달 대기열에 둔다. 같은 응답은 평가를 반복하지 않는다. 전달 함수가 false를 반환하면 다음 회원으로 넘어가고 해당 건은 다음 호출에서 재시도한다. 전달 대상 부재는 재시도하지 않는다.

[도메인 시험](domain/src/test/java/demo/personal/domain)에서는 금액과 판정 경계를, [응용 시험](application/src/test/java/demo/personal/application)에서는 요청과 전달을 대역으로 관찰해 중복과 실패 격리를 확인한다.

합성 입력과 원 단위 정액 할인만 사용한다. 가격비교 실행 결과를 자동 수신하지 않는다. 수수료·세금·실제 메시지 발송은 제외했다. 단일 프로세스에서 순차 실행하며 종료하면 기록이 사라진다. 전달 함수의 예외 복구나 재시작 후 중복 방지는 보장하지 않는다.
