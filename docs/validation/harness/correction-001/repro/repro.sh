#!/usr/bin/env bash
# Reprodução de F-H21-01 (mesmo roteiro do avaliador, evaluation-001 §28), contra o produto no ar.
# Uso: repro.sh <base-url>
set -u
API="${1:-http://localhost:8080}"
KEY="catraca-local-partner-key-2026"
J=$(mktemp -d)
echo "base=$API  $(date -u +%FT%TZ)"
curl -s -c "$J/c" "$API/api/public/csrf" -o /dev/null
X=$(awk '$6=="XSRF-TOKEN"{print $7}' "$J/c")
curl -s -b "$J/c" -c "$J/c" -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $X" \
  -d '{"email":"organizador.a@catraca.test","password":"catraca-local-123"}' \
  -o /dev/null -w "login HTTP %{http_code}\n" "$API/api/auth/login"
S1=$(awk '$6=="JSESSIONID"{print $7}' "$J/c")
echo "me (antes)                         HTTP $(curl -s -o /dev/null -w '%{http_code}' -b "JSESSIONID=$S1" "$API/api/auth/me")"
for i in 1 2 3; do
  H=$(curl -s -D - -o /dev/null -H "X-Api-Key: $KEY" -b "JSESSIONID=$S1" "$API/api/partner/events")
  CODE=$(printf '%s' "$H" | head -1 | tr -d '\r')
  SC=$(printf '%s' "$H" | grep -ci '^set-cookie: JSESSIONID' || true)
  ME=$(curl -s -o /dev/null -w '%{http_code}' -b "JSESSIONID=$S1" "$API/api/auth/me")
  echo "tentativa $i: partner+chave+cookie -> $CODE | Set-Cookie JSESSIONID: $SC | me com id original HTTP $ME"
done
echo "controle: partner sem chave + cookie -> HTTP $(curl -s -o /dev/null -w '%{http_code}' -b "JSESSIONID=$S1" "$API/api/partner/events") | me HTTP $(curl -s -o /dev/null -w '%{http_code}' -b "JSESSIONID=$S1" "$API/api/auth/me")"
# 30 chamadas simultâneas com o mesmo cookie (cenário do CT-F07-017)
for i in $(seq 1 30); do curl -s -o /dev/null -H "X-Api-Key: $KEY" -b "JSESSIONID=$S1" "$API/api/partner/events" & done; wait
echo "após 30 simultâneas: me com id original HTTP $(curl -s -o /dev/null -w '%{http_code}' -b "JSESSIONID=$S1" "$API/api/auth/me")"
rm -rf "$J"
