# 테스트

JDK 21만 있으면 됩니다. DB나 메시지 서버는 필요 없습니다.

```sh
./mvnw clean verify
```

## 계층마다 확인하는 것

| 계층 | 확인하는 것 | 먼저 볼 테스트 |
|---|---|---|
| 도메인 | 업무 규칙. DB 없이 실행합니다 | [UpdateDomainServiceImplTest](../market-service/market-domain/market-domain-core/src/test/java/demo/market/domain/UpdateDomainServiceImplTest.java) |
| 응용 | 같은 메시지가 다시 오거나 답이 어긋날 때의 처리 | [ReplacementUpdateSagaTest](../replacement-service/replacement-domain/replacement-application-service/src/test/java/demo/replacement/application/ReplacementUpdateSagaTest.java) |
| 저장과 트랜잭션 | 저장에 실패했을 때 함께 롤백되는 범위. H2로 실행합니다 | [MarketConfigurationTest](../market-service/market-container/src/test/java/demo/market/container/MarketConfigurationTest.java), [NotificationConfigurationTest](../notification-service/notification-container/src/test/java/demo/notification/container/NotificationConfigurationTest.java) |
| 전체 흐름 | 수집부터 알림 전송까지 | [NotebookTest](../demo/src/test/java/demo/NotebookTest.java) |
| 시연 | [여섯 상황](demo.md)의 결과와, 실행 결과에 적은 테스트가 실제로 있는지 | [UseCasesTest](../demo/src/test/java/demo/UseCasesTest.java) |

불변식을 확인하는 테스트는 이름이 [불변식 번호](requirements.md#5-불변식)로 시작합니다. 번호로 검색하면 규칙마다 확인하는 상황을 찾을 수 있습니다.

저장 실패를 확인하는 테스트는 DB 제약을 일부러 어기므로, 통과해도 로그에 오류가 나옵니다.

## 노트북

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt python notebooks/verify.py
```

새 커널에서 모든 셀을 실행해, 상황마다의 결과와 노트북에 저장된 출력이 맞는지 확인합니다. 시연을 일부러 바꿨으면 기대하는 결과를 먼저 고치고 `--refresh-preview`를 붙여 저장된 출력을 갱신합니다.

확인하지 않는 것은 [구조와 한계](architecture.md#보장하지-않는-것)에 있습니다.
