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
        self.process = subprocess.Popen(
            ["java", "-Djava.util.logging.config.file=docs/demo-logging.properties",
             "-jar", "demo/target/demo.jar", "notebook"],
            cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE, encoding="utf-8",
        )
        atexit.register(self.close)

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
