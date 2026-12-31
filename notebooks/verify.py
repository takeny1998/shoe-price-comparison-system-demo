"""새 커널의 JSON 응답을 검증하고 첫 두 시연의 출력 요약을 대조한다."""
import argparse
from copy import deepcopy
from pathlib import Path

import nbformat
from nbclient import NotebookClient

parser = argparse.ArgumentParser()
parser.add_argument("--refresh-preview", action="store_true", help="검증을 통과한 두 시연의 출력 요약을 저장한다.")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
path = root / "demo.ipynb"
original = nbformat.read(path, as_version=4)

book = deepcopy(original)
nbformat.validate(book)
for cell in book.cells:
    if cell.cell_type == "code":
        cell.outputs = []
        cell.execution_count = None
NotebookClient(book, kernel_name="python3", timeout=300).execute(cwd=str(root))
responses = {
    cell.id: [
        output.data["application/json"]["result"]
        for output in cell.outputs if output.output_type == "display_data"
    ]
    for cell in book.cells if cell.cell_type == "code"
}
_, sale, held = responses["single-sale"]
current, cancelled = responses["approve-new"]
assert held["activePrice"] == 100000 and held["history"] == []
assert held["replacementId"] == cancelled["replacementId"] != current["replacementId"]
assert cancelled["status"] == "CANCELLED" and cancelled["reasons"]
assert cancelled["activePrice"] == 120000
assert current["history"] == cancelled["history"]
approved, = cancelled["history"]
assert (approved["sellingWon"], approved["buyingWon"], approved["amountWon"]) == (150000, 120000, 30000)
offer, = responses["first-offer"][0]
assert offer["opportunity"]["id"] == approved["id"] and offer["opportunity"]["buyingWon"] == 120000
history = responses["reuse-sale"][0]["history"]
assert len(history) == 2 and approved in history
fresh, = [r for r in history if r["id"] != approved["id"]]
assert fresh["amountWon"] == 50000 and fresh["sellingUpdateId"] == approved["sellingUpdateId"]
assert fresh["buyingUpdateId"] != approved["buyingUpdateId"]

_, waiting, opposite = responses["cross-sale"]
_, undone = responses["cross-cancel"]
assert waiting["replacementId"] == undone["replacementId"]
assert undone["status"] == "CANCELLED" and undone["activePrice"] is None
prior, = opposite["history"]
assert prior["amountWon"] == 50000 and undone["history"] == [prior]
batches, reviewed, delivery = responses["cross-result"]
assert len(batches) == 1 and batches[0]["opportunity"]["id"] == prior["id"]
assert {r["request"]["memberId"] for r in reviewed} == {"A", "B"}
for row in reviewed:
    n = row["notification"]
    assert n["quote"]["netCostWon"] == 120000 and n["quote"]["profitWon"] == 30000
    assert n["decision"] == "BELOW_MINIMUM"
assert delivery["attempts"] == []

_, _, _, plain, skipped = responses["screen"]
assert plain["history"] == [] and skipped == []
selected, = responses["select"][0]["history"]
assert selected["buyingWon"] == 104000 and selected["amountWon"] == 16000
submissions, evaluated, sent = responses["personal"]
assert len(submissions) == 1 and submissions[0]["opportunity"]["id"] == selected["id"]
assert len(evaluated) == 2
personal = {r["request"]["memberId"]: r["notification"] for r in evaluated}
assert {k: n["minimumProfitWon"] for k, n in personal.items()} == {"A": 5000, "B": 60000}
for member, cost, profit, decision in [("A", 115000, 5000, "ELIGIBLE"), ("B", 120000, 0, "NO_PROFIT")]:
    n = personal[member]
    assert (n["quote"]["netCostWon"], n["quote"]["profitWon"], n["decision"]) == (cost, profit, decision)
assert sent["sent"] == [{"memberId": "A", "opportunityId": selected["id"]}]

_, _, market, submissions = responses["both-members"]
source, = market["history"]
batch, = submissions
assert source["amountWon"] == 65000 and source["id"] == batch["opportunity"]["id"]
assert [r["memberId"] for r in batch["requests"]] == ["A", "B"]
a, b = responses["stop-b"][0]
assert a == dict(opportunityId=source["id"], memberId="A", decision="ELIGIBLE",
                 completed=True, awaitingDelivery=True)
assert b == dict(opportunityId=source["id"], memberId="B", decision=None,
                 completed=False, awaitingDelivery=False)
retried, ready = responses["retry-b"]
assert [r["request"]["memberId"] for r in retried] == ["B"]
assert ready == [a, dict(a, memberId="B")]
sent, done = responses["send-both"]
assert sent["sent"] == [dict(opportunityId=source["id"], memberId=m) for m in ("A", "B")]
assert done == [dict(r, awaitingDelivery=False) for r in ready]

spread, = responses["purchase"][0]["history"]
batch, = responses["submit"][0]
assert spread["id"] == batch["opportunity"]["id"]
assert spread["amountWon"] == 50000
assert {r["memberId"] for r in batch["requests"]} == {"A", "B"}
results = {r["request"]["memberId"]: r["notification"] for r in responses["judge"][0]}
assert results["A"]["quote"]["profitWon"] == 50000
assert results["B"]["decision"] == "BELOW_MINIMUM"
assert responses["first-send"][0]["sent"] == [{"memberId": "A", "opportunityId": spread["id"]}]
one, two = responses["reuse-prices"][1]["history"]
assert one["sellingUpdateId"] == two["sellingUpdateId"]
assert one["buyingUpdateId"] != two["buyingUpdateId"]
initial, replay = responses["publish"]
assert {s["opportunity"]["id"] for s in initial} == {one["id"], two["id"]}
assert len(initial) == 2 and not replay
cancelled, = responses["resume"]
assert cancelled["replacementId"] == responses["hold"][-1]["replacementId"]
assert cancelled["status"] == "CANCELLED" and cancelled["activePrice"] == 120000
assert responses["after-cancel"][1][0]["opportunity"]["buyingWon"] == 120000
evaluations, delivery = responses["changed-result"]
a = next(e["notification"] for e in evaluations if e["request"]["memberId"] == "A")
assert a["quote"]["profitWon"] == 55000 and a["minimumProfitWon"] == 60000
assert a["decision"] == "BELOW_MINIMUM" and delivery["attempts"] == []
assert responses["attempt-1"][0]["attempts"] == ["회원 A 모의 전달 실패", "회원 B 모의 전달 완료"]
assert responses["attempt-2"][0]["attempts"] == ["회원 A 모의 전달 완료"]
assert responses["attempt-3"][0]["attempts"] == []
assert responses["equal"][-2]["history"] == [] and responses["equal"][-1] == []
for change_id, restore_id, same in [
    ("increase", "restore-price", False),
    ("correct-size", "restore-size", True),
]:
    _, previous, change = responses[change_id]
    unassigned, restored = responses[restore_id]
    assert (previous["collectionId"] == change["collectionId"]) == same
    assert previous["replacementId"] != change["replacementId"] == restored["replacementId"]
    assert unassigned not in {previous["collectionId"], change["collectionId"]}
    assert change["activePrice"] == (None if same else 160000)
    assert restored["status"] == "CANCELLED" and restored["activePrice"] == 100000
excluded, requests = responses["excluded"]
assert excluded["history"] == [] and requests == []
for step in ("fresh-buy", "included"):
    price, batches = responses[step]
    spread, = price["history"]
    batch, = batches
    assert spread["amountWon"] == 50000 and spread["id"] == batch["opportunity"]["id"]
    assert {r["memberId"] for r in batch["requests"]} == {"A", "B"}
# 임의 식별자가 포함된 전체 JSON과 요청 로그는 실행 시에만 표시한다.
for saved, executed in zip(original.cells, book.cells, strict=True):
    if saved.id == "profit":
        break
    if saved.cell_type != "code" or saved.id == "open":
        continue
    lines = [
        line for out in executed.outputs
        if out.output_type == "stream" and out.name == "stdout"
        for line in out.text.splitlines() if line and not line.startswith("요청 ")
    ]
    assert lines, saved.id
    preview = nbformat.v4.new_output("stream", name="stdout", text="\n".join(lines) + "\n")
    if args.refresh_preview:
        saved.outputs = [preview]
        saved.execution_count = executed.execution_count
    else:
        assert saved.outputs == [preview], f"{saved.id}의 저장된 출력과 새 실행 결과가 다릅니다."
if args.refresh_preview:
    nbformat.validate(original)
    nbformat.write(original, path)
print(f"새 커널에서 코드 셀 {len(responses)}개 실행 · 시나리오 10개 확인")
