"""새 커널에서 노트북을 실행해 저장된 출력과 대조한다."""
import argparse
from copy import deepcopy
from pathlib import Path

import nbformat
from nbclient import NotebookClient

# 상황마다 꼭 보여야 하는 결과. 저장된 출력을 잘못 갱신해도 여기서 걸린다.
EXPECTED = {
    "case-1-run-1": ["차액 30,000원, 50,000원", "사용한 판매가 1 건"],
    "case-1-run-2": ["저장된 구매가 100,000원", "차액 없음"],
    "case-2-run-1": ["수집 → 교체  100,000원을 새로 수집했습니다",
                     "교체 → 시장  100,000원을 반영해 주세요",
                     "시장 → 교체  반영했습니다",
                     "(최신인지 확인하기 전에 120,000원이 먼저 반영됨)",
                     "교체 → 수집  100,000원이 아직 최신인가요?",
                     "수집 → 교체  아니요. 요청한 수집이 현재 수집이 아닙니다.",
                     "교체 → 시장  100,000원 반영을 취소해 주세요",
                     "시장 → 교체  취소했습니다",
                     "지금 구매가 120,000원"],
    "case-2-run-2": ["교체 → 수집  120,000원이 아직 최신인가요?",
                     "수집 → 교체  아니요. 요청한 수집이 현재 수집이 아닙니다.",
                     "교체 → 시장  120,000원 반영을 취소해 주세요",
                     "시장 → 교체  취소했습니다",
                     "지금 구매가 100,000원", "되돌린 가격으로 만든 차액 없음"],
    "case-3-run-1": ["260 차액 50,000원", "고친 뒤 260 구매가 없음", "이미 기록한 260 차액 50,000원", "265 차액 60,000원"],
    "case-3-run-2": ["260: 구매가 없음, 판매가 150,000원, 차액 없음", "265: 구매가 100,000원, 판매가 없음, 차액 없음",
                     "(확인하기 전에 다시 260으로 식별함)",
                     "265로 옮긴 교체: 수집 식별 순서가 일치하지 않습니다.",
                     "260: 구매가 100,000원, 판매가 150,000원, 차액 50,000원", "265: 구매가 없음, 판매가 없음, 차액 없음"],
    "case-4-run-1": ["차액 없음", "회원별 계산 0 건"],
    "case-4-run-2": ["가장 좋은 할인으로 차액 16,000원", "회원별 계산 2 건",
                     "회원 A: 실구매가 115,000원, 수익 5,000원, 최소 수익 5,000원",
                     "회원 B: 실구매가 120,000원, 수익 0원, 최소 수익 5,000원", "알림 A"],
    "case-5-run-1": ["저장된 알림 A"],
    "case-5-run-2": ["다시 계산한 회원 B", "알림 A, B"],
    "case-6-run-1": ["첫 번째 전송: 알림 B", "두 번째 전송: 알림 A", "세 번째 전송: 알림 없음"],
}

parser = argparse.ArgumentParser()
parser.add_argument("--refresh-preview", action="store_true", help="검증을 통과한 출력을 노트북에 저장한다.")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
path = root / "demo.ipynb"
original = nbformat.read(path, as_version=4)
nbformat.validate(original)

book = deepcopy(original)
for cell in book.cells:
    if cell.cell_type == "code":
        cell.outputs = []
        cell.execution_count = None
# 종료한 뒤 한 상황만 다시 실행하는 경우도 확인한다. 노트북에는 저장하지 않는다.
assert book.cells[-1].id == "close"
again = next(cell.source for cell in book.cells if cell.id == "case-1-run-1")
book.cells += [nbformat.v4.new_code_cell(again, id="restart"), nbformat.v4.new_code_cell("run.close()", id="restart-close")]
NotebookClient(book, kernel_name="python3", timeout=300).execute(cwd=str(root))


def printed(cell):
    text = "".join(out.text for out in cell.outputs if out.output_type == "stream" and out.name == "stdout")
    return [line for line in text.splitlines() if line]


executed = {cell.id: cell for cell in book.cells if cell.cell_type == "code"}
for key, lines in EXPECTED.items():
    assert printed(executed[key]) == lines, (key, printed(executed[key]))
assert printed(executed["restart"]) == EXPECTED["case-1-run-1"]

# 식별자가 들어 있는 요청과 응답은 저장하지 않고, 출력한 결과만 저장한다.
for saved in original.cells:
    if saved.cell_type != "code":
        continue
    lines = printed(executed[saved.id])
    preview = [nbformat.v4.new_output("stream", name="stdout", text="\n".join(lines) + "\n")] if lines else []
    if args.refresh_preview:
        saved.outputs = preview
        saved.execution_count = executed[saved.id].execution_count
    else:
        assert saved.outputs == preview, f"{saved.id}의 저장된 출력과 새 실행 결과가 다릅니다."
if args.refresh_preview:
    nbformat.write(original, path)
print(f"새 커널에서 상황 여섯 개와 재시작 확인 · 코드 셀 {len(executed)}개")
