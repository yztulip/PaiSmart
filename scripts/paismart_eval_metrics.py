"""Recompute PaiSmart's document and evidence scores from a saved 30-case run."""

import argparse
import hashlib
import json
import math
import statistics
from pathlib import Path


def fraction(count, total):
    return {"count": count, "total": total, "rate": round(count / total, 4)}


def rank_metrics(cases, k):
    documents, evidence, reciprocal_ranks = [], [], []
    for case in cases:
        expected = set(case["expectedFileNames"])
        relevant = [
            hit for hit in case["retrieved"] if hit["rank"] <= k and hit["fileName"] in expected
        ]
        documents.append((len({hit["fileName"] for hit in relevant}), len(expected)))
        reciprocal_ranks.append(1 / min(hit["rank"] for hit in relevant) if relevant else 0)
        groups = case["evidence"]
        keys = {match["key"] for match in groups["matches"] if match["rank"] <= k}
        evidence.append((len(keys), groups["requiredGroups"]))

    def scores(pairs):
        return {
            "hit_cases": fraction(sum(hits > 0 for hits, _ in pairs), len(pairs)),
            "complete_cases": fraction(sum(hits == total for hits, total in pairs), len(pairs)),
            "recall_macro": round(statistics.mean(hits / total for hits, total in pairs), 4),
            "recall_micro": fraction(sum(hits for hits, _ in pairs), sum(total for _, total in pairs)),
        }

    return {
        "document": scores(documents),
        "evidence": scores(evidence),
        "document_mrr": round(statistics.mean(reciprocal_ranks), 4),
    }


def summarize(report, dataset):
    cases = report["cases"]
    expected = {case["id"]: case for case in dataset}
    if len(cases) != len(dataset) or {case["caseId"] for case in cases} != expected.keys():
        raise ValueError("Report case IDs do not match the dataset")
    for case in cases:
        reference = expected[case["caseId"]]
        if case["question"] != reference["question"] or case["referenceAnswer"] != reference["referenceAnswer"]:
            raise ValueError(f"Question or reference changed: {case['caseId']}")
    labeled = [case for case in cases if case.get("evidence")]
    refusals = [case for case in cases if "-refuse-" in case["caseId"]]
    answerable = [case for case in cases if "-refuse-" not in case["caseId"]]
    latency = sorted(case["latencyMs"] for case in cases)

    def judged_correct(items):
        return fraction(sum(case.get("judgeCorrect") is True for case in items), len(items))

    return {
        "run_id": report["runId"],
        "config": report["config"],
        "cases": len(cases),
        "labeled_retrieval_cases": len(labeled),
        "retrieval": {str(k): rank_metrics(labeled, k) for k in (1, 3, 5)},
        "judge": {
            "overall": judged_correct(cases),
            "answerable": judged_correct(answerable),
            "refusal": judged_correct(refusals),
            "judged_cases": report["summary"]["judgedCases"],
        },
        "latency_ms": {"p50": statistics.median(latency), "p95": latency[math.ceil(0.95 * len(latency)) - 1]},
        "retrieval_modes": report["summary"]["retrievalModeCounts"],
        "failed_cases": report["summary"]["failedCases"],
        "judge_wrong": [
            {"id": case["caseId"], "reason": case.get("judgeReason"), "diagnosis": case["diagnosis"]}
            for case in cases
            if case.get("judgeCorrect") is not True
        ],
        "evidence_incomplete": [
            {"id": case["caseId"], "hits": len(case["evidence"]["matches"]), "required": case["evidence"]["requiredGroups"]}
            for case in labeled
            if not case["evidence"]["complete"]
        ],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path)
    parser.add_argument("dataset", type=Path)
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    report_bytes = args.report.read_bytes()
    dataset_bytes = args.dataset.read_bytes()
    dataset = [json.loads(line) for line in dataset_bytes.decode("utf-8-sig").splitlines() if line.strip()]
    summary = summarize(json.loads(report_bytes.decode("utf-8-sig")), dataset)
    summary["dataset_sha256"] = hashlib.sha256(dataset_bytes).hexdigest()
    summary["report_sha256"] = hashlib.sha256(report_bytes).hexdigest()
    output = json.dumps(summary, indent=2, ensure_ascii=False) + "\n"
    if args.out:
        args.out.write_text(output, encoding="utf-8")
    else:
        print(output, end="")


if __name__ == "__main__":
    main()
