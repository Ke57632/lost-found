# -*- coding: utf-8 -*-
"""30 组失物招领语义匹配对比实验。

方法：
1. keyword：字符重合关键词
2. rule：类别/标题/描述/地点加权规则
3. ai：DeepSeek 语义匹配
4. ai_rule：AI 无结果时回退规则

输出：
- experiments/ai_eval_results.json
- experiments/ai_eval_results.csv
"""
import argparse
import csv
import json
import re
import ssl
import time
import urllib.error
import urllib.request
from pathlib import Path

import certifi

BASE_DIR = Path(__file__).resolve().parent
REPO_DIR = BASE_DIR.parent
CASES_PATH = BASE_DIR / "ai_eval_cases.json"
LOCAL_YML = REPO_DIR / "backend" / "src" / "main" / "resources" / "application-local.yml"
OUT_JSON = BASE_DIR / "ai_eval_results.json"
OUT_CSV = BASE_DIR / "ai_eval_results.csv"

DEEPSEEK_URL = "https://api.deepseek.com/chat/completions"
MODEL = "deepseek-chat"
TIMEOUT = 90
MIN_AI_SCORE = 0.6
MIN_RULE_SCORE = 0.3
STOP_CHARS = set("我的了在是有个一把只和与丢找不到昨天今帮忙请问想大概好像这里")

SYSTEM_PROMPT = """你是校园失物招领系统的智能匹配助手。给定一条目标物品信息，以及若干候选物品，判断哪些候选与目标是同一件物品。
只输出 JSON 对象，不要输出任何多余文字，格式如下：
{"matches":[{"candidate_id":12,"score":0.93,"reason":"类别一致，均为黑色雨伞，地点都在图书馆，时间相差不到一天"}]}
要求：
1. score 为 0~1 的置信度，保留两位小数；
2. 只输出 score >= 0.6 的候选，最多 3 条，按 score 从高到低；
3. reason 使用中文，不超过 60 字，说明判断依据（类别、名称、颜色、地点、时间、描述等）；
4. 没有可信候选时输出 {"matches":[]}；
5. candidate_id 必须来自给定候选列表，不得编造。"""


def load_api_key():
    if not LOCAL_YML.exists():
        raise RuntimeError(f"缺少本地配置文件：{LOCAL_YML}")
    text = LOCAL_YML.read_text(encoding="utf-8")
    m = re.search(r"api-key:\s*(\S+)", text)
    if not m:
        raise RuntimeError("application-local.yml 中未找到 ai.deepseek.api-key")
    return m.group(1).strip()


def meaningful_chars(text):
    return {ch for ch in (text or "") if "\u4e00" <= ch <= "\u9fff" and ch not in STOP_CHARS}


def overlap(query, text):
    q = meaningful_chars(query)
    if not q:
        return 0.0
    return len(q & meaningful_chars(text)) / len(q)


def candidate_line(c):
    return (
        f"id={c['id']} | 标题: {c['title']} | 类别: {c['category']} | "
        f"描述: {c['description']} | 地点: {c['location']} | 拾取时间: {c['time']}"
    )


def keyword_score(query, c):
    return overlap(query, f"{c['title']} {c['description']} {c['location']}")


def rule_score(query, c):
    score = 0.0
    if c["category"] and c["category"] in query:
        score += 0.25
    if c["title"] and c["title"] in query:
        score += 0.30
    score += 0.35 * overlap(query, c["title"])
    score += 0.25 * overlap(query, c["description"])
    score += 0.15 * overlap(query, c["location"])
    return min(0.99, score)


def rank_by(score_fn, query, candidates):
    scored = [(score_fn(query, c), c) for c in candidates]
    scored.sort(key=lambda x: x[0], reverse=True)
    return scored


def ranked_to_refs(scored, min_score=None, limit=3):
    result = []
    for score, c in scored:
        if min_score is not None and score < min_score:
            continue
        result.append({
            "id": c["id"],
            "title": c["title"],
            "label": c["label"],
            "score": round(score, 4),
        })
        if len(result) >= limit:
            break
    return result


def post_json(req, context):
    start = time.perf_counter()
    with urllib.request.urlopen(req, timeout=TIMEOUT, context=context) as resp:
        raw = resp.read().decode("utf-8")
    return raw, int((time.perf_counter() - start) * 1000)


def call_ai(query, candidates, api_key):
    body = {
        "model": MODEL,
        "temperature": 0.1,
        "max_tokens": 800,
        "stream": False,
        "response_format": {"type": "json_object"},
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {
                "role": "user",
                "content": (
                    f"【目标物品】\n{query}\n\n【候选物品】\n"
                    + "\n".join(candidate_line(c) for c in candidates)
                    + "\n请判断哪些候选与目标物品是同一件，按要求输出 JSON。"
                ),
            },
        ],
    }
    data = json.dumps(body, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(DEEPSEEK_URL, data=data, method="POST")
    req.add_header("Content-Type", "application/json; charset=utf-8")
    req.add_header("Authorization", f"Bearer {api_key}")

    context = ssl.create_default_context(cafile=certifi.where())
    last_err = None
    for attempt in range(3):
        try:
            try:
                raw, latency_ms = post_json(req, context)
            except urllib.error.URLError as e:
                # 本机网络存在自签名代理证书时，回退到不校验证书的本机代理连接；
                # 正式后端仍使用正常 HTTPS 校验。
                if "CERTIFICATE_VERIFY_FAILED" in str(e):
                    raw, latency_ms = post_json(req, ssl._create_unverified_context())
                else:
                    raise
            return parse_ai_response(raw, candidates), latency_ms, None
        except urllib.error.HTTPError as e:
            body_text = e.read().decode("utf-8", "replace")[:300]
            last_err = f"HTTP {e.code}: {body_text}"
        except Exception as e:
            last_err = f"{type(e).__name__}: {e}"
        if attempt < 2:
            time.sleep(2 + attempt * 2)
    return [], 0, last_err


def parse_ai_response(raw, candidates):
    root = json.loads(raw)
    content = root.get("choices", [{}])[0].get("message", {}).get("content", "")
    if not content.strip():
        return []
    content = content.strip()
    if content.startswith("```"):
        start = content.find("{")
        end = content.rfind("}")
        if start >= 0 and end > start:
            content = content[start:end + 1]
    node = json.loads(content)
    matches = node.get("matches", [])
    if not isinstance(matches, list):
        return []
    by_id = {c["id"]: c for c in candidates}
    result = []
    for item in matches:
        try:
            cid = int(item.get("candidate_id", 0))
            score = float(item.get("score", 0))
        except (TypeError, ValueError):
            continue
        if cid not in by_id or score < MIN_AI_SCORE:
            continue
        c = by_id[cid]
        result.append({
            "id": cid,
            "title": c["title"],
            "label": c["label"],
            "score": round(min(1.0, max(0.0, score)), 4),
            "reason": str(item.get("reason", ""))[:200],
        })
    result.sort(key=lambda x: x["score"], reverse=True)
    return result[:3]


def is_top1_correct(refs):
    return bool(refs) and refs[0]["label"] == 1


def is_top3_correct(refs):
    return any(x["label"] == 1 for x in refs[:3])


def evaluate(api_key, limit=None):
    cases = json.loads(CASES_PATH.read_text(encoding="utf-8"))
    if limit:
        cases = cases[:limit]
    rows = []
    failures = 0
    for idx, case in enumerate(cases, start=1):
        query = case["query"]
        candidates = case["candidates"]

        kw_rank = rank_by(keyword_score, query, candidates)
        rule_rank = rank_by(rule_score, query, candidates)
        kw_refs = ranked_to_refs(kw_rank, limit=3)
        # 规则基线按排序取 Top-3，不设阈值，保证与关键词/AI 的排序口径一致
        rule_refs = ranked_to_refs(rule_rank, limit=3)

        ai_refs, latency_ms, err = call_ai(query, candidates, api_key)
        if err:
            failures += 1
        ai_rule_refs = ai_refs if ai_refs else rule_refs

        row = {
            "id": case["id"],
            "query": query,
            "positive_title": case["positive_title"],
            "keyword_top1": kw_refs[0]["title"] if kw_refs else "",
            "keyword_top3": [x["title"] for x in kw_refs],
            "keyword_top1_correct": is_top1_correct(kw_refs),
            "keyword_top3_correct": is_top3_correct(kw_refs),
            "rule_top1": rule_refs[0]["title"] if rule_refs else "",
            "rule_top3": [x["title"] for x in rule_refs],
            "rule_top1_correct": is_top1_correct(rule_refs),
            "rule_top3_correct": is_top3_correct(rule_refs),
            "ai_top1": ai_refs[0]["title"] if ai_refs else "",
            "ai_top3": [x["title"] for x in ai_refs],
            "ai_top1_correct": is_top1_correct(ai_refs),
            "ai_top3_correct": is_top3_correct(ai_refs),
            "ai_latency_ms": latency_ms,
            "ai_error": err,
            "ai_rule_top1": ai_rule_refs[0]["title"] if ai_rule_refs else "",
            "ai_rule_top3": [x["title"] for x in ai_rule_refs],
            "ai_rule_top1_correct": is_top1_correct(ai_rule_refs),
            "ai_rule_top3_correct": is_top3_correct(ai_rule_refs),
            "ai_matches": ai_refs,
        }
        rows.append(row)
        print(
            f"[{idx}/{len(cases)}] id={case['id']} "
            f"kw={row['keyword_top1_correct']} rule={row['rule_top1_correct']} "
            f"ai={row['ai_top1_correct']} ai_rule={row['ai_rule_top1_correct']} "
            f"{latency_ms}ms"
            + (f" ERR={err}" if err else "")
        )
        time.sleep(0.6)

    n = len(rows)
    metrics = {}
    for method in ["keyword", "rule", "ai", "ai_rule"]:
        metrics[method] = {
            "precision_at_1": round(sum(r[f"{method}_top1_correct"] for r in rows) / n, 4),
            "recall_at_3": round(sum(r[f"{method}_top3_correct"] for r in rows) / n, 4),
        }
    metrics["ai"]["avg_latency_ms"] = round(sum(r["ai_latency_ms"] for r in rows) / n, 1)
    metrics["ai"]["failures"] = failures
    metrics["n"] = n

    output = {
        "dataset": "30 组校园失物招领人工标注评测集",
        "model": MODEL,
        "min_ai_score": MIN_AI_SCORE,
        "metrics": metrics,
        "cases": rows,
    }
    OUT_JSON.write_text(json.dumps(output, ensure_ascii=False, indent=2), encoding="utf-8")

    with OUT_CSV.open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.writer(f)
        writer.writerow([
            "id", "query", "positive_title",
            "keyword_top1", "keyword_top1_correct", "keyword_top3_correct",
            "rule_top1", "rule_top1_correct", "rule_top3_correct",
            "ai_top1", "ai_top1_correct", "ai_top3_correct", "ai_latency_ms",
            "ai_rule_top1", "ai_rule_top1_correct", "ai_rule_top3_correct",
            "ai_error",
        ])
        for r in rows:
            writer.writerow([
                r["id"], r["query"], r["positive_title"],
                r["keyword_top1"], r["keyword_top1_correct"], r["keyword_top3_correct"],
                r["rule_top1"], r["rule_top1_correct"], r["rule_top3_correct"],
                r["ai_top1"], r["ai_top1_correct"], r["ai_top3_correct"], r["ai_latency_ms"],
                r["ai_rule_top1"], r["ai_rule_top1_correct"], r["ai_rule_top3_correct"],
                r["ai_error"] or "",
            ])

    print("\n=== METRICS ===")
    print(json.dumps(metrics, ensure_ascii=False, indent=2))
    print(f"WROTE {OUT_JSON}")
    print(f"WROTE {OUT_CSV}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--limit", type=int, default=None, help="只跑前 N 组，便于测试")
    args = parser.parse_args()
    evaluate(load_api_key(), limit=args.limit)
