"""새 커널의 JSON 응답을 검증하고 첫 두 시연의 출력 요약을 대조한다."""
import argparse
import json
from html import escape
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
# 독자가 입력값을 바꾸는 경우도 같은 셀로 검증한다. 저장본에는 실험을 추가하지 않는다.
sources = {cell.id: cell.source for cell in book.cells}
discounts = "\n".join(sources[key] for key in ("screen", "select", "personal"))
experiments = {
    "restart": sources["close"] + "\n" + sources["compare-stored"],
    "equal-sale": sources["cross-sale"].replace("150_000", "100_000"),
    "equal-after-cancel": sources["cross-again"].replace("150_000", "100_000"),
    "equal-after-approval": sources["single-sale"] + "\n" + sources["approve-new"].replace("120_000", "150_000"),
    "no-candidate": discounts.replace("base = 120_000", "base = 136_000"),
    "no-large-candidate": sources["large-only"].replace("base = 120_000", "base = 136_000"),
    "two-candidates": discounts.replace("base = 120_000", "base = 110_000"),
}
assert book.cells[-1].id == "close"
book.cells[-1:-1] = [nbformat.v4.new_code_cell(source, id=key) for key, source in experiments.items()]
NotebookClient(book, kernel_name="python3", timeout=300).execute(cwd=str(root))
trials = book.cells[-len(experiments)-1:-1]
del book.cells[-len(experiments)-1:-1]


def response_results(cell):
    for output in cell.outputs:
        if output.output_type == "display_data":
            payload = output.data["text/plain"]
            assert f"<pre>{escape(payload)}</pre>" in output.data["text/html"]
            yield json.loads(payload)["응답"]["result"]


for cell in trials:
    results = list(response_results(cell))
    text = "".join(o.text for o in cell.outputs if o.output_type == "stream")
    if cell.id == "restart":
        assert sorted(row["amountWon"] for row in results[-1]["history"]) == [30000, 50000]
    elif cell.id.startswith("equal-"):
        assert all(not r["history"] for r in results if isinstance(r, dict) and "history" in r)
        assert "차액 없음" in text
    elif cell.id.startswith("no-"):
        market, requests, evaluated, delivery = results[-4:]
        assert market["activePrice"] == 120000 and market["history"] == []
        assert requests == evaluated == [] and delivery["sent"] == []
        assert "새 후보 차액 없음" in text
    else:
        plain, first, _, sent, market, second, _, delivered = results[3:]
        assert first[0]["opportunity"]["id"] == plain["history"][0]["id"]
        added, = [r for r in market["history"] if r not in plain["history"]]
        assert len(second) == 1 and second[0]["opportunity"]["id"] == added["id"]
        assert (added["buyingWon"], added["amountWon"]) == (94000, 26000)
        assert "선별가 94,000원 · 새 후보 차액 26,000원" in text
        for batch, delivery in [(first, sent), (second, delivered)]:
            assert delivery["sent"] == [dict(memberId="A", opportunityId=batch[0]["opportunity"]["id"])]
responses = {
    cell.id: list(response_results(cell))
    for cell in book.cells if cell.cell_type == "code"
}
_, stored_sale, first_buy, next_buy = responses["compare-stored"]
assert stored_sale["history"] == []
first_spread, = first_buy["history"]
prices = next_buy["history"]
assert len(prices) == 2 and first_spread in prices
assert {r["sellingUpdateId"] for r in prices} == {first_spread["sellingUpdateId"]}
assert len({r["buyingUpdateId"] for r in prices}) == 2
assert {(r["sellingWon"], r["buyingWon"], r["amountWon"]) for r in prices} == {
    (150000, 120000, 30000), (150000, 100000, 50000)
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

def verify_members(rows, delivery, spread, expected):
    assert len(rows) == len(expected)
    assert {r["request"]["memberId"]: r["request"]["discountWon"] for r in rows} == {"A": 5000, "B": 0}
    recipients = []
    for row in rows:
        request, result = row["request"], row["notification"]
        member = request["memberId"]
        assert request["opportunity"]["id"] == spread["id"]
        quote = result["quote"]
        actual = (quote["netCostWon"], quote["profitWon"], result["minimumProfitWon"], result["decision"])
        assert actual == expected[member], (member, actual)
        if result["decision"] == "ELIGIBLE":
            recipients.append(dict(memberId=member, opportunityId=spread["id"]))
    assert delivery["sent"] == recipients
    assert len(delivery["attempts"]) == len(recipients)


first = responses["cross-sale"] + responses["cross-cancel"] + responses["cross-result"]
for sequence, price, decision in [(first, 120000, "BELOW_MINIMUM"), (responses["cross-again"], 100000, "ELIGIBLE")]:
    _, waiting, opposite, latest, undone, batches, reviewed, delivery = sequence
    assert undone["reasons"] == ["요청한 수집이 현재 수집이 아닙니다."]
    assert latest != waiting["collectionId"]
    assert waiting["replacementId"] == undone["replacementId"]
    assert undone["status"] == "CANCELLED" and undone["activePrice"] is None
    prior, = opposite["history"]
    assert (prior["sellingWon"], prior["buyingWon"], prior["amountWon"]) == (150000, 100000, 50000)
    assert undone["history"] == [prior]
    assert len(batches) == 1 and batches[0]["opportunity"]["id"] == prior["id"]
    verify_members(reviewed, delivery, prior, {
        "A": (price, 150000 - price, 50000, decision),
        "B": (price, 150000 - price, 60000, "BELOW_MINIMUM"),
    })

both = responses["screen"] + responses["select"] + responses["personal"]
for sequence, expected_a in [
    (both, (115000, 5000, 5000, "ELIGIBLE")),
    (responses["large-only"], (120000, 0, 5000, "NO_PROFIT")),
]:
    _, _, _, plain, skipped, market, submissions, evaluated, sent = sequence
    assert plain["history"] == [] and skipped == []
    selected, = market["history"]
    assert (selected["sellingWon"], selected["buyingWon"], selected["amountWon"]) == (120000, 104000, 16000)
    assert len(submissions) == 1 and submissions[0]["opportunity"]["id"] == selected["id"]
    assert [r["memberId"] for r in submissions[0]["requests"]] == ["A", "B"]
    verify_members(evaluated, sent, selected, {"A": expected_a, "B": (120000, 0, 60000, "NO_PROFIT")})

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
sent, done, repeated = responses["send-both"]
assert sent["sent"] == [dict(opportunityId=source["id"], memberId=m) for m in ("A", "B")]
assert done == [dict(r, awaitingDelivery=False) for r in ready]
assert repeated["sent"] == repeated["attempts"] == []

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
    if saved.cell_type != "code":
        continue
    lines = [
        line for out in executed.outputs
        if out.output_type == "stream" and out.name == "stdout"
        for line in out.text.splitlines() if line
    ]
    assert lines, saved.id
    if saved.id == "open":
        assert "보류한 구매가 100,000원 CANCELLED → 승인된 구매가 120,000원 유지 · 다음 구매가 100,000원" in lines
        assert any(line.endswith("B 예약 저장 실패 → 남은 예약 [A]") for line in lines)
        assert "재평가 [B] → 모의 전달 [A, B] · 한 번 더 실행하면 추가 전달 0건" in lines
        assert "판매가 변경 1건 · 구매가 변경 2건 · 차액 [30,000원, 50,000원]" in lines
        assert [line for line in lines if line.startswith("할인 ")] == [
            "할인 없음 · 선별가 120,000원 → 후보 0건 · 견적 요청 0건",
            "할인 [5,000원, 16,000원] · 선별가 104,000원 → 후보 1건 (차액 16,000원) · 견적 요청 2건",
            "할인 [16,000원] · 선별가 104,000원 → 후보 1건 (차액 16,000원) · 견적 요청 2건",
        ]
        assert [line for line in lines if line.startswith("A 실구매 ")] == [
            "A 실구매 120,000원 → 수익 30,000원 · B 실구매 120,000원 → 수익 30,000원 → 모의 전달 없음",
            "A 실구매 100,000원 → 수익 50,000원 · B 실구매 100,000원 → 수익 50,000원 → 모의 전달 A",
            "A 실구매 115,000원 → 수익 5,000원 · B 실구매 120,000원 → 수익 0원 → 모의 전달 A",
            "A 실구매 120,000원 → 수익 0원 · B 실구매 120,000원 → 수익 0원 → 모의 전달 없음",
        ]
    preview = nbformat.v4.new_output("stream", name="stdout", text="\n".join(lines) + "\n")
    if args.refresh_preview:
        saved.outputs = [preview]
        saved.execution_count = executed.execution_count
    else:
        assert saved.outputs == [preview], f"{saved.id}의 저장된 출력과 새 실행 결과가 다릅니다."
if args.refresh_preview:
    nbformat.validate(original)
    nbformat.write(original, path)
print(f"새 커널에서 코드 셀 {len(responses)}개 실행 · 추가 실험 {len(trials)}개 확인(전체 실행 후 재시작 포함)")
