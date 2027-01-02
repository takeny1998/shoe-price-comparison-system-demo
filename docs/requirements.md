# 요구사항과 불변식

한 플랫폼에서 산 신발을 다른 플랫폼에 되팔 때 남는 금액을 찾고, 회원마다 다른 할인까지 반영해 알립니다. 이 문서는 그 과정에서 언제나 지키는 규칙을 모읍니다.

## 업무 목표

| 목표 | 방법 |
|---|---|
| 한쪽 가격이 바뀌면 바로 비교합니다 | 가격을 저장해 두고, 바뀐 쪽만 다시 수집합니다 |
| 지난 가격으로 알리지 않습니다 | 비교하기 전에 최신 가격인지 다시 확인하고, 아니면 취소합니다 |
| 회원이 실제로 얻을 수익으로 알립니다 | 남는 상품만 골라 회원마다 쓸 수 있는 할인으로 다시 계산합니다 |
| 한 회원의 실패가 다른 회원의 알림을 막지 않습니다 | 회원 한 명씩 계산하고 저장합니다 |

## 용어

| 용어 | 뜻 |
|---|---|
| 식별 차수 | 같은 수집을 몇 번째로 식별한 결과인지 나타내는 번호. 사이즈를 고치면 늘어납니다 |
| 변경 번호 | 시장이 가격을 한 번 반영할 때마다 붙이는 번호. 지금 가격을 누가 썼는지 알 수 있습니다 |
| 확정 | 최신인지 확인한 뒤 비교를 시작해, 더는 취소하지 않는 상태. 가격이 계속 맞다는 뜻은 아닙니다 |
| 차액 | 같은 상품의 판매가에서 구매가를 뺀 금액. 회원에게는 수익을 계산할 **기회**가 됩니다 |
| 할인 한도 | 회원이 쓸 수 있는 가장 큰 할인 금액 |

## 불변식

어떤 순서로 처리해도 깨지지 않아야 하는 규칙입니다. 테스트는 규칙마다 하나씩 적었고, 이름이 `INV_번호`로 시작하는 테스트가 더 있습니다.

| 번호 | 서비스 | 규칙 | 테스트 |
|---|---|---|---|
| INV-1 | 수집 | 가격의 종료 시각은 수집 시각보다 늦다. | [PriceValidityPeriodTest](../common/common-domain/src/test/java/demo/common/domain/valueobject/PriceValidityPeriodTest.java)<br/>`INV_1_수집과_같거나_이른_시각에_만료되는_가격은_없다` |
| INV-2 | 수집 | 같은 수집 번호의 상품·방향·가격·기간은 바뀌지 않는다. | [CollectionDomainServiceImplTest](../collection-service/collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)<br/>`INV_2_재식별해도_관측값을_유지한다` |
| INV-3 | 수집 | 같은 수집에서 품목이 바뀔 때만 식별 차수가 증가한다. | [CollectionDomainServiceImplTest](../collection-service/collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)<br/>`INV_3_식별이_바뀔_때만_차수가_늘고_현재_차수만_승인한다` |
| INV-4 | 교체 | 한 교체는 허용된 상태로만 진행하며 승인·취소 후 다시 열리지 않는다. | [ReplacementDomainServiceImplTest](../replacement-service/replacement-domain/replacement-domain-core/src/test/java/demo/replacement/domain/ReplacementDomainServiceImplTest.java)<br/>`INV_4_재초기화하거나_승인을_번복할_수_없다` |
| INV-5 | 교체 | 교체 취소가 끝나도 처음 거절된 이유가 남는다. | [ReplacementDomainServiceImplTest](../replacement-service/replacement-domain/replacement-domain-core/src/test/java/demo/replacement/domain/ReplacementDomainServiceImplTest.java)<br/>`INV_5_보상_후에도_승인_거절_사유를_보존한다` |
| INV-6 | 시장 | 늦게 들어온 과거 변경이 더 최근 관측을 밀어내지 않는다. 같은 시각이면 식별 차수를 대조한다. | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)<br/>`INV_6_도착_순서와_무관하게_최신_가격을_유지한다` |
| INV-7 | 시장 | 확정된 변경은 보상하지 않는다. 취소 대상이 쓴 항목만 되돌리고 취소된 선행 가격을 다시 활성화하지 않는다. | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java)<br/>`INV_7_늦은_보상은_새_가격을_덮거나_취소된_가격을_살리지_않는다` |
| INV-8 | 시장 | 차액 한 건은 같은 품목의 두 가격과 각 변경 번호를 보존하며 판매가가 더 높다. | [ComparisonDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/ComparisonDomainServiceImplTest.java)<br/>`INV_8_같은_품목의_활성_미만료_가격에서_양수_차액만_남긴다` |
| INV-9 | 회원별 알림 | 이미 접수한 기회 번호에 다른 가격을 붙일 수 없다. | [MemberApplicationServiceTest](../notification-service/notification-domain/notification-application-service/src/test/java/demo/personal/application/MemberApplicationServiceTest.java)<br/>`refusesChangedPricesBeforeReadingAnyNewSubscribers` |
| INV-10 | 회원별 알림 | 한 기회·회원의 최초 요청에 기록한 할인 한도는 이후 설정으로 바뀌지 않는다. | [NotificationDomainServiceTest](../notification-service/notification-domain/notification-domain-core/src/test/java/demo/personal/domain/NotificationDomainServiceTest.java)<br/>`INV_10_응답_순서와_무관하게_최초_할인과_현재_설정을_사용한다` |
| INV-11 | 회원별 알림 | 견적은 원래 기회와 회원에 속해야 한다. 계산 성공 시 실구매가와 수익은 평가 시 구매 기준가·적용 할인·후보 판매가와 일치한다. | [NotificationDomainServiceTest](../notification-service/notification-domain/notification-domain-core/src/test/java/demo/personal/domain/NotificationDomainServiceTest.java)<br/>`INV_11_요청_당시_할인으로_원가와_수익을_대조한다` |
| INV-12 | 회원별 알림 | 완료한 평가를 덮어쓰지 않는다. 전달 대상으로 결정한 건만 전송 대기에 넣는다. | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)<br/>`INV_12_실패한_A만_다시_전달한다` |
| INV-13 | 회원별 알림 | 접수된 차액 번호는 회원별 기회 번호와 같다. 같은 차액·회원의 견적은 반복 접수해도 늘지 않는다. 같은 금액의 새 차액은 별개다. | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java)<br/>`INV_13_같은_금액의_새_차액은_각각_전달하고_이미_접수한_차액은_다시_보내지_않는다` |
| INV-14 | 시장 | 복원 가격은 시장 상품별 완료·취소 변경의 최신 수집 시각과 일치하고 출처 변경이 완료 상태일 때만 새 비교에 참여한다. 같은 수집의 식별 차수는 이 기준을 바꾸지 않는다. | [MarketConfigurationTest](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java)<br/>`cancelledNewCollectionRestoresPriceButOnlyANewerCollectionCanCompare` |

## 판단하는 때의 조건

시간이 지나면 답이 달라질 수 있어, 판단하는 때에만 확인합니다.

| 번호 | 확인하는 것 | 맞지 않으면 |
|---|---|---|
| PRE-1 | 시장에 반영된 최신 수집의 활성 가격이며 종료 시각 전인가 | 현재 값이나 이력을 지우지 않고 이번 비교에서 제외한다. |
| PRE-2 | 같은 상품의 더 늦은 수집인가 | 기존 최신 수집을 유지한다. 같은 번호의 재수신은 원본을 먼저 대조한다. |
| PRE-3 | 승인 시 현재 수집과 요청 차수가 모두 맞는가 | 어긋난 근거를 모두 회신한다. 승인 취소는 최초 승인과 대조한다. |
| PRE-4 | 판매가가 선별가보다 높은가 | 회원 조회와 요청을 생략한다. 이미 등록된 기회라면 가격 충돌부터 확인한다. |
| PRE-5 | 계산 성공 후 현재 구독 중이고 수익이 양수이며 기준 이상이고 전달처가 있는가 | 구독 해제, 수익 없음, 기준 미달, 전달처 없음 순으로 첫 사유를 남긴다. |
