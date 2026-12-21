#!/usr/bin/env bash
# 变更文件账实核对报告（只报告，不作为门禁）
# 失败统一 rc=2；所有校验和 diff 均先完成，避免输出半份报告
set -uo pipefail

die() {
  printf 'changed-files-report: %s\n' "$1" >&2
  exit 2
}

# 参数：base 必填，head 缺省 HEAD
if [ "$#" -lt 1 ] || [ "$#" -gt 2 ]; then
  printf 'usage: bash scripts/changed-files-report.sh <base-rev> [head-rev]\n' >&2
  exit 2
fi

base_rev=$1
head_rev=${2:-HEAD}

# 防止以 - 开头的伪 ref 被 git 当作选项
case "$base_rev" in -*) die "invalid base revision: $base_rev" ;; esac
case "$head_rev" in -*) die "invalid head revision: $head_rev" ;; esac

# 必须位于 git 仓库内
if ! git rev-parse --git-dir >/dev/null 2>&1; then
  die "not inside a git repository"
fi

# 解析为 commit；head 必须是完整 40 位 sha
if ! git rev-parse --verify --quiet "${base_rev}^{commit}" >/dev/null 2>&1; then
  die "cannot resolve base revision: $base_rev"
fi
if ! head_sha=$(git rev-parse --verify --quiet "${head_rev}^{commit}" 2>/dev/null); then
  die "cannot resolve head revision: $head_rev"
fi
if [ "${#head_sha}" -ne 40 ]; then
  die "head revision is not a full 40-character sha: $head_rev"
fi
case "$head_sha" in
  *[!0-9a-f]*) die "head revision is not a hexadecimal sha: $head_rev" ;;
esac

# 先完整取回 diff；git 调用失败时不输出任何报告
# --no-relative 防止 diff.relative 配置改变路径基准
if ! diff_out=$(git -c core.quotepath=false -c color.ui=false \
  diff --no-color --no-ext-diff --no-relative \
  --name-status --find-renames "${base_rev}..${head_rev}" 2>/dev/null); then
  die "git diff failed for ${base_rev}..${head_rev}"
fi

added_paths=(); added_keys=()
modified_paths=(); modified_keys=()
deleted_paths=(); deleted_keys=()

# 判据：A=added；D=deleted；R=重命名(显示 old -> new，计 modified，目录取新路径)；M/T 等=modified
while IFS=$'\t' read -r status p1 p2; do
  [ -n "$status" ] || continue
  [ -n "$p1" ] || continue
  case "$status" in
    A*)
      added_paths+=("$p1")
      added_keys+=("$p1")
      ;;
    D*)
      deleted_paths+=("$p1")
      deleted_keys+=("$p1")
      ;;
    R*)
      modified_paths+=("$p1 -> $p2")
      modified_keys+=("$p2")
      ;;
    C*)
      # 复制按新增处理；--find-renames 正常不产生 C
      added_paths+=("$p1 -> $p2")
      added_keys+=("$p2")
      ;;
    *)
      modified_paths+=("$p1")
      modified_keys+=("$p1")
      ;;
  esac
done <<< "$diff_out"

# 按顶层目录汇总：取路径第一个 / 之前的部分，根目录记作 .
if ! dir_table=$(
  {
    for ((i = 0; i < ${#added_keys[@]}; i++)); do
      printf 'A\t%s\n' "${added_keys[i]}"
    done
    for ((i = 0; i < ${#modified_keys[@]}; i++)); do
      printf 'M\t%s\n' "${modified_keys[i]}"
    done
    for ((i = 0; i < ${#deleted_keys[@]}; i++)); do
      printf 'D\t%s\n' "${deleted_keys[i]}"
    done
  } | LC_ALL=C awk -F '\t' '
    {
      p = $2
      n = index(p, "/")
      d = (n > 1) ? substr(p, 1, n - 1) : "."
      cnt[d SUBSEP $1]++
      seen[d] = 1
    }
    END {
      n = 0
      for (d in seen) dirs[++n] = d
      # 选择排序，按目录名升序，避免依赖外部 sort
      for (i = 1; i <= n; i++) {
        for (j = i + 1; j <= n; j++) {
          if ((dirs[j] "") < (dirs[i] "")) {
            t = dirs[i]; dirs[i] = dirs[j]; dirs[j] = t
          }
        }
      }
      for (i = 1; i <= n; i++) {
        d = dirs[i]
        printf "%s %d %d %d\n", d, cnt[d SUBSEP "A"] + 0, cnt[d SUBSEP "M"] + 0, cnt[d SUBSEP "D"] + 0
      }
    }
  '
); then
  die "failed to build directory summary"
fi

if ! now=$(date -u +%Y-%m-%dT%H:%M:%SZ); then
  die "failed to get UTC timestamp"
fi

# 头两行：head 用完整 sha，时间用 UTC 秒级 ISO8601
printf 'changed-files-report: head = %s at = %s\n' "$head_sha" "$now"
printf 'range = %s..%s\n' "$base_rev" "$head_rev"

printf '== added ==\n'
for ((i = 0; i < ${#added_paths[@]}; i++)); do
  printf '%s\n' "${added_paths[i]}"
done

printf '== modified ==\n'
for ((i = 0; i < ${#modified_paths[@]}; i++)); do
  printf '%s\n' "${modified_paths[i]}"
done

printf '== deleted ==\n'
for ((i = 0; i < ${#deleted_paths[@]}; i++)); do
  printf '%s\n' "${deleted_paths[i]}"
done

printf '== summary ==\n'
printf 'added: %d\n' "${#added_paths[@]}"
printf 'modified: %d\n' "${#modified_paths[@]}"
printf 'deleted: %d\n' "${#deleted_paths[@]}"
printf 'dir added modified deleted\n'
if [ -n "$dir_table" ]; then
  printf '%s\n' "$dir_table"
fi

exit 0
