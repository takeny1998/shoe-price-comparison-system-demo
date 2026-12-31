"""Jupyter와 통합 실행 파일 사이의 한 줄 JSON 입출력."""
import atexit
import json
import os
from pathlib import Path
import subprocess

from IPython.display import display

ROOT = Path(__file__).resolve().parent


class Demo:
    def __init__(self):
        wrapper = ["cmd", "/c", "mvnw.cmd"] if os.name == "nt" else ["sh", "mvnw"]
        subprocess.run(
            [*wrapper, "-q", "-B", "-ntp", "-pl", "demo", "-am", "package", "-Dmaven.test.skip=true"],
            cwd=ROOT, check=True,
        )
        self.command = ["java", "-Djava.util.logging.config.file=docs/demo-logging.properties",
                        "-jar", "demo/target/demo.jar"]
        self.process = subprocess.Popen(
            [*self.command, "notebook"],
            cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE, encoding="utf-8",
        )
        atexit.register(self.close)

    def show_cases(self):
        cases = subprocess.run([*self.command, "cases"], cwd=ROOT, check=True,
                               stdout=subprocess.PIPE, encoding="utf-8")
        for line in cases.stdout.splitlines():
            if line.startswith(("1. ", "2. ", "새 수집 ", "시장 구매가 ", "할인 목록 ", "A · ", "모의 전달 ")):
                print(line, end=" → " if line.startswith("A · ") else "\n")

    def __call__(self, action, **inputs):
        request = {"action": action, **inputs}
        line = json.dumps(request, ensure_ascii=False, allow_nan=False)
        print("요청", line)
        self.process.stdin.write(line + "\n")
        self.process.stdin.flush()
        response = self.process.stdout.readline()
        if not response:
            raise RuntimeError("Java 프로세스가 종료됐습니다. 첫 셀부터 다시 실행하세요.")
        data = json.loads(response)
        display({"application/json": data, "text/plain": json.dumps(data, ensure_ascii=False, indent=2)},
                raw=True, metadata={"application/json": {"expanded": False}})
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
