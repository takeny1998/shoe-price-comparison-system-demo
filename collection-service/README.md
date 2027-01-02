# 수집

신발 가격비교 시스템은 푸는 문제에 따라 네 서비스로 나뉩니다. 수집은 **들어온 가격이 어떤 상품과 사이즈인지 식별하고, 그 가격이 아직 맞는지 판단합니다.**

`collection-service` · [전체 소개](../README.md)

## 나온 이유

[문제를 나눈 과정](../README.md#문제를-나눈-과정)의 두 번째 단계입니다.

처음에는 식별이 [교체](../replacement-service/README.md) 안에 있었습니다. 상품명과 사이즈 표기가 제각각이라, 260 사이즈로 본 신발이 265로 밝혀지는 일은 가격과 상관없이 계속 생길 것이라고 예상했습니다. 그때마다 진행 중인 교체를 어디까지 되돌릴지 따지기는 어렵다고 봤습니다.

그래서 식별을 앞으로 떼어 냈습니다. **수집은 한 번만 하고, 식별이 바뀔 때마다 새 교체를 시작하게 했습니다.** 팔면 남는지, 누구에게 알릴지는 모르고 판단에 쓰지도 않습니다.

## 문제별 모델

| 문제 | 푸는 모델 | 지킬 것 |
|---|---|---|
| 새 가격이 온 것과 사이즈를 고친 것을 어떻게 구별하나? | [수집 기록](#수집-기록-collection)이 수집 번호와 식별 차수를 따로 가집니다 | 사이즈가 실제로 바뀔 때만 차수가 늘어납니다 |
| 늦게 도착한 지난 가격을 어떻게 알아보나? | [시장 상품](#시장-상품-product)이 지금 맞는 수집 하나를 가리킵니다 | 더 최근에 수집한 가격만 지금 가격이 됩니다 |
| 교체가 물어본 가격이 아직 맞나? | [승인](#승인-replacementapproval)이 수집 번호와 식별 차수를 모두 대조합니다 | 둘 다 같아야 승인하고, 다른 이유를 모두 답합니다 |

## 요구사항

- 식별한 결과가 바뀌면 틀린 상품에 쓴 가격을 지우고 맞는 상품으로 옮깁니다. ([R3](../docs/requirements.md#3-요구사항))
- 지난 결과는 비교하기 전에 취소합니다. ([R4](../docs/requirements.md#3-요구사항))

실제 시장에서 가격을 가져오고 상품을 식별하는 일은 만들지 않았습니다. 가격과 식별 결과를 입력으로 받습니다.

## 모델

```mermaid
classDiagram
    direction LR
    class Product["시장 상품 Product"] {
        marketId: 시장과 상품 코드
        tradeType: 구매 또는 판매
        collectionId: 지금 맞는 수집
    }
    class Collection["수집 기록 Collection"] {
        price: 가격
        period: 수집과 종료 시각
        itemId: 식별한 상품과 사이즈
        revision: 식별 차수
    }
    class ReplacementApproval["승인 ReplacementApproval"] {
        revision: 물어본 차수
        status: 승인, 거절, 취소
    }
    Product "1" <-- "*" Collection : 수집할 때마다 쌓인다
    Collection "1" <-- "*" ReplacementApproval : 교체가 물을 때마다 남긴다
```

## 수집 기록 `Collection`

가격을 한 번 읽은 기록입니다. 가격과 기간은 바꾸지 않고, 식별한 결과만 다시 정합니다.

| 일어난 일 | 수집 번호 | 식별 차수 | 이어지는 일 |
|---|---|---|---|
| 가격을 새로 수집함 | 새로 만듭니다 | 1부터 셉니다 | 새 교체 |
| 260으로 본 사이즈를 265로 고침 | 그대로입니다 | 늘어납니다 | **새 교체** |
| 같은 사이즈로 다시 식별함 | 그대로입니다 | 그대로입니다 | 없음 |

번호가 하나면 가격은 그대로인데 사이즈만 고친 경우를 새 가격과 구별할 수 없어 둘로 나눴습니다.

### 핵심 불변식

- **가격을 고치려면 새로 수집합니다.** 같은 수집 번호의 상품, 방향, 가격, 기간은 바뀌지 않습니다. (INV-2)
- **사이즈가 바뀔 때만 식별 차수가 늘어납니다.** (INV-3)

## 시장 상품 `Product`

한 시장에 올라온 상품 하나입니다. 가격이 여러 번 쌓여도 **지금 맞는 수집이 무엇인지** 하나만 가리킵니다. 늦게 도착했더라도 먼저 수집한 가격이면 바꾸지 않습니다.

## 승인 `ReplacementApproval`

교체가 가격을 반영한 뒤, 비교하기 직전에 "아직 맞는가"를 묻습니다.

```mermaid
flowchart LR
    S((" ")) -->|"교체가 물음"| A{"수집 번호가<br/>지금 것인가?"}
    A -->|"[예]"| B{"식별 차수가<br/>지금과 같은가?"}
    B -->|"[예]"| OK(["승인"]) --> E(((" ")))
    A & B -->|"[아니오]"| NO(["거절, 이유 기록"]) --> E
    style NO fill:#fbeee8,stroke:#b3441e,color:#7a2c10
    style S fill:#4b5b73,stroke:#4b5b73
    style E fill:#4b5b73,stroke:#4b5b73
```

승인한 직후에도 가격은 바뀔 수 있습니다. 그 빈틈을 어떻게 다루는지는 [가격 반영과 취소](../docs/saga.md#비교한-뒤에-새-가격이-오면)에 있습니다.

## 코드와 테스트

| 판단 | 코드 | 테스트 |
|---|---|---|
| 사이즈를 다시 식별함 | [CollectionDomainServiceImpl](collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `updateItem` | [CollectionDomainServiceImplTest](collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)의 `INV_3_식별이_바뀔_때만_차수가_늘고_현재_차수만_승인한다` |
| 아직 맞는 가격인지 | 같은 클래스의 `approveReplacement` | 같은 파일의 `PRE_3_수집과_차수를_각각_대조한다` |

[시연 노트북](../demo.ipynb)의 3번에서 사이즈를 고쳤을 때를 볼 수 있습니다.
