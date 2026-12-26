#!/usr/bin/env sh
# Checks a running FundFlow through its public address: page, login with the real CSRF cookie, sample data.
set -eu
URL="${BASE_URL:-http://localhost:3000}"
COOKIES="$(mktemp)"
trap 'rm -f "$COOKIES"' EXIT

curl -fsS "$URL/funds/1/overview" | grep -q '<title>FundFlow</title>'
echo "ok: the website is served"

[ "$(curl -s -o /dev/null -w '%{http_code}' -c "$COOKIES" "$URL/api/me")" = 401 ]
echo "ok: the API needs a login"

TOKEN="$(awk '$6 == "XSRF-TOKEN" { print $7 }' "$COOKIES")"
[ -n "$TOKEN" ]
curl -fsS -o /dev/null -b "$COOKIES" -c "$COOKIES" -H "X-XSRF-TOKEN: $TOKEN" \
  --data-urlencode "username=${DEMO_USERNAME:-demo}" --data-urlencode "password=${DEMO_PASSWORD:-fundflow-demo}" \
  "$URL/api/login"
echo "ok: login works"

curl -fsS -b "$COOKIES" "$URL/api/funds" | grep -q 'Harbour Growth Fund'
echo "ok: the sample data is there"
curl -fsS "$URL/swagger-ui/index.html" | grep -qi 'swagger'
echo "ok: Swagger UI is served"
