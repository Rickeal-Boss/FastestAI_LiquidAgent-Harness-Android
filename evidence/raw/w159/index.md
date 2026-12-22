wave = w159
base = fffcf385e85cddb8153569d58f146af78e5b9b9df4d66f9c504c04ec8be21c00
code_tree = 2dce61b41fd36b325814141dd31edfa850981b5bfb098af29758252948b69f80
final_evidence_tree = 52314c2db5ac7c5004d70a1e988ba7f54a43100bddc1017a2200442842913926
prev_final_evidence_tree = fffcf385e85cddb8153569d58f146af78e5b9b9df4d66f9c504c04ec8be21c00

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard.txt | arch-guard PASS ok=28 vacuous=1；4464/4500（core-design-liquid 照 W7 先例扩容 +100） | head=主批 实跑 |
| g2_mutations_w159.txt | 1 组变异必红（frozen 拦截）、还原哈希一致 | 自动化脚本实跑 |
| g3_fulltest.txt | 1419/0/0/0 | head=主批 实跑 |
| g4_apk.txt | versionCode 7 / 1.0.6-debug / sha256 b198e20d… / 装机回读同值 | 见文件 |
| g5_device.txt | 滚动 p90 40→15ms / 分段剖析 / 对照实验 / calculator 24642 / FATAL=0 | 见文件；设备序列号已脱敏 |
| aux_gates_w159.txt | w55 / w46 / verify-manifests / scripts 单测 rc=0 | 见文件 |
| ci_runs_w159.txt | 新仓 CI run 登记（Build / Secret scan / Release） | 见文件（收尾批回填） |
| release_v1.0.6.txt | 正式版 v1.0.6 发布记录（资产摘要 / 签名） | 见文件（收尾批回填；正式包仅 CI 构建） |

证据边界说明：g1/g2/g3/g4 为「主批代码树」时点实跑；g5 为同包装机实测。
