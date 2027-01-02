# 수집

시장에서 읽은 가격을 저장하고, 그 가격이 **어떤 상품과 사이즈인지, 아직 최신인지**를 판단합니다.

## 나온 이유

처음에는 식별이 [교체](../replacement-service/README.md) 안에 있었습니다. 260으로 본 신발이 265로 밝혀지는 일은 가격과 상관없이 계속 생길 것이라고 예상했고, 그때마다 어디까지 되돌릴지 따지기는 어렵다고 봤습니다. 그래서 식별을 앞으로 떼어 내, **수집은 한 번만 하고 식별이 바뀔 때마다 새 교체를 시작하게 했습니다.**

## 수집 번호와 식별 차수가 따로 있는 이유

가격이 바뀌는 것과 상품을 다시 식별하는 것은 다른 일입니다. 번호가 하나면 가격은 그대로인데 사이즈만 고친 경우를 새 가격과 구별할 수 없습니다.

| 일어난 일 | 수집 번호 | 식별 차수 |
|---|---|---|
| 같은 10만 원을 다시 수집함 | 바뀝니다 | 처음부터 다시 셉니다 |
| 260으로 본 사이즈를 265로 고침 | 그대로입니다 | 1에서 2로 늘어납니다 |
| 같은 사이즈로 다시 식별함 | 그대로입니다 | 그대로입니다 |

[교체](../replacement-service/README.md)가 비교를 시작하기 전에 물어보면, 두 번호가 모두 지금과 같을 때만 승인합니다.

```mermaid
flowchart LR
    Q["비교해도 되는가"] --> A{"수집 번호가<br/>최신인가"} -->|"예"| B{"식별 차수가<br/>지금과 같은가"} -->|"예"| OK["승인"]
    A & B -->|"아니오"| NO["거절, 이유를 모두 답함"]
```

- 판단: [CollectionDomainServiceImpl](collection-domain/collection-domain-core/src/main/java/demo/collection/domain/CollectionDomainServiceImpl.java)의 `approveReplacement`
- 테스트: [CollectionDomainServiceImplTest](collection-domain/collection-domain-core/src/test/java/demo/collection/domain/CollectionDomainServiceImplTest.java)의 `PRE_3_수집과_차수를_각각_대조한다`
- 직접 보기: `java Demo.java`의 3번
