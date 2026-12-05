# 데이터 생명주기

1. 가상 시장별 관측을 수용합니다. Product가 현재 관측 ID를 정하고, 관측은 원시 가격과 시각을 보존합니다.
2. Catalog가 시장 바인딩의 현재 소유권을 조회합니다. 해석이 바뀌면 `Observation`의 Revision이 증가합니다. 같은 식별 결과를 다시 받으면 기존 Revision을 유지합니다.
3. 새 해석은 통합 생성 요청으로 이어집니다. 새 요청 흐름에는 새 `flowId`를 사용하고, 전달을 재시도할 때는 기존 ID를 유지합니다.
4. Integration이 회차를 만들고 기여 요청을 기록합니다. Opportunity는 최신 상태보다 오래된 기여를 거절하고, 시장 상태를 바꾸기 전에 이력을 기록합니다.
5. 기여 완료 응답을 받은 Integration이 Product에 승인을 요청합니다. Product는 현재 관측 ID와 해석 Revision을 독립적으로 확인합니다.
6. 승인이 실패하면 기여 취소를 요청합니다. Opportunity는 시장 상태의 `IntegrationId`가 취소 요청 회차와 일치할 때만 상태를 변경합니다. 선행 활성 상태를 만든 기여가 여전히 완료 상태이면 해당 상태를 복원합니다. 선행 기여가 취소됐으면 현재 상태를 비활성화합니다. 보상 완료 응답이 통합 회차를 취소 상태로 닫습니다.
7. 승인이 성공하면 Integration이 공개 요청을 기록합니다. Opportunity는 현재 유효한 구매·판매 상태를 다시 비교합니다. 공개 시각, Profit과 알림 발행 의무를 메모리 상태 한 번으로 확정합니다.
8. 공개 Profit이 회원별 후보로 분배됩니다. Product는 해당 관측으로 개인화 견적을 계산하고, Member는 구독과 최소 수익 또는 전달 대상 여부를 평가합니다.
9. 적격 알림의 전달 의무를 기록합니다. 모의 전달에 성공한 항목을 완료 처리하고 실패 항목은 같은 ID로 재시도합니다.
10. 별도 `ProfitQueryHandler`가 공개 확정된 결과를 조회합니다.

| 식별자 | 전달 범위 |
| --- | --- |
| `ObservationId`, Revision | Product 관측·해석 → Integration 생성 → 기여 → Product 승인 |
| `ProductId` | 관측 → 통합·기여 Line → 시장 상태 → Profit 양쪽 출처 → 회원별 Product 견적 |
| `IntegrationId`, `ContributionId` | 통합·기여 저장 → 응답 → Saga 상관 대조 |
| `sagaId` | 통합 기여와 승인·보상 응답의 회차, 또는 회원별 견적 응답의 독립 회차 |
| `ProfitId`, `MemberId` | 공개 결과 → 회원별 후보 → 견적 응답 → 알림 및 전달 |
| `messageId` | 개별 발행 의무와 재전달 |
