# 회원별 견적과 알림

[전체 흐름](../../README.md) · [판단 코드와 시험](../../docs/domain/notification.md)

[시장](../../price-comparison/market-service/README.md)이 찾은 차액은 가장 유리한 조건에서의 수익 기회다. **회원별 알림**은 누가 어떤 할인을 쓸 수 있는지, 각자의 최소 수익과 구독 조건을 충족하는지 판단한다.

한 후보가 두 회원에게 넘어오더라도 한 명의 예약 실패로 두 명을 다시 처리할 이유는 없다. 차액 번호와 회원 번호로 각 요청을 구분한다. [노트북에서 B의 예약만 실패시키기](../../demo.ipynb#split) · [회원별 저장과 복구 시험](../../demo/src/test/java/demo/NotebookTest.java#L49-L68)

## 견적을 기다리는 동안 회원 설정이 바뀌면

아래 단독 시연에서는 구매가 10만 원과 판매가 15만 원을 고정하고 A의 설정만 바꾼다.

```mermaid
sequenceDiagram
    participant P as 시장 차액
    participant M as 회원 A
    participant Q as 견적 요청
    participant N as 알림 평가
    participant D as 모의 전달
    P->>Q: 차액 번호와 두 가격
    M->>Q: 구독 중 · 할인 5천 원
    Q->>Q: 기회와 회원별로 할인 고정
    Q-->>P: 회원별 요청 접수
    M->>N: 할인 0원 · 최소 수익 6만 원으로 변경
    Q-->>N: 실구매가 9만 5천 원 · 수익 5만 5천 원
    N->>M: 현재 구독·최소 수익·전달처 조회
    alt 현재 기준 미달
        N->>N: 미달 사유 저장 · 요청 완료
    else 현재 기준 충족 및 전달 가능
        N-->>D: 전달 요청 저장
        D->>D: 성공한 건만 완료
    end
```

- `Opportunity`는 한 쌍의 가격을 고정한다. `QuoteRequest`는 그 기회에 참여한 회원과 **요청 당시 할인 한도**(단독 시연에서는 고정 할인액)을 보존한다.
- `Quote.Calculated`는 원가와 수익을 대조한다. `Quote.Rejected`는 계산할 수 없었던 이유를 남긴다. 거절을 수익 0원으로 표시하지 않는다.
- `Member`는 **평가 시점**의 설정으로 전달 여부를 정한다. `Notification`은 견적·판정·당시 최소 수익을 남긴다. 전달 실패로 다시 시도할 때 견적을 새로 만들지 않는다.

[노트북 4절](../../demo.ipynb)은 요청과 응답 사이에서 설정을 변경한다. [회원의 판단 순서](notification-domain/notification-domain-core/src/main/java/demo/personal/domain/Member.java#L16) · [전달처 복구 후 같은 기회 재요청](notification-container/src/test/java/demo/personal/container/NotificationConfigurationTest.java#L515)

[메서드별 판단과 시험](../../docs/domain/notification.md) · [업무 규칙](../../docs/requirements.md) · [실행 방법](../README.md)
