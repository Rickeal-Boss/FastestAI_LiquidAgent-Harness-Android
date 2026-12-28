# W201 证据索引

wave = w201
head = f460f0aca6fc3511c5475bae9fbf2a57426669b81bf3bbae10ce8fb5a2028691（批1 = 本波最后代码提交）
提交链：首笔 34d1a81（契约㉒补登 W200 收尾批 tip 双 run + 重算 w200 MANIFEST）→ 批1 f460f0a（记忆沉淀链收口 + 判据补强 + 12 必红变异，本波最后代码提交）
发版：无（不打 tag、不跑 release.yml，versionCode 15 / 1.0.14 冻结）

| 纸 | 内容 |
|---|---|
| g1_guard_w201.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 49738/49999（+95：core-data +57 / core-agent +27 / feature-tools +5 / feature-settings +4 / core-agent-loop +1 / app +1）；G13 221 测试文件 |
| g2_mutations_w201.txt | 12/12 RED：m01–m12（G15c 分段 / 注释化假绿 / sanitizeContent / 时间戳单调 / md 引用化 / memory_write 免审 / delete 语义 / 48dp / 缩略图上界 / pruneOrder 次键 / w55 认领 / G15a 注释免疫）；m10 初版 NOT-RED（NTFS 枚举序）如实记录，重设后转红 |
| g3_fulltest_w201.txt | fulltest 1648/0/0/0（22 模块含 1 豁免，221 XML）；+7 @Test（1641→1648）；EXPECTED_TESTS 1648 同提交对账 |
| g4_apk_w201.txt | 终态 debug 包 71391960 B，sha256 d4fb0fb9…；三步安装法 Success（versionCode 15 / 1.0.14-debug） |
| g5_device_w201.txt | 冷启 COLD 1325ms + 记忆链全路径（审批卡弹卡 → 拒绝路径 denied by user → 允许路径 memory.json/md 落盘 + 引用化 + sandboxes 零镜像 → memory_rendered=1/1 读回 → 长期记忆页 48dp → 删除空态）+ journal 260 行 130/130 配平 + FATAL/ANR 0；灭屏 tap 环境注意项如实记录 |
| aux_gates_w201.txt | w55 OK 认领 23 / verify_contract_status rows=32 bad=0 / 行注记 201 / scripts 单测 224 OK / w46 scanned=1610 unregistered=0 rc=0（dirty=yes 为未提交新纸，route2=0） |
| ci_runs_w201.txt | 批1 双 run 公开 API 实查四字段（文档批 run 由 W202 首笔按契约㉒补登） |
| MANIFEST_w201.txt | 本目录清单（gen-manifest.py 201 生成 + verify-manifests.py 复算：51 份 410 行 ok=410 bad=0 rc=0，收尾批重算终值） |

说明：本波 12 组变异全红（m10 重设：pruneOrder 纯函数 + reversed 显式打乱输入，判据全平台确定性）。
