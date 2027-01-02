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
        self.command = ["java", "-Djava.util.logging.config.file=notebooks/logging.properties",
                        "-jar", "demo/target/demo.jar"]
        self._start()
        clear_output(wait=True)
        print("준비가 끝났습니다. 아래 상황을 차례로 실행하세요.")

    def _start(self):
        self.process = subprocess.Popen(
            self.command,
            cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE, encoding="utf-8",
        )
        atexit.register(self.close)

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


def won(amount):
    return "없음" if amount is None else f"{amount:,}원"


def spreads(history):
    return ", ".join(won(amount) for amount in sorted(row["amountWon"] for row in history)) or "없음"


def reused_sell_price(before, after):
    """새 비교가 앞선 비교와 같은 판매가를 다시 썼으면 그 값을 돌려준다."""
    stored = {row["sellingUpdateId"] for row in before}
    return next((row["sellingWon"] for row in after[len(before):] if row["sellingUpdateId"] in stored), None)


def members(keys):
    return ", ".join(key["memberId"] for key in keys) or "없음"


def to_notify(evaluated):
    return [row["request"] for row in evaluated if row["notification"]["decision"] == "ELIGIBLE"]


def show_members(evaluated):
    for row in evaluated:
        result = row["notification"]
        quote = result["quote"]
        print(f"회원 {row['request']['memberId']}: 실구매가 {won(quote['netCostWon'])}, "
              f"수익 {won(quote['profitWon'])}, 최소 수익 {won(result['minimumProfitWon'])}")
