# 업무 규칙을 시험하는 방법

## 대표 사례

저장소 루트에서 JDK 21로 실행한다. 첫 명령은 [시연 코드](../demo/src/main/java/demo/IntegratedWalkthrough.java#L15-L100)의 실행 결과를 출력한다. 두 번째 명령은 [두 사례의 네 가지 입력](../demo/src/test/java/demo/NotebookTest.java#L200-L276)을 포함해 노트북의 Java 통합 시험을 실행한다.

```sh
java Demo.java cases
./mvnw -pl demo -am -Dtest=NotebookTest -Dsurefire.failIfNoSpecifiedTests=false test
```

|검증할 조건|확인할 값|
|---|---|
|[저장한 판매가 재사용](../demo/src/test/java/demo/NotebookTest.java#L22-L54)|이전 요청을 취소해도 승인된 12만 원을 유지한다. [차액 계산](../price-comparison/market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L38-L64) 결과 두 건의 판매가 변경 번호가 같고 구매가 변경 번호는 다르다.|
|[가격 반영 취소](../demo/src/test/java/demo/NotebookTest.java#L200-L237)|같은 금액을 다시 수집해도 수집 번호가 달라 승인이 거절된다. 취소 전의 차액 번호가 견적에 도달한다. 수집가에 따라 수익이 3만 원에서 5만 원으로 바뀌고 두 번째 입력에서만 A에게 전달한다.|
|[회원별 재계산](../demo/src/test/java/demo/NotebookTest.java#L239-L276)|A의 요청 한도를 5천 원, 후보 차액을 1만 6천 원으로 고정하고 5천 원 할인을 빼면 A의 수익이 0원이 된다. 두 입력 모두 B에게 전달하지 않는다.|
|[회원별 저장](../demo/src/test/java/demo/NotebookTest.java#L56-L83)|[회원별 트랜잭션](../personalized-profit/notification-service/notification-domain/notification-application-service/src/main/java/demo/personal/application/NotificationApplicationService.java#L69-L88)에서 B의 예약 저장을 실패시킨 뒤 A의 완료와 예약은 보존하고 B만 재평가한다. [첫 전달은 A·B 각 1건, 두 번째는 0건](../demo/src/test/java/demo/NotebookTest.java#L70-L81)이다.|

## 전체 빌드와 개별 규칙

첫 명령은 전체 시험, 둘째는 시장 변경 규칙만 확인한다. [할인 선택 단위 시험](../personalized-profit/notification-service/notification-domain/notification-domain-core/src/test/java/demo/personal/domain/PurchaseOfferTest.java)은 적용 가능한 할인과 입력 범위를 검증한다.

```sh
./mvnw clean verify
./mvnw -pl :market-domain-core -am '-Dtest=UpdateDomainServiceImplTest*' -Dsurefire.failIfNoSpecifiedTests=false test
```

## 노트북 회귀 검증

첫 셀은 판매가 재사용과 네 가지 모의 전달 결과를 발췌하고 1·2절은 단계별 실행 결과를 저장한다. 아래 명령은 새 커널에서 계산한 요약과 저장본도 대조한다. 시연 변경으로 결과가 달라졌다면 원인을 확인하고 같은 명령 끝에 `--refresh-preview`를 붙인다. 모든 응답 검증이 통과한 뒤에만 요약을 갱신한다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt python notebooks/verify.py
```

[검증 코드](../notebooks/verify.py)는 저장된 출력을 지우고 새 커널에서 [노트북](../demo.ipynb)을 실행한다. 1절은 저장한 판매가의 재사용을 확인한 뒤 같은 차액 이력에서 새 구매가만 바꿔 수익과 전달 결과를 비교한다. 2절은 같은 후보에서 할인 목록에 따른 전달 결과를 비교한다. 두 절에서 후속 가격 보호와 B의 예약 저장 실패 직후, 재평가·모의 전달 후의 회원별 저장 상태를 확인한다. 이어서 차액 번호가 견적에 도달하는지, 재수집과 재발행이 구분되는지, 취소 후의 활성 가격, 설정 변경 전후의 금액, 부분 실패와 재시도, 차액이 없는 경우를 실제 JSON으로 대조한다.

[통합 시험](../demo/src/test/java/demo/NotebookTest.java)은 네 경계의 H2 저장소를 함께 사용한다. [중계 시험](../demo/src/test/java/demo/ProfitRelayTest.java)은 시장 완료 기록만 실패시키고 실제 개인화 저장소에서 중복을 확인한다. [입출력 시험](../demo/src/test/java/demo/NotebookCommandsTest.java)은 잘못된 입력 뒤의 상태와 초기화 범위를 확인한다.

## 같은 사례를 계층마다 다르게 확인한다

|경계|가격을 취소하거나 다시 받을 때|회원 설정을 바꾸거나 다시 보낼 때|
|---|---|---|
|도메인|[취소할 때마다 활성 상태·변경 번호·가격 대조](../price-comparison/market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java#L146)|[최초 할인·현재 기준·판정과 평가 시각 대조](../personalized-profit/notification-service/notification-domain/notification-domain-core/src/test/java/demo/personal/domain/NotificationDomainServiceTest.java#L24)|
|응용|[거절 재수신 시 원래 교체에 취소 한 건만 요청](../price-comparison/replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java)|[미요청·충돌 응답에 저장과 전송 예약이 없는지 확인](../personalized-profit/notification-service/notification-domain/notification-application-service/src/test/java/demo/personal/application/NotificationApplicationServiceTest.java)|
|저장|[저장 형식과 도메인 간 변환](../price-comparison/market-service/market-data-access/src/test/java/demo/market/dataaccess/mapper/UpdateDataAccessMapperTest.java) · [복원 후 원래 만료 시각](../price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L294)|[H2에서 재구독 후 미요청 회원과 최초 할인 조회](../personalized-profit/notification-service/notification-data-access/src/test/java/demo/personal/dataaccess/NotificationStorageTest.java)|
|메시지|[방향·금액과 요청 식별자 변환](../price-comparison/market-service/market-messaging/src/test/java/demo/market/messaging/listener/memory/UpdateRequestMemoryListenerTest.java)|[다른 회원에게 보낸 결과가 A의 실패 설정에 미치는 영향](../personalized-profit/notification-service/notification-messaging/src/test/java/demo/personal/messaging/SimulatedDeliveryPublisherTest.java)|
|트랜잭션|[응답 저장을 막고 가격과 변경의 동시 롤백 확인](../price-comparison/market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L163)|[전달 예약 실패가 해당 회원에게만 미치는지 확인](../personalized-profit/notification-service/notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L337)|
|시연|[시나리오별 현재 가격과 차액 이력](../demo/src/test/java/demo/DemoRuntimeTest.java)|[메뉴 입력과 출력 대조](../.github/workflows/verify.yml)|

도메인 서비스 시험은 메서드별로 묶었다. 예를 들어 `CancelUpdate` 아래 `INV_7`은 [복원 규칙](requirements.md)을 확인한다. 고정 시계와 같은 난수 시드를 사용해 가격 도착 순서, 취소 반복, 회원별 응답 순서를 재현한다. 응용 시험에서 저장소를 대역으로 교체하면 호출 여부를 볼 수 있다. 실제 저장·조회와 롤백은 별도의 H2 시험에서 확인한다.

모의 전달 성공은 외부 알림 도착을 보장하지 않는다. 메모리 메시지와 H2로는 프로세스 재시작 후의 복구나 여러 서버 사이의 동시 처리도 검증하지 않는다.
