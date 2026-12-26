# 독립적으로 수집한 가격을 언제 비교할까?

판매가가 들어올 때마다 구매 시장을 다시 조회하면, 비교가 끝날 때까지 다른 시장의 응답을 기다려야 한다. 여기서는 시장마다 가격을 따로 수집한다. 어떤 상품끼리 비교할지 나중에 바뀌더라도 원래 가격과 수집 시각은 그대로 둔다. 비교에는 이미 저장한 가격을 사용한다.

## 한 번의 가격 변경이 거치는 네 단계

|업무|판단|코드에서 확인할 결과|
|---|---|---|
|수집|어떤 외부 상품(Product)의 어느 수집 회차(Collection)인가?|외부에서 받은 비교 대상 ItemId가 바뀌면 같은 수집의 revision만 증가한다.|
|교체|교체 요청(Replacement)의 근거가 아직 유효한가?|시장 반영 뒤 원천에 최신 수집 ID와 식별 순서를 다시 묻는다.|
|시장 변경|어떤 가격을 바꿨고 어디까지 되돌릴 수 있는가?|Update가 실제로 바꾼 이전 상태를 보존한다. 수집 시각이 우선이고 같은 시각에는 식별 순서를 비교한다.|
|비교|변경의 영향을 받은 상품에 유효한 매입·매도 가격이 있는가?|Comparison이 같은 ItemId의 활성·미만료 가격에서 양수 차액만 Profit으로 보존한다. 0건도 정상 결과다.|

## 같은 요청이 다시 들어오면

[수집 입력 포트](collection-service/collection-domain/collection-application-service/src/main/java/demo/collection/application/ports/input/service/CollectionApplicationService.java)는 필수값과 가격·시각 조건을 선언한다. 스프링이 포트를 호출할 때 입력을 검사한다. 어느 수집이 현재 상품에 속하는지, 교체를 승인할 수 있는지는 저장된 상태를 아는 도메인이 판단한다.

|상황|처리 결과|
|---|---|
|현재 수집에 같은 상품을 다시 지정|식별 차수 유지. 교체 요청을 더 만들지 않는다.|
|지난 수집을 다시 식별|도메인 예외로 거절한다.|
|이미 확정한 변경의 확정 요청을 다시 수신|최초 확정 시각 유지. 비교를 다시 예약하지 않는다.|
|시장 변경 후 원천 승인 거절|승인 거절 사유를 남기고 시장에 보상을 요청한다.|

## 늦은 응답이 최신 가격을 덮지 않도록

예를 들어 가격을 10만 원에서 11만 원으로 바꾼 뒤 다른 변경이 12만 원을 적용했다. 첫 교체의 승인이 뒤늦게 거절돼도 10만 원으로 되돌리면 안 된다. 현재 가격의 UpdateId가 취소하려는 변경과 일치할 때만 복원한다. 저장소는 복원에 필요한 선행 변경을 한 번에 읽고 누락된 변경이 있으면 처리를 중단한다. [선행 변경의 상태](market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/valueobject/PreviousUpdates.java)를 확인해 취소된 가격이 다시 활성화되는 것을 막는다. 최초 시장 변경부터 거절된 경우에는 되돌릴 가격이 없다.

교체 사가가 승인을 받아 시장에 확정을 요청한 시점과 시장이 변경을 확정한 시점은 다르다. 시장에서 확정된 변경은 더 이상 보상할 수 없다. 비교를 시작시키는 변경의 확정을 요구하며, 상대편 가격까지 개별적으로 확정됐는지는 검사하지 않는다.

## 확정과 비교를 분리하는 이유

확정이 끝난 뒤 비교가 실패해도 확정 사실과 남은 의무를 식별할 수 있어야 한다.

1. 시장은 변경 확정과 같은 트랜잭션에서 UpdateId를 키로 비교 의무를 저장한다.
2. 실행기가 미처리 요청을 찾아 별도 입력 포트로 진입한다. 비교 결과와 의무 완료를 함께 저장한다.
3. 비교 초기화 거절은 유효하지 않은 회차를 저장하지 않고 실패로 기록한다. 기술 예외가 전파되면 실행기는 별도 트랜잭션에서 아직 미처리인 의무에 실패 기록을 시도한다.

세 업무 영역은 각각 Spring 실행 문맥과 H2 데이터베이스를 갖고 JPA로 저장한다. 영역 사이에는 목적지별 JSON Outbox 네 개와 한 JVM의 메모리 큐를 사용한다. 큐에 넣은 시점에 발행이 끝나고 소비 결과는 별도로 기록한다. 시장 내부 비교 의무는 다섯 번째 Outbox에 저장되며 큐를 거치지 않는다.

## 코드 읽는 순서

1. [수집과 승인](collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)에서 현재 회차와 식별 순서를 구분한다.
2. [시장 변경 응답](replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementUpdateSaga.java)과 [승인 응답](replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)에서 후속 요청과 재수신을 따라간다.
3. [시장 변경과 보상](market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)에서 소유자를 확인하고 [확정 처리](market-service/market-domain/market-application-service/src/main/java/demo/market/application/UpdateMessageListenerImpl.java)에서 비교 의무를 찾는다.
4. [비교 실행기](market-service/market-domain/market-application-service/src/main/java/demo/market/application/outbox/scheduler/comparison/ComparisonOutboxScheduler.java) → [결과 저장](market-service/market-domain/market-application-service/src/main/java/demo/market/application/ComparisonMessageListenerImpl.java) → [차액 계산](market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java)을 읽는다.
5. [실행 예시](demo/src/main/java/demo/DemoApplication.java)와 [순차 실행기](demo/src/main/java/demo/DemoRuntime.java)에서 두 시장의 입력과 조회를 확인한다.

## 실행

Java 21과 Maven 3.9.11을 사용한다. 외부 데이터베이스나 메시지 서버는 필요 없다. 저장소 최상위에서 실행한다.

```sh
cd price-comparison
mvn -B -ntp clean package -Dmaven.test.skip=true
java -jar demo/target/price-comparison-demo-1.0.0-SNAPSHOT.jar
```

합성 구매가 100,000원을 먼저 수집하고 같은 상품의 판매가 150,000원을 뒤에 수집한다.

```text
구매 시장만 확정했을 때 공개 결과 0건
공개 차액 50000.00원
```

## 조회 결과 해석

[조회 서비스](market-service/market-domain/market-application-service/src/main/java/demo/market/application/ProfitApplicationService.java)는 [상품이 참여한 모든 비교](market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ComparisonJpaRepository.java)에서 해당 상품의 양수 차액을 모은다. 저장소가 상품을 걸러 차액과 두 시장의 가격, 비교 시각 등 응답 필드만 읽는다. 예를 들어 구매가가 100,000원에서 160,000원으로 올라 판매가 150,000원을 넘으면 새 차액은 생기지 않는다. 이전 회차의 50,000원은 계속 조회된다. 이 결과만으로 지금 거래 가능한 가격인지 판단할 수 없다.

## 범위

기본 실행은 두 시장의 정상 흐름을 보여 준다. 종료 코드는 메시지 소비 실패를 확인하지만 모든 Outbox의 성공을 검사하지 않는다. 단일 스레드에서 순차 실행하며 종료 시 데이터가 사라진다. 자동 재시도, 재시작 복구, 다중 실행기의 중복 제어, 실제 시장 연동과 운영 처리량은 범위 밖이다. 합성 차액에는 회원별 혜택이나 실결제 비용이 들어 있지 않다.

## 검증 경로

```sh
mvn -B -ntp clean verify
```

- [늦은 보상과 선행 가격 복원](market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)에서는 뒤늦은 취소가 최신 변경을 건드리지 않는지 확인한다.
- [교체 응답](replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java)은 출력을 대체해 세 사가 기록의 상태와 재수신 효과를 확인한다.
- [수집](collection-service/collection-container/src/test/java/demo/collection/container/CollectionConfigurationTest.java), [교체](replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java), [시장](market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java) 시험은 각자 임시 H2에 제약을 걸어 의도한 저장 실패를 일으킨다. 특히 비교 완료를 저장하지 못하면 비교 결과도 남지 않고 별도 실패 기록이 남아야 한다. 이때 제약 위반 로그가 출력된다.
- [두 시장 연결](demo/src/test/java/demo/DemoRuntimeTest.java)은 세 실행 문맥을 함께 사용해 결과의 시장, 원천 가격과 차액을 확인한다.
