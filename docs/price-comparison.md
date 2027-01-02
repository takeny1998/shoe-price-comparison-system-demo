# 가격이 바뀐 시장만 다시 수집해 비교하기

구매가는 자주 바뀌는데 판매 시장의 응답은 늦을 수 있다. 매번 두 시장을 함께 조회하면 판매가를 기다리는 사이에 구매가가 바뀐다. 그래서 시장마다 따로 수집하고, **한쪽 가격이 확정되면 저장된 반대쪽 가격과 비교**한다.

## 저장한 가격을 언제까지 쓸 수 있는가

같은 상품·사이즈의 활성 가격 중 시장에 반영된 최신 수집에 속하는 값을 쓴다. 유효기간이 끝나는 순간부터 제외한다. 취소로 이전 가격이 복원돼도 유효기간은 늘어나지 않는다.

노트북은 **비교 시각을 12시로 고정**하고 가격을 12시 1분까지 유효하게 설정한다. 셀 실행 사이에 기다려도 만료되지 않는다. [노트북 시계](../demo/src/main/java/demo/Notebook.java#L65-L76) · [만료 설정](../demo/src/main/java/demo/Notebook.java#L134)

저장소 루트에서 `java Demo.java expired 95000 132000`을 실행하면 **12시 정각에 만료된 구매가 95,000원은 시장에 남지만 차액은 0건**이다.

[후보 조회](../market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ItemJpaRepository.java#L22) · [만료 판정](domain/market.md) · [만료 경계 시험](../demo/src/test/java/demo/DemoRuntimeTest.java#L385)

|시장에 도착한 가격|다시 조회하지 않은 값|새 차액|
|---|---|---|
|판매가 15만 원|구매가가 아직 없음|없음|
|구매가 12만 원|판매가 15만 원|3만 원|
|구매가 10만 원|같은 판매가 15만 원|5만 원|

[노트북 1절](../demo.ipynb#reuse)에서 두 차액의 판매가 변경 번호가 같은지 확인한다. [시장](../market-service/README.md)이 양수 차액을 기록하면 [개인화](personalized-profit.md)가 회원별로 수익을 다시 계산한다.

## 수집과 비교 사이에 가격이 바뀌면

가격 변경 요청이 늦게 거절되면 해당 요청이 적용한 가격만 되돌린다. 이후 다른 요청이 갱신한 가격은 유지한다. 반대쪽이 먼저 승인되면 승인 대기 중인 가격으로 차액이 생길 수 있다. [구매가 취소 전후에 같은 차액 번호가 남는 시험](../demo/src/test/java/demo/NotebookTest.java#L200-L237)

[수집과 사이즈 식별](../collection-service/README.md) → [교체와 승인](../replacement-service/README.md) → [시장 가격과 차액](../market-service/README.md) · [완료 기준](requirements.md#완료-기준)

저장소 루트에서 `java Demo.java 2`를 실행하고 기본값으로 진행한다. 이어서 **1번**을 선택하면 [같은 세 가격을 같은 시각에 수집하고 첫 승인만 늦춘다](../demo/src/test/java/demo/DemoRuntimeTest.java#L398).

|메뉴|첫 구매가 10만 원|다음 구매가 12만 원|최종 구매가|판매가 15만 원과의 차액|
|---|---|---|---:|---:|
|2 · 순서대로|승인|승인|12만 원|3만 원|
|1 · 첫 승인 지연|뒤늦게 취소|승인|12만 원 유지|3만 원|
|3 · 이전 가격 복원|승인|재수집 후 취소|10만 원 복원|비교 제외 · 0건|

**3번은 복원 조건을 확인하는 별도 사례다.** 같은 12만 원을 한 번 더 수집하되 아직 사이즈를 지정하지 않는다. 두 번째 요청이 거절되면 10만 원이 복원된다. 시장에 도착한 최신 수집은 취소된 12만 원이므로 복원가는 새 차액을 만들지 않는다. [실행 기록](replay.md#늦은-승인과-복원)

<picture>
  <source media="(max-width: 800px)" srcset="price-cancellation.svg">
  <img alt="수집은 승인 시점의 식별을 확인하고 교체는 거절된 요청의 취소를 요청합니다. 시장은 취소 대상이 여전히 적용된 가격만 되돌립니다." src="price-activity.svg">
</picture>

[가격 변경 활동도 전체 보기](price-activity.svg) · [가격 유지·복원·비활성화 분기 확대](price-cancellation.svg)

판매가를 **9만 원**으로 낮추면 세 경우 모두 차액은 0건이다. 판매가가 도착하기 전에 [실행기](../demo/src/main/java/demo/PriceWalkthrough.java#L186)가 [시장에 남은 260 사이즈 구매가](../market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ItemJpaRepository.java#L14)를 직접 조회하므로 유지와 복원을 구별할 수 있다. [실행 결과](replay.md#늦은-승인과-복원)

## 중단점 세 곳에서 따라가기

개발 환경에서 [시연 시작점](../demo/src/main/java/demo/DemoApplication.java)을 실행한다. 프로그램 인자에 `late 100000 120000 150000`을 넣고, 두 번째 실행에서는 `late`를 `restore`로 바꾼다.

1. [승인 요청 보류](../demo/src/main/java/demo/DemoRuntime.java#L60)에서 어떤 메시지가 대기하는지 본다. 나머지 처리는 기존 실행기와 같은 버스를 사용한다.
2. [승인 판단](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java#L72)에서 현재 수집과 승인 대상이 달라진다. 거절되면 [교체 담당 코드](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java#L57)가 시장에 취소를 요청한다. 이렇게 여러 단계의 성공과 취소를 조율하는 역할을 사가라고 부른다.
3. [현재 가격 검사](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java#L108)에서 두 변경 ID를 비교한다. 다른 요청이 이미 바꾼 가격은 건너뛴다.

```java
if (!item.updateId().equals(update.updateId())) {
    continue;
}
```

[이전 가격이 활성일 때만](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/mapper/UpdateDataMapper.java#L53) 선행 변경 상태를 조회해 [복원 가능 여부](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/valueobject/PreviousUpdates.java#L15)를 판단한다. [이미 취소된 가격](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java#L179)은 되살리지 않는다.

취소 뒤에도 [더 일찍 수집한 가격](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java#L84)은 차수가 높아도 거절한다. [더 늦게 수집한 가격](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java#L101)은 1차부터 시작할 수 있다. [수집 시각이 같을 때](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java#L67)만 차수를 비교한다.

[260 → 265 → 270 → 260에서 마지막 정정을 취소하면](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L253) 270이 다시 활성화된다. 260에는 두 번째 변경 당시의 [비활성 상태와 변경 ID](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/entity/Item.java#L77)가 복원된다.

같은 [수집 ID](../collection-service/collection-container/src/test/java/demo/collection/container/CollectionConfigurationTest.java#L138)나 [교체 요청의 흐름 ID](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java#L233)로 같은 내용을 다시 보내면 처음 처리한 결과를 유지한다. 내용이 다르면 거절한다. 가격을 정정할 때는 새 수집 ID와 더 늦은 수집 시각을 사용한다.

[시장에서 가격 반영을 거절하면](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java#L82) 되돌릴 가격이 없으므로 바로 교체를 취소한다. 이미 반영한 가격의 승인이 거절되면 [시장의 응답을 기다린다](../demo/src/main/java/demo/PriceWalkthrough.java#L274).

[취소 응답 전달 직전](../demo/src/test/java/demo/DemoRuntimeTest.java#L151)에 중단점을 둔다. 시장 처리가 끝났어도 교체는 취소 중(`CANCELLING`)이다. [원래 변경과 응답을 대조한 뒤](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementUpdateSaga.java#L73) 취소 완료(`CANCELLED`)로 바뀐다.

## 가격 도착 순서와 유효기간

[시장별 수집 활동도](market-arrival.svg) · [실제 출력](replay.md#두-시장의-도착-순서)

|메뉴|먼저 도착|나중에 도착|12시 비교 결과|
|---|---|---|---|
|5|구매가 10만 원|판매가 15만 원|차액 5만 원|
|8|판매가 15만 원|구매가 10만 원|차액 5만 원|
|6|구매가 10만 원|판매가 15만 원|구매가가 12시에 만료되어 0건|

[8번](../demo/src/test/java/demo/DemoRuntimeTest.java#L224)은 먼저 수집한 구매가가 늦게 도착한다. [6번](../demo/src/test/java/demo/DemoRuntimeTest.java#L385)은 구매가가 시장에 남아 있어도 [만료 시각부터 비교에서 제외](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L42)한다. [취소로 이전 가격을 복원해도](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L294) 유효기간은 늘어나지 않는다.

<details>
<summary>4번 · 12번 · 가격을 다시 수집하지 않고 260에서 265로 고치기</summary>

구매 시장에서 10만 원에 수집한 신발을 처음에는 260 사이즈로 식별했다. 가격을 반영한 뒤 상품 정보가 보완돼 같은 신발을 265로 정정했다. 그제야 260으로 반영했던 첫 요청이 승인 단계에 도착했다.

**첫 교체를 취소하더라도 265로 바로잡은 가격은 남아야 한다.** [실행 가능한 사례](../demo/src/test/java/demo/DemoRuntimeTest.java)는 첫 승인 요청만 늦춘 뒤 두 사이즈에 각각 15만 원의 판매가를 넣는다. 시험에서는 260의 차액이 0건이고 265의 차액이 5만 원인지 확인한다.

판매 상품을 관측할 때마다 구매 시장 조회까지 이어지면 신규 관측과 기존 상품 식별이 같은 외부 호출 한도를 놓고 경쟁한다. 대기 중 가격이 바뀌면 작업을 재개할 때 어느 값이 여전히 유효한지도 따져야 한다.

여기서는 각 시장이 자기 일정에 맞춰 가격을 수집한다. 식별이 바뀌면 이미 받은 가격과 수집 시각을 그대로 두고 비교 대상만 바꾼다. 데모에는 식별 결과를 직접 입력한다.

- `ProductId`는 시장 코드·외부 상품 코드·구매 또는 판매 방향으로 찾은 시장 상품의 내부 ID다.
- `ItemId`는 같은 신발과 사이즈를 가리키는 비교 기준이다. 이 값이 같고 비교 시점에 활성 상태이며 유효 기간이 남은 가격끼리 비교한다.

가격이 양수이고 유효 시각이 수집 시각보다 늦어야 한다는 조건은 [수집 입력 포트](../collection-service/collection-domain/collection-application-service/src/main/java/demo/collection/application/ports/input/service/CollectionApplicationService.java)에 선언하고 Spring이 호출 시 검사한다. 같은 265를 다시 지정하는 요청도 입력 조건은 충족한다. 이때 도메인은 현재 수집이면 차수를 유지하고 교체를 추가하지 않는다. 이미 지난 수집을 다시 식별하려 하면 도메인 예외로 거절한다.

세 업무 영역이 네 가지 기록을 나눠 관리한다.

|영역과 기록|무엇을 보존하나|260에서 265로 고칠 때|
|---|---|---|
|수집 · [Collection](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/entity/Collection.java)|시장 상품에서 읽은 가격과 시각|가격과 시각을 보존하고 식별 대상을 바꾸며 차수를 1에서 2로 올린다. 동일 식별을 반복하면 유지한다.|
|교체 · [Replacement](../replacement-service/replacement-domain/replacement-domain-core/src/main/java/demo/replacement/domain/entity/Replacement.java)|식별 차수별 교체 진행 상태와 거절 사유|첫 교체와 정정 교체가 서로 다른 결과로 끝날 수 있다.|
|시장 · [Update](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/entity/Update.java)|실제 가격 변경과 변경 전 이력|260을 비활성화하고 265를 활성화한다. 각 가격에 마지막으로 바꾼 변경 ID를 남긴다.|
|시장 · [Comparison](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/entity/Comparison.java)|비교한 대상, 시각과 양수 차액의 근거|구매가만 있을 때도 비교를 완료한다. 차액 목록은 비어 있다.|

### 사이즈 정정 후 이전 요청 거절

[수집 영역](../collection-service/collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)은 원천 상품의 최신 수집 ID와 식별 차수를 안다. [시장 영역](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)은 현재 가격을 누가 바꿨는지 안다. [교체 사가](../replacement-service/replacement-domain/replacement-application-service/src/main/java/demo/replacement/application/ReplacementApprovalSaga.java)는 두 판단을 연결한다.

|순서|수집과 교체|시장의 가격|
|---|---|---|
|① 첫 반영|차수 1의 승인 요청이 늦어진다.|첫 변경이 260에 10만 원을 반영한다.|
|② 정정|같은 수집의 차수 2를 승인한다.|두 번째 변경이 260을 내리고 265에 10만 원을 반영한다.|
|③ 늦은 승인 요청|차수 1은 현재 차수 2와 달라 거절한다. 교체 사가가 첫 변경의 취소를 요청한다.|260을 비활성화한 변경 ID가 두 번째 요청의 것이므로 그대로 둔다.|
|④ 판매가 도착|두 사이즈의 판매가가 따로 들어온다.|260은 구매가가 없고 265만 15만 원 − 10만 원의 차액을 만든다.|

[12번](replay.md#사이즈-정정과-판매가-도착-순서)은 ①과 ② 사이에 260 판매가를 받는다. 취소 후 260 구매가는 사라져도 [정정 전 차액의 ID](../demo/src/main/java/demo/PriceWalkthrough.java#L332)가 조회된다. [실행 시험](../demo/src/test/java/demo/DemoRuntimeTest.java#L306)

[두 사이즈의 판매가가 모두 먼저 들어온 경우](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L564)도 확인할 수 있다. 정정한 회차의 비교 대상에는 260과 265가 모두 남고, 활성 구매가가 있는 265에만 차액이 생긴다.

</details>

<details>
<summary>차액 0건과 비교 실패의 구분</summary>

**5번에서 구매가만 들어오면 비교는 끝나고 차액은 0건이다.** 비교를 저장하지 못하면 가격 확정은 유지되지만 실행기는 차액을 출력하기 전에 멈춘다.

![시장 가격을 확정할 때 만든 비교 작업은 완료되거나 실패한다. 완료돼도 차액이 없을 수 있다.](comparison-status.svg)

같은 변경 ID로 두 트랜잭션을 추적한다.

1. [가격 확정](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/UpdateMessageListenerImpl.java#L88)과 비교 작업 생성은 함께 저장한다. [작업 생성이 막히면](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L342) 확정도 취소된다.
2. [비교 결과와 완료 상태](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/ComparisonMessageListenerImpl.java#L40)는 다음 트랜잭션에 저장한다. [구매가만 있는 경우](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L385) 비교 기록은 1건, 차액은 0건이다. [완료 상태 저장을 막으면](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L367) 비교 기록도 사라진다. [실행기](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/outbox/scheduler/comparison/ComparisonOutboxScheduler.java#L25)가 별도 트랜잭션으로 실패를 기록한다.

[시장 모듈에서 3만 원 차액만 저장을 막으면](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L434) 다음 구매가 13만 원은 정상 처리된다. 판매가는 15만 원이다.

|확정 구매가|이번 비교|조회되는 차액 이력|
|---|---|---|
|10만 원|완료|5만 원|
|12만 원|저장 실패|5만 원|
|13만 원|완료|5만 원과 2만 원|

저장소 루트에서 네 시험을 실행한다. 세 시험은 H2 저장을 의도적으로 막아 제약 위반 로그가 나온다.

```sh
sh mvnw -B -ntp -pl market-service/market-container -am -Dsurefire.failIfNoSpecifiedTests=false '-Dtest=MarketConfigurationTest#confirmsOnlyWhen*+recordsFailureWithout*+isolatesFailedProfitWrite*+completesComparisonWithout*' test
```

수집·교체·시장은 각자 Spring 문맥과 H2 데이터베이스를 사용한다. 영역 사이의 발행 대기함 네 개는 업무 상태와 함께 메시지를 저장한다. 시장 내부의 다섯 번째 대기함은 변경 ID와 비교 상태만 저장하며 큐를 거치지 않는다.

|메시지를 처리하는 상황|확인할 결과|
|---|---|
|[승인 거절 응답이 두 번 도착](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java#L289)|원래 교체 요청에 대한 시장 취소 메시지를 한 건만 저장한다.|
|[승인 후 확정 요청 또는 거절 후 취소 요청 저장 실패](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java#L628)|교체 상태와 두 대기함을 함께 되돌린다. 같은 응답을 다시 받으면 해당 요청 한 건을 저장한다.|
|[대기함의 메시지를 읽지 못함](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java#L515)|발행 실패를 기록한다. 큐에는 들어가지 않는다.|
|[큐에 넣을 때 예외 발생](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java#L551)|발행 실패를 기록하고 [원래 예외를 전달한다](../common/common-messaging/src/main/java/demo/common/messaging/MemoryPublication.java#L18). 사가는 시작 상태에 머문다.|
|[큐에서 꺼낸 뒤 처리에 실패함](../common/common-messaging/src/test/java/demo/common/messaging/MemoryMessageBusTest.java#L15)|버스가 메시지와 예외를 보관한다. [실행기는 조회 전에 멈춘다](../demo/src/test/java/demo/DemoRuntimeTest.java#L293).|


시장 변경 확정과 비교 요청을 한 트랜잭션에 기록한다. 비교는 별도 트랜잭션에서 차액과 발행 대기 상태를 함께 남긴다. [구매가 10만 원을 반영하고 판매가 15만 원만 확정하는 시험](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L532)에서 판매가 확정이 비교를 시작한다. 구매가는 아직 미확정이어도 시장의 최신 수집에 속하고 활성 상태이며 유효기간이 남아 있어 차액 5만 원이 기록된다.

</details>

## 구매시장 추가

**2번과 9번**에 같은 금액을 입력한다. 두 구매 상품 모두 시장 안에서 쓰는 상품 코드는 `001`이고 같은 신발의 260 사이즈로 식별한다.

|두 번째 구매가 12만 원의 출처|판매가 15만 원|판매가 11만 원|
|---|---|---|
|2번 · 처음과 같은 시장|3만 원|없음|
|9번 · 다른 시장|5만 원, 3만 원|5만 원|

[실행기에서 두 번째 시장을 지정](../demo/src/main/java/demo/PriceWalkthrough.java#L151)하면 [수집 저장소](../collection-service/collection-data-access/src/main/java/demo/collection/dataaccess/adapter/ProductRepositoryImpl.java#L30)는 시장·상품 코드·거래 방향으로 두 상품을 구분한다. [가격비교](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L55)는 판매가마다 [같은 품목의 모든 구매가](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/ComparisonDomainServiceImplTest.java#L110)를 비교한다.

이 실험에서 새 시장은 기존 수집 명령 형식으로 입력할 수 있다. [두 시장이 모두 남는지 검사하는 시험](../demo/src/test/java/demo/DemoRuntimeTest.java#L241)을 실행해 볼 수 있다. 실제 시장의 외부 조회와 상품 표기 변환은 이 데모에서 다루지 않는다.

## 현재 가격과 차액 이력

**2번과 11번**에 차례로 `100000`, `160000`, `150000`을 입력한다. 판매가를 받은 순서만 다르다.

|메뉴|첫 가격|두 번째 가격|세 번째 가격|저장된 차액|
|---|---|---|---|---|
|2번|구매 10만|구매 16만|판매 15만|없음|
|11번|구매 10만|판매 15만|구매 16만|기존 5만 원|

두 시장에 남은 가격은 같다. 11번에서는 구매가가 10만 원일 때 생긴 차액을 조회할 수 있다. [실행기](../demo/src/main/java/demo/PriceWalkthrough.java#L318)는 가격 변경 전후에 같은 차액 식별자가 보이면 **기존**으로 표시한다. 새 구매가를 12만 원으로 바꾸면 **신규** 3만 원도 나온다. [실행 기록](replay.md#구매가-변경과-차액-이력) · [검증 코드](../demo/src/test/java/demo/DemoRuntimeTest.java#L256)

[11번에서 같은 구매가를 다시 수집하면](replay.md#동일-금액의-재수집과-중복-확정) 차액이 한 건 더 생긴다. [같은 변경을 다시 확정하면](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/UpdateMessageListenerImpl.java#L88) 비교를 다시 요청하지 않는다.

## 코드에서 문제를 좁혀 가는 순서

260 사이즈 조회에 265 사이즈의 차액이 섞이지 않는지 확인한다.

[사이즈 정정 시험](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L593)에서 구매가 10원을 260에서 265로 옮긴다.

|조회할 사이즈|판매가|정정 전 차액|정정 후 차액|
|---|---:|---:|---:|
|260|15원|5원|기존 5원|
|265|20원|없음|신규 10원|

[조회문](../market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ComparisonJpaRepository.java#L20)에서 비교에 참여한 사이즈만 확인하면 260에도 10원이 섞인다. 첫 조건이 **차액이 속한 사이즈**를 가려낸다.

```jpql
where p.itemId = :itemId and :itemId member of c.itemIds
```

<picture>
  <source media="(max-width: 920px)" srcset="market-query-compact.svg">
  <img alt="실행기는 차액 조회 입력 포트에 의존합니다. 응용 서비스는 입력 포트를 구현하고 데이터 접근 모듈은 출력 포트를 구현합니다." src="market-query.svg">
</picture>

[조회 경로 확대](market-query-compact.svg) · [응답과 식별자를 포함한 전체 의존 관계](market-query.svg)

[조회 비용 검증](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java#L671)은 같은 품목의 차액 이력을 1건에서 3건으로 늘린다. 두 조회 모두 Hibernate가 SQL을 한 번 준비하고 엔티티를 불러오지 않는다. 이 시험은 추가 조회를 검출한다. 데이터베이스 내부의 실행계획이나 CPU 사용률은 측정하지 않는다.

실행 중에는 응용 서비스가 저장소를 호출한다. 그림에서 구현 화살표는 반대로 **데이터 접근 모듈에서 응용 모듈의 인터페이스**를 향한다. 조회문만 바꾸면 이 인터페이스와 차액 계산 규칙에는 손댈 필요가 없다.

|변경할 내용|먼저 확인할 코드|
|---|---|
|만료된 구매가를 제외하는 기준|[유효기간 검사](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/ComparisonDomainServiceImpl.java#L42)|
|조회 입력과 응답에 필요한 값|[조회 요청](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/ports/input/handler/query/ProfitQueryHandler.java) → [응용 서비스](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/ProfitApplicationService.java#L23)|
|상품별 조회가 저장소에 요구하는 기능|[저장소 포트](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/ports/output/repository/ProfitRepository.java) → [구현](../market-service/market-data-access/src/main/java/demo/market/dataaccess/adapter/ProfitRepositoryImpl.java)|
|조회 결과로 읽는 열|[조회문과 응답 필드](../market-service/market-data-access/src/main/java/demo/market/dataaccess/repository/ComparisonJpaRepository.java#L13) · [저장용 변환](../market-service/market-data-access/src/main/java/demo/market/dataaccess/mapper/ComparisonDataAccessMapper.java)과 분리|

[시장 조립](../market-service/market-container/src/main/java/demo/market/container/MarketConfiguration.java)에서 구현의 연결을, [세 영역 조립](../demo/src/main/java/demo/DemoConfiguration.java)과 [순차 실행기](../demo/src/main/java/demo/DemoRuntime.java)에서 메시지가 다음 영역으로 넘어가는 순서를 확인할 수 있다.

<details>
<summary>기본 실행과 시험 재현 · JDK 21</summary>

저장소 루트에서 시작한다. Windows에서는 `sh mvnw` 대신 `.\mvnw.cmd`를 사용한다. 외부 데이터베이스나 브로커는 필요 없다.

```sh
sh mvnw -B -ntp clean verify
java -jar demo/target/demo.jar
```

[기본 실행](../demo/src/main/java/demo/DemoApplication.java)은 구매가만 있을 때와 나중에 판매가가 들어왔을 때를 비교한다.

```text
구매 시장만 확정했을 때 공개 결과 0건
공개 차액 50000.00원
```

4번의 사이즈 정정 사례만 실행하려면 같은 디렉터리에서 다음 명령을 사용한다. 시험은 취소 사유, 원래 가격과 시각, 두 판매 요청의 승인, 사이즈별 결과를 단언한다.

```sh
sh mvnw -B -ntp -pl demo -am -Dtest=DemoRuntimeTest#lateApprovalCannotUndoTheCorrectedSize -Dsurefire.failIfNoSpecifiedTests=false test
```

</details>

## 결과를 읽을 때

- 조회는 [과거 차액도 포함](#현재-가격과-차액-이력)한다. 지금 거래할 수 있는지는 별도로 확인해야 한다.
- [수집](../collection-service/collection-container/src/test/java/demo/collection/container/CollectionConfigurationTest.java)·[교체](../replacement-service/replacement-container/src/test/java/demo/replacement/container/ReplacementConfigurationTest.java)·[시장](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java) 시험은 실제 저장 제약을 이용해 롤백을 확인하므로 제약 위반 로그가 출력된다. 지연 승인은 단일 프로세스에서 전달 순서를 조절한 사례다. 다중 실행기 경합이나 운영 MySQL 실행계획은 검증하지 않는다.
- [교체 응답 시험](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java#L127)은 모의 저장소로 같은 보상 응답이 두 번 와도 교체를 한 번만 저장하는지 확인한다.
- 종료하면 데이터가 사라진다. 자동 재시도와 재시작 복구는 제공하지 않는다. 실행기는 발행·소비 실패와 [비교 실패](../demo/src/test/java/demo/DemoRuntimeTest.java#L280)를 확인하면 차액을 표시하기 전에 중단한다. 발행 중 예외가 발생하면 남은 메시지는 그 실행에서 보내지 않는다.

[노트북](../demo.ipynb)과 터미널 10번은 [미접수 차액을 회원별 계산으로 전달](../demo/src/main/java/demo/ProfitRelay.java)한다. [개인화 판정](personalized-profit.md)
