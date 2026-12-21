# W143 证据索引（index）

wave = w143
base = d657c9e9f4e717bb61f0de336aac7716e3a19395
code_tree = 419837801c1b95a06e79ceadccc55726b501a21f
final_evidence_tree = pending
prev_final_evidence_tree = d657c9e9f4e717bb61f0de336aac7716e3a19395
at = 2026-12-20T02:35Z
---

## ① 波次构成

- **BASE** = `d657c9e`（W142 收尾批 = W142 波次最后提交，⑯-c 幂等）。`prev_final_evidence_tree` 说明：`d657c9e` = W142 收尾批（W142 波次真 tip，由本波首笔承接）；W142 收尾批双 run `50562048709`（Build，五 job 全 success）/`50562048760`（Secret scan，success，公开 API 实取，`created` 2026-12-20T00:55:56Z），已由本波主批首笔补登 w105 §五。
- **修复面**：F1 EXIF 方向自解析 + 单 fd 通道（W136-ⓒ-2 销账 + W142 流式版潜伏 bug 真机暴露）；F2 onGloballyPositioned 坐标去重（W142-ⓒ-1 销账）；F3 无效 uri 降级链复核（W136-ⓒ-1 待用户销账）。
- **判据**：+3 = 1361；fulltest **1361/0/0/0**；selftest **52/52 PASS**。
- **数字**：全仓 **47928/49999**（余 2086）；功能占比 **77.1%** ≥70% ✓；w46 三路 0（scanned=2479）；APK **72858736** B；Python *203*；verify manifests=86 rows=1185 rc=0。

## ② 证据件清单

| 件 | 内容 |
|---|---|
| g1_archguard_w143.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 47928/49999 |
| g2_w55_w143.txt | w55 探针 14/22/11 持平确认 |
| g3_fulltest_w143.txt | fulltest 1361/0/0/0（主批后补） |
| g4_build_w143.txt | localbuild 日志；APK 72858736 B / sha256 41d26f41… |
| g5_device_w143.txt | 真机行使：EXIF 两阶段实摔 + 单 fd + gfxinfo 复测 + F3 复核 + 脱敏复原 |
| g6_selftest_w143.txt | selftest 52/52 PASS（主批后补） |
| g9_funcshare_w143.txt | 功能占比 77.1%（≥70% ✓） |
| g10_python_tests_w143.txt | Python 单测 203 OK || shot_w143_exif6_chat.png | EXIF 壁纸聊天页（左红右绿 = orientation=6 转正；顶栏已脱敏） |
| shot_w143_exif6_settings.png | 设置页「已应用自定义壁纸」（顶栏已脱敏） |

## ③ CI 实况

- **CI 实况**：主批 `c8e534c` Build `50587558949` failure（verify-manifests BAD(hash)，numbers 改后未重生成 MANIFEST）+ 修复批1 `7cf0a57` `50588174216` failure（G16 中文硬编码 + MANIFEST 第三次同款）+ 修复批2 `c71fdb3` 双 failure（G16 + MANIFEST；Secret 3b-ext g4 路径字面）+ 修复批3 `170ad1c` Build `50590489210` failure（UNREGISTERED_RUN）+ 修复批4 `4198378` **Build `50591223112` success 五 job 全绿 = 本波唯一绿 Build 代码提交（code_tree 回填对象）** + 修复批5 `81af6d8` Build `50597219634` failure（UNREGISTERED_RUN）+ 修复批6 `f0f3b35` Build `50597841792` failure（UNREGISTERED_RUN）；Secret 各批见 w105 §五（修复批3/5/6 Secret 绿）。spec-w143 release `489742149` asset 迭代 `909238044`→`909312214`（spec-truth OK）。全部 14 run 登记 w105 §五，红 run 不销不掩。本波收尾批 tip run 由下一波首笔按契约㉒ 补登记。
