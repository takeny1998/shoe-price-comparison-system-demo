# 실행 환경과 관찰 지점

[노트북](../demo.ipynb) · [가격 변경과 알림 사이의 일관성](architecture.md) · [터미널 실행 기록](replay.md)

## 무엇을 바꾸고 무엇을 비교하는가

1. [외부 응답 대기 줄이기](../demo.ipynb#reuse)에서 판매가 한 건에 구매가 두 건을 넣는다. 차액 두 건이 같은 판매가 변경 번호를 가리킨다. [승인이 늦으면](../demo.ipynb#approval) 이미 기록한 차액과 최신 견적이 갈린다.
2. [회원별 계산 줄이기](../demo.ipynb#members)에서 할인 없는 거래의 견적 요청이 0건인지 확인한다. 후보가 생기면 같은 가격에서도 A와 B의 수익이 달라진다. [B의 전달 예약만 거절하면](../demo.ipynb#split) B만 재평가한다.

## Jupyter

JDK 21, Python 3.12에서 확인했다. 저장소 루트에서 실행한다. Maven Wrapper가 포함되어 있다.

```sh
uv run --python 3.12 --with-requirements notebooks/requirements.txt jupyter lab demo.ipynb
```

기존 Python 환경에서는 다음 두 명령으로 같은 노트북을 연다.

```sh
python -m pip install -r notebooks/requirements.txt
jupyter lab demo.ipynb
```

첫 셀은 [Python 입출력 코드](../notebook_client.py)를 통해 Maven으로 실행 파일을 만들고 단계별 실험용 Java 프로세스를 연다. 별도 프로세스에서 `cases`를 실행해 저장 가격 재사용과 두 회원의 수익·전달 결과를 먼저 표시한다. 이 실행은 단계별 실험 데이터를 바꾸지 않는다. 커널에서 `run`을 호출하면 [명령 처리기](../demo/src/main/java/demo/NotebookCommands.java)가 한 줄의 JSON을 받아 [시연 세션](../demo/src/main/java/demo/Notebook.java)에 전달한다. 출력의 `result`에 Java의 반환값이 들어 있다. 첫 셀을 다시 실행하면 이전 프로세스가 닫힌다.

## 입력과 상태

할인 목록을 생략하면 할인은 없다. 목록의 각 금액은 기준가보다 작은 양의 정수다. 시장에는 가장 낮은 구매가를 반영한다. 견적에서는 최신 목록 중 요청 시 한도 이하인 최대 할인 하나를 기준가에서 뺀다. 해당하는 할인이 없으면 기준가 그대로 계산한다.

|명령|입력|관찰 대상|
|---|---|---|
|`reset`|선택값 `failFirst=True`|새 시장과 회원 저장소. 지정하면 A의 첫 모의 전달만 실패|
|`sell`, `buy`|원 단위 `price`. `buy`와 `hold`는 선택값 `discounts=[5000,16000]` 지원|수집·교체 번호, 현재 가격, 비교 이력과 양쪽 변경 번호|
|`hold`, `resume`|보류할 구매가, 재개 시 입력 없음|승인 전 시장 반영과 늦은 거절에 따른 보상|
|`holdCorrection`|260으로 식별된 `collectionId`|같은 수집을 다른 사이즈로 정정하고 승인 보류. 260의 활성 가격이 없으면 `activePrice`는 `null`|
|`collectOnly`|구매가 `price`|할인 없는 새 기준가를 보관하고 수집 번호만 반환. 보류한 승인의 근거가 바뀌지만 시장에는 새 변경이 도착하지 않음|
|`request`|금액 입력 없음|미발행 차액별 접수 결과와 회원별 할인 한도|
|`settings`|A의 `discount`, `minimum`, `subscribed`|현재 설정. 이미 접수한 할인 한도는 유지|
|`evaluate`|없음|견적별 실구매가·수익 또는 계산 거절 사유, 판정 당시 기준|
|`failReservationForB`|없음|회원별 저장 실험에서 B의 전달 예약만 H2 제약으로 거절한다. 이 호출이 끝나면 제약을 해제한다.|
|`progress`|없음|회원별 견적 완료 여부, 저장된 판정, 미전송 예약을 조회한다. 판정이 롤백되면 `decision`은 `null`이다.|
|`deliver`|없음|해당 시도의 모의 전달 기록과 성공한 기회·회원 키|

관측 시각은 입력마다 1밀리초씩 전진한다. 시장의 비교 시각은 고정돼 있어 셀 사이의 실제 대기 시간은 만료 조건에 영향을 주지 않는다. 만료 경계는 터미널 6번이 재현한다.

## 실행 순서를 바꾸면 달라지는 결과

- 같은 `buy` 셀을 두 번 실행하면 같은 금액이라도 관측 두 건이다. 현재 가격을 덮어쓰지만 기존 차액은 이력에 남는다.
- `request`를 반복하면 완료 표시가 끝난 차액은 다시 나오지 않는다. 첫 요청과 두 번째 요청 사이에 A의 설정을 바꿔도 첫 견적의 할인 한도는 바뀌지 않는다.
- `hold` 직후 판매가를 먼저 넣으면 보류 중인 구매가와 비교할 수 있다. 보류한 변경이 취소돼도 과거 차액은 자동 철회되지 않는다. [설계상 한계](architecture.md#보장하지-않는-것)

## 터미널

```sh
java Demo.java cases
```

[대표 사례](../README.md)는 먼저 판매가를 한 번 저장해 두 차액을 만든다. 이어서 첫 사례는 최신 수집가만, 두 번째 사례는 제공하는 할인 목록만 바꾼다. 네 번의 모의 전달은 순서대로 없음, A, A, 없음이다.

### 다른 입력 실험

```sh
java Demo.java integrated 120000 165000
java Demo.java 10
java Demo.java tour
```

위 세 명령은 대표 사례와 입력이 다르다. `integrated`는 구매 기준가와 판매가를 직접 받고 A의 최소 수익은 기본값인 5만 원을 사용한다. `tour`는 가격 유지·복원과 회원별 기준 변경을 분리해 재현하는 기존 네 장면이다. 메뉴 7은 개인화 단독 입력, 10은 저장된 차액으로 개인화까지 진행하는 통합 입력이다. [메뉴별 기록](replay.md)
