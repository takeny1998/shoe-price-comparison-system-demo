# 모듈 설계

**업무 규칙은 제가 직접 보고, 저장과 메시지 같은 기술은 AI에 맡길 수 있게 하는 것**이 모듈을 나눈 기준입니다. 네 서비스로 나눈 이유는 [구조와 한계](architecture.md#나눈-기준)에 있습니다.

## 1. 도메인과 기술의 분리

**문제.** AI가 쓴 코드를 모두 읽을 수는 없습니다. 업무 규칙이 JPA 질의나 메시지 처리에 섞여 있으면, 규칙이 맞는지 보려고 기술 코드까지 읽어야 합니다.

**결정.** 규칙은 `*-domain-core`에만 둡니다. 이 모듈은 Spring, JPA, 메시지를 모르고, 바깥 모듈이 모두 도메인을 향해 의존합니다(헥사고날 아키텍처).

```mermaid
flowchart TB
    C["*-container<br/>실행 조립"]
    D["*-data-access<br/>저장과 조회"]
    K["*-messaging<br/>메시지 수신과 발행"]
    A["*-application-service<br/>트랜잭션, Saga, outbox, 입출력 포트"]
    CORE["<b>*-domain-core</b><br/>업무 규칙과 불변식"]
    COMMON["common-domain<br/>함께 쓰는 값"]

    C --> D & K
    D & K --> A
    A --> CORE
    CORE --> COMMON
    style CORE fill:#fbeee8,stroke:#b3441e,color:#7a2c10
```

화살표는 "의존한다"는 뜻이고, 붉은색은 제가 직접 보는 곳입니다.

**이유**

- **볼 곳이 정해집니다.** 도메인은 결과와 [불변식](requirements.md#5-불변식)을 직접 확인하고, 나머지는 [정해 둔 규칙](../AGENTS.md)과 다른 곳만 봅니다.
- **규칙만 따로 확인합니다.** 도메인 테스트는 Spring도 DB도 띄우지 않습니다.
- **문제가 어디에 있는지 빨리 좁힙니다.** 모듈마다 맡은 일이 하나라, 저장이 느리면 `*-data-access`부터 봅니다.

**단점.** 도메인 객체, JPA 엔티티, 메시지가 따로 있어 서로 옮겨 담는 변환 코드가 필요합니다.

## 2. Maven 모듈 분리

**문제.** 한 모듈 안에서 패키지만 나누면, 도메인이 JPA를 쓰는 실수를 사람이 찾아야 합니다.

**결정.** 층마다 Maven 모듈을 둡니다. `*-domain-core`가 의존하는 모듈은 `common-domain`뿐이라, **JPA를 쓰면 컴파일되지 않습니다.**

```text
shoe-price-comparison-system-demo
├── common
│   ├── common-domain             식별자, 금액, 유효기간
│   ├── common-application        입력 검증
│   ├── common-messaging          서비스가 주고받는 메시지
│   └── common-data-access        네 서비스가 똑같이 쓰는 DB, 트랜잭션 설정
├── infrastructure
│   ├── outbox
│   └── saga
├── collection-service            수집: 어떤 상품이고, 아직 맞는가
│   ├── collection-domain
│   │   ├── collection-domain-core
│   │   └── collection-application-service
│   ├── collection-data-access
│   ├── collection-messaging
│   └── collection-container
├── replacement-service           교체: 비교할 것인가, 되돌릴 것인가 (같은 구조)
├── market-service                시장: 지금 팔면 남는가 (같은 구조)
├── notification-service          회원별 알림: 이 회원에게도 남는가 (같은 구조)
└── demo                          네 서비스를 이어 노트북에서 실행
```

| 모듈 | 역할 | 이유 |
|---|---|---|
| `*-domain-core` | 업무 규칙 | 기술 없이 읽고 확인합니다 |
| `*-application-service` | 트랜잭션, Saga의 진행, outbox 기록, 입출력 포트 | 업무의 순서를 한곳에서 읽습니다 |
| `*-data-access` | JPA 엔티티, 저장과 조회 | 저장 방식을 바꿔도 규칙은 그대로입니다 |
| `*-messaging` | 메시지 수신과 발행 | 메시지의 모양이 바뀌어도 업무 코드까지 번지지 않습니다 |
| `*-container` | 도메인 서비스 등록, 받을 메시지 연결 | 무엇을 조립하는지 파일 하나로 보입니다 |

**단점.** `pom.xml`이 38개입니다. 더 늘지 않게, 새 모듈을 만들기 전에 기존 모듈에서 맡을 곳을 찾습니다.

## 3. 같은 이름, 같은 자리

구조와 이름은 [food-ordering-system](https://github.com/agelenler/food-ordering-system)을 따랐고, 네 서비스가 같습니다. **한 서비스를 읽으면 나머지에서도 같은 자리를 찾을 수 있습니다.**

| 찾는 것 | 모듈과 패키지 | 이름 |
|---|---|---|
| 업무 규칙 | `*-domain-core`의 `domain` | `*DomainService` |
| 밖에서 부르는 입구 | `*-application-service`의 `ports/input/service` | `*ApplicationService` |
| 메시지가 들어오는 입구 | `*-application-service`의 `ports/input/message/listener` | `*MessageListener` |
| 저장소와 발행의 약속 | `*-application-service`의 `ports/output` | `*Repository`, `*MessagePublisher` |
| 저장소 구현 | `*-data-access`의 `<집계>/adapter`. 보낼 메시지는 `outbox/adapter` | `*RepositoryImpl` |
| 값을 옮겨 담는 곳 | 모듈마다 `mapper` | `*DataMapper`, `*DataAccessMapper`, `*MessagingDataMapper` |

회원별 알림만 다른 곳이 하나 있습니다. 나머지 서비스는 보낼 메시지를 outbox에 저장하지만, 회원별 알림은 **계산할 회원과 보낼 알림**을 저장해 두고 한 명씩 꺼냅니다. 그래서 `outbox/model`이 없습니다.

## 4. 책임

| 위치 | 책임 |
|---|---|
| 도메인 서비스 | 여러 객체를 받아 규칙을 판단하고, 일어난 일을 이벤트로 돌려줍니다 |
| 엔티티 | 자기 상태만으로 알 수 있는 것을 판단합니다 |
| 응용 서비스 | 조회하고, 도메인을 부르고, 결과와 보낼 메시지를 함께 저장합니다. 업무 조건을 다시 판단하지 않습니다 |

도메인 서비스가 `boolean`이 아니라 이벤트를 돌려주기 때문에, 응용 서비스는 **무엇이 일어났는지**만 보고 저장하거나 메시지를 남깁니다. 시장의 [UpdateDomainServiceImpl](../market-service/market-domain/market-domain-core/src/main/java/demo/market/domain/UpdateDomainServiceImpl.java)과 [UpdateMessageListenerImpl](../market-service/market-domain/market-application-service/src/main/java/demo/market/application/UpdateMessageListenerImpl.java)을 나란히 보면 됩니다.
