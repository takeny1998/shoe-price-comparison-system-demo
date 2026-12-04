# 세 시연의 데이터 생명주기

## 공개 회차

1. Product는 불변 관측을 보존하고 별도의 식별 해석 Revision을 관리합니다. Catalog는 매핑 Revision을 소유합니다.
2. Integration `start()`는 현재 Observation ID, Product 해석 Revision, Catalog 매핑 Revision을 Key로 보존하고 `ContributionRequested`를 큐에 게시합니다.
3. `ScenarioQueue.runNext()` 실행 시에만 Contribution 처리와 Opportunity 시장 가격 반영이 일어납니다. 성공 시 `ApprovalRequested`를 게시합니다.
4. 다음 실행에서 Product 현재 ID·Revision 및 Catalog 매핑을 확인합니다. 무효한 회차는 `CompensationRequested`를 발행하고 조건부 복원으로 종료합니다.
5. 승인된 회차는 `ReleaseRequested`에 도달합니다. Opportunity는 현재 유효 BUY/SELL 전체를 평가하고, MemoryStore는 공개 스냅샷·회차·Outbox를 모의 원자 상태 교체로 확정합니다.

큐는 프로세스 한 개에서만 동작하며 네트워크/영속 복구를 보증하지 않습니다. 이전 `contribute/approve/release` 직접 호출은 기존 S01~S07 회귀 검증의 대조 경로로 보존됩니다.

## 개인화

공통 게시 후보 ID는 개인화 정보를 보유하지 않습니다. Member는 대상 회원 각각의 최소 차액 조건을 소유하고 Product가 공개한 합성 견적 입력 포트를 실행 대역을 통해 요청합니다. 그 결과를 `ELIGIBLE`, `BELOW_THRESHOLD`, `CALCULATION_FAILED`로 구분하며 적격인 경우만 전달 의무를 생성합니다. 원본 운영 수익·할인 정책은 사용하지 않습니다.

## 알림

수신자별 작업은 독립적인 `PENDING/SENT` 상태와 시도 횟수를 가집니다. A 실패 뒤 B 성공, A 재시도 후 B의 시도 횟수가 유지되는지 확인합니다.
