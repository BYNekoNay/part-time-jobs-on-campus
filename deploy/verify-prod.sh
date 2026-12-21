#!/usr/bin/env bash
# 生产环境冒烟验证脚本：所有敏感信息来自环境变量，任一检查失败返回非 0 退出码
# 用法：BASE_URL=https://workstudy.example.edu.cn ADMIN_USER=xxx ADMIN_PASSWORD=xxx ./verify-prod.sh
set -uo pipefail

BASE_URL="${BASE_URL:?请通过环境变量 BASE_URL 指定站点地址（https://...）}"
ADMIN_USER="${ADMIN_USER:?请通过环境变量 ADMIN_USER 指定管理员账号}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:?请通过环境变量 ADMIN_PASSWORD 指定管理员密码}"
CURL_EXTRA=()
if [ "${INSECURE_SKIP_TLS_VERIFY:-0}" = "1" ]; then
  CURL_EXTRA+=(-k)
fi

FAILED=0
check() {
  local name="$1" expected="$2" actual="$3"
  if [ "$expected" = "$actual" ]; then
    echo "[PASS] $name ($actual)"
  else
    echo "[FAIL] $name expected=$expected actual=$actual"
    FAILED=1
  fi
}

echo "=== 站点与安全头 ==="
HEADERS=$(curl -sS "${CURL_EXTRA[@]}" -D - -o /dev/null "$BASE_URL/" || true)
HTTP_CODE=$(echo "$HEADERS" | head -1 | awk '{print $2}')
check "首页 HTTP 状态" "200" "$HTTP_CODE"
if [[ "$BASE_URL" == https://* ]]; then
  echo "$HEADERS" | grep -qi "strict-transport-security" && echo "[PASS] HSTS 头存在" || { echo "[FAIL] 缺少 HSTS 头"; FAILED=1; }
else
  echo "[SKIP] BASE_URL 非 HTTPS（本地/内网 HTTP 调试），跳过 HSTS 断言";
fi
echo "$HEADERS" | grep -qi "x-content-type-options" && echo "[PASS] X-Content-Type-Options 存在" || { echo "[FAIL] 缺少 X-Content-Type-Options"; FAILED=1; }

echo "=== 接口文档在生产环境应关闭 ==="
DOC_CODE=$(curl -sS "${CURL_EXTRA[@]}" -o /dev/null -w "%{http_code}" "$BASE_URL/doc.html" || true)
check "doc.html 不可访问" "404" "$DOC_CODE"

echo "=== 管理员登录 ==="
LOGIN=$(curl -sS "${CURL_EXTRA[@]}" -X POST "$BASE_URL/api/v1/auth/login" \
  -H "Content-Type: application/json" \
  --data "$(printf '{"username":"%s","password":"%s"}' "$ADMIN_USER" "$ADMIN_PASSWORD")")
TOKEN=$(echo "$LOGIN" | sed -nE 's/.*"accessToken":"([^"]+)".*/\1/p')
if [ -n "$TOKEN" ]; then echo "[PASS] 登录返回 accessToken (len=${#TOKEN})"; else echo "[FAIL] 登录失败: ${LOGIN:0:120}"; FAILED=1; fi

if [ -n "$TOKEN" ]; then
  for path in "/api/v1/notices?page=1&size=3" "/api/v1/messages/unread-count" \
              "/api/v1/stats/overview" "/api/v1/stats/job-distribution" "/api/v1/stats/salary-trend?weeks=8"; do
    BODY=$(curl -sS "${CURL_EXTRA[@]}" "$BASE_URL$path" -H "Authorization: Bearer $TOKEN" || true)
    if echo "$BODY" | grep -q '"code":0'; then
      echo "[PASS] GET $path"
    else
      echo "[FAIL] GET $path => ${BODY:0:120}"
      FAILED=1
    fi
  done
fi

echo "=== 服务日志最近 5 行（需要日志读取权限）==="
if [ -r /var/log/workstudy/app.log ]; then
  tail -5 /var/log/workstudy/app.log
else
  sudo -n tail -5 /var/log/workstudy/app.log 2>/dev/null || echo "跳过：无权限读取 /var/log/workstudy/app.log"
fi

if [ "$FAILED" -ne 0 ]; then
  echo "CHECKS FAILED"
  exit 1
fi
echo "ALL CHECKS PASSED"
