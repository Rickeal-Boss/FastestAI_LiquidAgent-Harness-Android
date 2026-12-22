wave = w160
base = d5de33d2a417043d86025cbcdc04db9b14734bd957067e6ea37e485ba0fc600d
code_tree = aecf624ce9ad482b5a8c52e916479e0a5b87fd65a2c1fa938012636a5818e6cd
final_evidence_tree = c2229d5e2c5d4eb0f93759a40cd0d618359f22d7d35f07559a98f93951efa438
prev_final_evidence_tree = d5de33d2a417043d86025cbcdc04db9b14734bd957067e6ea37e485ba0fc600d

| 文件 | 内容 | 备注 |
|---|---|---|
| g1_guard_w160.txt | arch-guard PASS ok=28 vacuous=1；core-design-liquid 4500/4500 顶格 | head=主批 实跑（600ms 终版复跑） |
| g2_mutations_w160.txt | 变异 5/5 必红（录制门/合成门/容差/拉伸轴/时刻）+ 还原 sha256 一致 | 自动化脚本实跑 |
| g3_fulltest_w160.txt | 1421/0/0/0 | head=主批 实跑（600ms 终版复跑） |
| g4_apk_w160.txt | versionCode 8 / 1.0.7-debug / sha256 2df2e274…；正式版按用户指示暂停 | 见文件 |
| g5_device.txt | 流式 p90 40.2→23.0ms（>28ms 帧 34→0）/ 滚动回归 p90 17ms / calculator 43ms / FATAL=0 | 见文件；序列号已脱敏 |
| aux_gates_w160.txt | w55 / verify-manifests / scripts 单测 rc=0 | 见文件 |
| ci_runs_w160.txt | 新仓 CI run 登记（含 W159 tip 补登记） | 见文件（收尾批回填） |

证据边界说明：g1/g2/g3/g4 为「主批代码树」时点实跑（600ms 终版）；g5 为同包装机实测。
本波无 release_v*.txt（正式版测试暂停，恢复时点待用户指令）。
