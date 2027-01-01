"""Jupyter와 통합 실행 파일 사이의 한 줄 JSON 입출력."""
import atexit
from html import escape
import json
import os
from pathlib import Path
import subprocess

from IPython.display import clear_output, display

ROOT = Path(__file__).resolve().parent


class Demo:
    def __init__(self):
        wrapper = ["cmd", "/c", "mvnw.cmd"] if os.name == "nt" else ["sh", "mvnw"]
        print("데모를 빌드하고 있습니다. 첫 실행에는 Maven과 의존성을 내려받습니다.", flush=True)
        subprocess.run(
            [*wrapper, "-q", "-B", "-ntp", "-pl", "demo", "-am", "package", "-Dmaven.test.skip=true"],
            cwd=ROOT, check=True,
        )
        self.command = ["java", "-Djava.util.logging.config.file=docs/demo-logging.properties",
                        "-jar", "demo/target/demo.jar"]
        self._start()

    def _start(self):
        self.process = subprocess.Popen(
            [*self.command, "notebook"],
            cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE, encoding="utf-8",
        )
        atexit.register(self.close)

    def show_cases(self):
        clear_output(wait=True)
        print("빌드 완료 · 저장한 판매가로 가격을 비교하고 회원별 수익을 계산하고 있습니다.", flush=True)
        cases = subprocess.run([*self.command, "cases"], cwd=ROOT, check=True,
                               stdout=subprocess.PIPE, encoding="utf-8")
        clear_output(wait=True)
        print(cases.stdout, end="")

    def __call__(self, action, **inputs):
        if self.process.poll() is not None:
            if action != "reset":
                raise RuntimeError("실험이 끝났습니다. 해당 실험의 reset 셀부터 실행하세요.")
            self._start()
        request = {"action": action, **inputs}
        line = json.dumps(request, ensure_ascii=False, allow_nan=False)
        self.process.stdin.write(line + "\n")
        self.process.stdin.flush()
        response = self.process.stdout.readline()
        if not response:
            raise RuntimeError("Java 프로세스가 종료됐습니다. 첫 셀부터 다시 실행하세요.")
        data = json.loads(response)
        payload = json.dumps({"요청": request, "응답": data}, ensure_ascii=False, indent=2)
        details = (f"<details><summary>{escape(action)} · 요청과 응답</summary>"
                   f"<pre>{escape(payload)}</pre></details>")
        display({"text/html": details, "text/plain": payload}, raw=True)
        if "error" in data:
            raise ValueError(data["error"])
        return data["result"]

    def close(self):
        if self.process.poll() is None:
            self.process.stdin.close()
            self.process.wait()
        atexit.unregister(self.close)


def show_results(rows, delivery, base=None):
    for row in rows:
        member, result = row["request"]["memberId"], row["notification"]
        quote = result["quote"]
        if base is not None:
            print(f"{member} · 한도 {row['request']['discountWon']:,}원 · 적용 할인 {base - quote['netCostWon']:,}원")
        print(f"{member} · 실구매가 {quote['netCostWon']:,}원 · 수익 {quote['profitWon']:,}원"
              f" · 기준 {result['minimumProfitWon']:,}원 · {result['decision']}")
    print("모의 전달", ", ".join(key["memberId"] for key in delivery["sent"]) or "없음")


def format_spreads(history):
    return ", ".join(f"{row['amountWon']:,}원" for row in history) or "없음"


def show_candidate(plain, selected):
    previous = {row["id"] for row in plain["history"]}
    added = [row for row in selected["history"] if row["id"] not in previous]
    print(f"선별가 {selected['activePrice']:,}원 · 새 후보 차액 {format_spreads(added)}")
