# 비동기 가격비교 시스템

기존 공개 데모에서 수집, 교체 및 시장 가격비교 업무를 분리하는 중입니다.

이 디렉터리는 독립 Maven 프로젝트이며 기존 루트 프로젝트와 개인화 수익 계산에 의존하지 않습니다. 수집·식별·승인을 Collection 업무로 분리하고, 외부 상품 식별 결과는 내부 ItemId로 직접 받습니다. 기존 Integration / Opportunity의 교체·가격비교 실행 흐름은 후속 CP까지 보존합니다. Catalog 관리 및 개인화 알림 발행은 포함하지 않습니다.

## 실행 방법

Java 21 및 Maven Wrapper를 사용합니다.

```sh
cd price-comparison
./mvnw clean package -Dmaven.test.skip=true
java -jar demo/target/price-comparison-demo-1.0.0-SNAPSHOT.jar
```

CP03~CP05에서 Replacement / Market 모델과 메시지 계약을 정렬하고, CP06에서 설계 근거와 코드 탐색 경로를 문서화합니다. 실제 운영 성능과 외부 시장 연동은 이 프로젝트의 검증 범위가 아닙니다.
