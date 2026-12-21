#!/usr/bin/env python3
"""⑩ 执行来源认证 · 轻量形态（W121，用户裁决 1 ①：复用既有 Arch guard job 的 run 对账，
零新增 job / 权限 / CI 分钟）。

W117–W120 四波 ⓒ 呈请的根 = 「g6 纸声称的 selftest 与 CI 哪个 run、对哪棵树、什么结论
之间没有机器对账」（⑯-b 只证纸内嵌执行头长得像，仍是仓内可写文本）。本脚本把这根线接上：

  1. 读本波 index 的 `code_tree`（收尾批回填主批 sha；主批阶段 pending ⇒ NOTE 跳过，
     与 ⑯-d 同口径）；
  2. 公开 API 实取 head_sha == code_tree 的 Build run（排除当前 run id）；
  3. run 必须 completed/success，且其 `Arch guard` job 与 `Mutation selftest` step
     均 success（step 级结论 = jobs API 的 steps 列表）；
  4. 下载该 job 的日志（actions: read，unit-tests job 既有权限），取
     `selftest: <p>/<t> PASS` 汇总行，与本波 g6 纸的 `selftest <p>/<t> PASS` 逐值对账；
  5. code_tree 必须已在契约㉒ 登记表（w105 §五）以 40hex head 命中（外部真值 = 公开 API）。

任一不满足 ⇒ FAULT（rc=1）；API / 输入缺失 ⇒ rc=2 fail-closed。**边界（如实）**：
本锚闭合「执行来源层」（专题报告 §四 第 1 层）—— g6 纸声称的 selftest 确有 CI 在同一棵
代码树上跑出同值；不闭合第 3/4/5 层（时间线 / 数值覆盖 / 措辞），M3 型完全自洽收窄由
裁决 2 的仓外真值源处置，不并入本锚结案表述。

单提交波（主批 = 收尾批同一提交）时 code_tree 的 run 即当前 run，物理上不可自证 ——
按契约㉒「tip run 由下一波声明」同款口径 NOTE 跳过（如实打印，不写成已对账）。
"""

import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request

REPO = "Rickeal-Boss/FastestAI-LiquidAgent-harness-for-Android"
API = "https://api.github.com/repos/%s" % REPO

HEX40 = re.compile(r"^[0-9a-fA-f]{40}$")
# CI job 日志每行带 ISO 时间戳前缀（`2026-12-12T14:41:06Z selftest: 52/52 PASS`），
# 故不锚行首（实测；锚 `^` 会恒 miss ⇒ fail-closed 假红）。
RUN_SUMMARY_RE = re.compile(r"selftest:\s*(\d+)/(\d+)\s+PASS")
PAPER_SUMMARY_RE = re.compile(r"selftest\s+(\d+)/(\d+)\s+PASS")
PAPER_COMMIT_RE = re.compile(r"^commit\s*=\s*([0-9a-fA-f]{40})\s*(?:（|$)", re.M)
PAPER_EMBEDDED_HEAD_RE = re.compile(
    r"arch-guard-selftest:\s*head\s*=\s*([0-9a-fA-f]{40})")
# w105 §五 登记表值的反引号是排版形态（| `48986133357` | Build | `75d1435…` |），容忍。
REGISTRY_ROW_RE = re.compile(
    r"^\|\s*`?(\d+)`?\s*\|\s*Build\s*\|\s*`?([0-9a-fA-F]{40})`?\s*\|")


def parse_index_code_tree(index_text):
    """index.md 的 code_tree 字段；pending / 缺失 ⇒ None。"""
    for line in index_text.splitlines():
        m = re.match(r"^code_tree\s*=\s*(\S+)\s*$", line)
        if m:
            v = m.group(1)
            return None if v == "pending" else v
    return None


def parse_selftest_summary(log_text):
    """CI job 日志里的 `selftest: <p>/<t> PASS` 汇总行（arch-guard-selftest.sh 输出）。"""
    m = RUN_SUMMARY_RE.search(log_text)
    if m is None:
        return None
    return int(m.group(1)), int(m.group(2))


def parse_paper_selftest(paper_text):
    """g6 纸里的 `selftest <p>/<t> PASS`（note 行；⑬ 纸面锚同源）。"""
    m = PAPER_SUMMARY_RE.search(paper_text)
    if m is None:
        return None
    return int(m.group(1)), int(m.group(2))


def parse_registry_heads(dispatch_text):
    """w105 §五 登记表里 Build 行的 40hex head 集合（外部真值 = 公开 API 实取）。"""
    heads = set()
    for line in dispatch_text.splitlines():
        m = REGISTRY_ROW_RE.match(line)
        if m:
            heads.add(m.group(2).lower())
    return heads


def _paper_head(paper_text):
    m = re.search(r"^head\s*=\s*([0-9a-fA-f]{40})\s*$", paper_text, re.M)
    return m.group(1) if m else None


def pick_arch_guard_job(jobs):
    for job in jobs:
        if "Arch guard" in (job.get("name") or ""):
            return job
    return None


def pick_mutation_step(job):
    for step in job.get("steps") or []:
        if "Mutation selftest" in (step.get("name") or ""):
            return step
    return None


def attest(run, jobs, logs_text, paper_text, registry_heads, code_tree):
    """纯对账核心（网络无关，单测直调）。返回 FAULT 列表（空 = 通过）。

    run=None（按 head_sha 查不到 Build run）⇒ FAULT；调用方负责在选 run 时排除
    当前 run（单提交波自证不可达，见 main 的 NOTE 口径）。
    """
    faults = []
    if run is None:
        return ["⑩ attestation：head_sha=%s… 无 Build run（run 未触发 / API 窗口不足，"
                "fail-closed）" % code_tree[:12]]
    run_id = run.get("id")
    if run.get("status") != "completed":
        faults.append("⑩ attestation：run %s status=%s != completed（fail-closed）"
                      % (run_id, run.get("status")))
    if run.get("conclusion") != "success":
        faults.append("⑩ attestation：run %s conclusion=%s != success"
                      % (run_id, run.get("conclusion")))
    if (run.get("head_sha") or "").lower() != code_tree.lower():
        faults.append("⑩ attestation：run %s head_sha=%s != index code_tree=%s…"
                      % (run_id, (run.get("head_sha") or "")[:12], code_tree[:12]))
    job = pick_arch_guard_job(jobs)
    if job is None:
        faults.append("⑩ attestation：run %s 无 Arch guard job（job 结构漂移，fail-closed）"
                      % run_id)
    else:
        if job.get("conclusion") != "success":
            faults.append("⑩ attestation：Arch guard job conclusion=%s != success"
                          % job.get("conclusion"))
        step = pick_mutation_step(job)
        if step is None:
            faults.append("⑩ attestation：Arch guard job 缺 `Mutation selftest` step"
                          "（step 结构漂移，fail-closed）")
        elif step.get("conclusion") != "success":
            faults.append("⑩ attestation：Mutation selftest step conclusion=%s != success"
                          % step.get("conclusion"))
    if logs_text is None:
        faults.append("⑩ attestation：Arch guard job 日志取不到（fail-closed）")
    else:
        ci = parse_selftest_summary(logs_text)
        if ci is None:
            faults.append("⑩ attestation：job 日志缺 `selftest: <p>/<t> PASS` 汇总行"
                          "（脚本输出形态漂移，fail-closed）")
        else:
            paper = parse_paper_selftest(paper_text) if paper_text else None
            if paper is None:
                faults.append("⑩ attestation：g6 纸缺 `selftest <p>/<t> PASS`（纸锚 fail-closed）")
            elif ci != paper:
                faults.append("⑩ attestation：CI selftest=%d/%d 与 g6 纸 %d/%d 不一致"
                              "（执行来源与纸面声明脱钩）"
                              % (ci[0], ci[1], paper[0], paper[1]))
    # 纸 ↔ 树绑定（用户裁决 1 字面「与 g6 纸内嵌执行头…做机器对账」）：
    # ① 纸 commit 行 == index code_tree（收尾批回填后同值）；② 纸内嵌执行头
    # `arch-guard-selftest: head = <40hex>` ∈ {纸 head, 纸 commit}（⑯-b 同义，
    # 本锚独立复算 —— 内嵌头是本地脏树跑 selftest 时的 HEAD（= BASE），与 CI run
    # head_sha（code_tree）合法地不同，故只做 ∈ 校验不做相等校验）。
    if paper_text:
        m_commit = PAPER_COMMIT_RE.search(paper_text)
        if m_commit is None:
            faults.append("⑩ attestation：g6 纸缺 `commit = <40hex>` 身份行（fail-closed）")
        elif m_commit.group(1).lower() != code_tree.lower():
            faults.append("⑩ attestation：g6 纸 commit=%s… != index code_tree=%s…"
                          "（纸树脱钩）" % (m_commit.group(1)[:12], code_tree[:12]))
        m_head = PAPER_EMBEDDED_HEAD_RE.search(paper_text)
        if m_head is None:
            faults.append("⑩ attestation：g6 纸缺内嵌执行头"
                          " `arch-guard-selftest: head = <40hex>`（fail-closed）")
        else:
            paper_head = _paper_head(paper_text)
            if (m_head.group(1).lower() != code_tree.lower()
                    and (paper_head is None
                         or m_head.group(1).lower() != paper_head.lower())):
                faults.append("⑩ attestation：g6 纸内嵌执行头 head=%s… 不属于"
                              " {纸 head, 纸 commit}（⑯-b 同义复算失败）"
                              % m_head.group(1)[:12])
    if code_tree.lower() not in registry_heads:
        faults.append("⑩ attestation：code_tree=%s… 未在契约㉒ 登记表（w105 §五）以"
                      " 40hex head 命中（外部真值缺失，fail-closed）" % code_tree[:12])
    return faults


def api_get(url, token, timeout=30):
    req = urllib.request.Request(url, headers={
        "Accept": "application/vnd.github+json",
        "User-Agent": "harness-attest-selftest",
        **({"Authorization": "Bearer %s" % token} if token else {}),
    })
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def fetch_job_logs(job_id, token, timeout=60):
    """job 日志：API 302 到带 SAS 的 blob URL（text/plain），手动跟随重定向。

    🔴 不能让 urllib 自动跟随：跨域重定向时 urllib 会把 `Authorization: Bearer
    <github token>` 原样转发给 blob 存储，Azure 视其为无效凭据 ⇒ 401
    （curl -L 默认剥除跨域 Authorization，故 curl 可通而 urllib 不可通 —— 实测）。
    """
    url = "%s/actions/jobs/%s/logs" % (API, job_id)
    req = urllib.request.Request(url, headers={
        "Accept": "application/vnd.github+json",
        "User-Agent": "harness-attest-selftest",
        **({"Authorization": "Bearer %s" % token} if token else {}),
    })

    class _NoRedirect(urllib.request.HTTPRedirectHandler):
        def redirect_request(self, req, fp, code, msg, headers, newurl):
            return None

    opener = urllib.request.build_opener(_NoRedirect)
    try:
        with opener.open(req, timeout=timeout) as resp:
            return resp.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as exc:
        if exc.code not in (301, 302, 303, 307, 308):
            raise
        loc = exc.headers.get("Location")
        if not loc:
            raise
        req2 = urllib.request.Request(loc, headers={
            "User-Agent": "harness-attest-selftest",
            "Accept": "text/plain",
        })
        with urllib.request.urlopen(req2, timeout=timeout) as resp2:
            return resp2.read().decode("utf-8", "replace")


def select_run(listing, current_run_id):
    """按 head_sha 查询结果选 Build run（main 的 run 选择路径，W122 抽出可测）。

    返回 ("note", None)：单提交波 —— code_tree 的 Build run 即当前 run，不可自证，
    调用方按契约㉒ 同款口径 NOTE 跳过；返回 ("run", run)：选中的 run（排除当前 run）；
    返回 ("none", None)：无可用 Build run（fail-closed 由 attest 判）。
    🔴 NOTE 判定必须在「排除当前 run」**之前**（先排除再判 ⇒ NOTE 分支恒不可达，
    单提交波会假红「无 Build run」—— W121 外审 P2-1，W122 修复）。
    """
    runs = [r for r in listing.get("workflow_runs", [])
            if r.get("name") == "Build"]
    runs.sort(key=lambda r: r.get("created_at") or "", reverse=True)
    if (runs and current_run_id
            and str(runs[0].get("id")) == current_run_id):
        return "note", None
    runs = [r for r in runs
            if not (current_run_id and str(r.get("id")) == current_run_id)]
    return ("run", runs[0]) if runs else ("none", None)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--wave", required=True, help="波号（121 / w121）")
    ap.add_argument("--root", default=os.path.dirname(
        os.path.dirname(os.path.abspath(__file__))))
    ap.add_argument("--run-id", default="", help="指定 Build run id（缺省按 head_sha 查询）")
    ap.add_argument("--token", default=os.environ.get("GITHUB_TOKEN", ""))
    ap.add_argument("--paper", default="", help="g6 纸路径（缺省按波号推导）")
    # 测试 / 离线注入点（CI 不传，走 API）：
    ap.add_argument("--run-json", default="", help="本地 run JSON（替代 API）")
    ap.add_argument("--jobs-json", default="", help="本地 jobs JSON（替代 API）")
    ap.add_argument("--logs-file", default="", help="本地 job 日志文本（替代 API）")
    ap.add_argument("--registry-file", default="", help="本地登记表文本（替代仓内文件）")
    args = ap.parse_args(argv)

    wave = str(args.wave).lower().lstrip("w")
    root = args.root
    index_path = os.path.join(root, "evidence", "raw", "w%s" % wave, "index.md")
    if not os.path.isfile(index_path):
        print("FAULT ⑩ attestation：evidence/raw/w%s/index.md 缺失（fail-closed）" % wave)
        return 2
    with open(index_path, "r", encoding="utf-8") as f:
        code_tree = parse_index_code_tree(f.read())
    if code_tree is None or not HEX40.match(code_tree):
        print("NOTE  attest-selftest: code_tree 为 pending / 缺失（主批阶段），"
              "⑩ 轻量 attestation 待收尾批回填后行使（与 ⑯-d 同口径）")
        return 0
    paper_path = args.paper or os.path.join(
        root, "evidence", "raw", "w%s" % wave, "g6_selftest_w%s.txt" % wave)
    if not os.path.isfile(paper_path):
        print("FAULT ⑩ attestation：%s 缺失（g6 纸锚 fail-closed）" % paper_path)
        return 2
    with open(paper_path, "r", encoding="utf-8") as f:
        paper_text = f.read()
    registry_path = args.registry_file or os.path.join(root, "docs", "w105-dispatch.md")
    if not os.path.isfile(registry_path):
        print("FAULT ⑩ attestation：契约登记表 %s 缺失（fail-closed）" % registry_path)
        return 2
    with open(registry_path, "r", encoding="utf-8") as f:
        registry_heads = parse_registry_heads(f.read())

    try:
        if args.run_json:
            with open(args.run_json, "r", encoding="utf-8") as f:
                run = json.load(f)
        elif args.run_id:
            run = api_get("%s/actions/runs/%s" % (API, args.run_id), args.token)
        else:
            listing = api_get("%s/actions/runs?head_sha=%s&per_page=20"
                              % (API, code_tree), args.token)
            current_run_id = os.environ.get("GITHUB_RUN_ID", "")
            verdict, run = select_run(listing, current_run_id)
            if verdict == "note":
                print("NOTE  attest-selftest: code_tree 的 Build run 即当前 run"
                      "（单提交波形态），⑩ 轻量 attestation 无法对同 run 并行 job 自证"
                      " —— 按契约㉒「tip run 由下一波声明」同款口径跳过（不写成已对账）")
                return 0
        if args.jobs_json:
            with open(args.jobs_json, "r", encoding="utf-8") as f:
                jobs = json.load(f).get("jobs", [])
        else:
            jobs = api_get("%s/actions/runs/%s/jobs?per_page=20"
                           % (API, run["id"]), args.token).get("jobs", [])
        job = pick_arch_guard_job(jobs)
        if args.logs_file:
            with open(args.logs_file, "r", encoding="utf-8") as f:
                logs_text = f.read()
        elif job is not None:
            logs_text = fetch_job_logs(job["id"], args.token)
        else:
            logs_text = None
    except Exception as exc:  # noqa: BLE001 — 网络/API 一律 fail-closed
        print("FAULT ⑩ attestation：API / 日志获取失败（%s）⇒ fail-closed" % exc)
        return 2

    faults = attest(run, jobs, logs_text, paper_text, registry_heads, code_tree)
    if faults:
        for fault in faults:
            print("FAULT %s" % fault)
        return 1
    ci = parse_selftest_summary(logs_text or "")
    print("attest-selftest: OK run=%s head=%s selftest=%d/%d PASS"
          "（⑩ 轻量形态：执行来源 = CI Arch guard job 实跑，声明绑定见 g6 纸）"
          % (run.get("id"), code_tree[:12], ci[0], ci[1]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
