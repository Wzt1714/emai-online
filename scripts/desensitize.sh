#!/usr/bin/env bash
# 脱敏脚本：扫描指定目录/文件，把疑似真实凭证替换为占位符。
# 用法：bash scripts/desensitize.sh <路径1> [路径2 ...]
# 说明：只处理文本文件；匹配到的模式会原地上重写，并输出被处理的文件清单。
set -euo pipefail

total=0

redact_file() {
  local file="$1"
  # 跳过二进制文件与空文件
  grep -Iq . "$file" 2>/dev/null || return 0

  local tmp
  tmp="$(mktemp)"
  sed -E \
    -e 's/re_[A-Za-z0-9_-]{16,}/re_REDACTED_REDACTED_REDACTED/g' \
    -e 's/whsec_[A-Za-z0-9_-]{16,}/whsec_REDACTED_REDACTED_REDACTED/g' \
    -e 's/sk-[A-Za-z0-9_-]{16,}/sk-REDACTED_REDACTED_REDACTED/g' \
    -e 's/access_token=[A-Za-z0-9_-]{16,}/access_token=REDACTED/g' \
    "$file" > "$tmp"

  if ! cmp -s "$file" "$tmp"; then
    cat "$tmp" > "$file"
    echo "[desensitize] 已脱敏: $file"
    total=$((total + 1))
  fi
  rm -f "$tmp"
}

for target in "$@"; do
  if [ -f "$target" ]; then
    redact_file "$target"
  elif [ -d "$target" ]; then
    while IFS= read -r -d '' file; do
      redact_file "$file"
    done < <(find "$target" -type f -print0)
  else
    echo "[desensitize] 跳过不存在路径: $target"
  fi
done

echo "[desensitize] 完成，共处理 ${total} 个文件"
