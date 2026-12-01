#!/usr/bin/env bash
# Passo oficial 15, uma rodada: o container prepara o evento e a página de gestão; o host roda o
# comando OFICIAL do brief (seq | xargs -P 30 curl) e sinaliza o fim da rajada.
# Uso: p15.sh E4|E5
set -u
W=/d/Projetos/Fullcycle/catraca-p22-hml/work
OUTD=$W/evidence/host
mkdir -p "$OUTD"
R=$1
rm -f "$W/ready-$R" "$W/trigger-$R"
bash /d/Projetos/Fullcycle/catraca-p22-hml/runner/run.sh p15 "$R" > "$OUTD/p15-$R-runner-output.txt" 2>&1 &
PID=$!
while [ ! -f "$W/ready-$R" ]; do sleep 0.2; done
API="http://localhost:8080"; KEY="${KEY:?defina KEY com a chave do README §5}"
EV=$(cat "$W/ready-$R")
export API KEY
eval "$R=\$EV"; export "$R"
START_ISO=$(date -u +%FT%T.%3NZ); START_MS=$(date +%s%3N)
seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w "%{http_code}\n" \
  -X POST "$API/api/partner/events/$EV/purchases" \
  -H "X-Api-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"buyerEmail":"carga{}@example.com","cardNumber":"4000000000000001"}' \
  | sort | uniq -c > "$OUTD/p15-$R-burst-result.txt"
END_MS=$(date +%s%3N); END_ISO=$(date -u +%FT%T.%3NZ)
printf '{"burstStartIso":"%s","burstStartEpoch":%s,"burstEndIso":"%s","burstEndEpoch":%s}' "$START_ISO" "$START_MS" "$END_ISO" "$END_MS" > "$W/trigger-$R"
{
  echo "Rodada $R — evento $R=$EV"
  echo "Comando (oficial, brief passo 15), executado no Git Bash do host com API=$API e KEY=\$KEY:"
  echo "seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w \"%{http_code}\\n\" -X POST \"\$API/api/partner/events/\$$R/purchases\" -H \"X-Api-Key: \$KEY\" -H \"Content-Type: application/json\" -d '{\"buyerEmail\":\"carga{}@example.com\",\"cardNumber\":\"4000000000000001\"}' | sort | uniq -c"
  echo "inicio_utc=$START_ISO"
  echo "fim_utc=$END_ISO"
  echo "duracao_ms=$((END_MS-START_MS))"
  echo "--- saída ---"
  cat "$OUTD/p15-$R-burst-result.txt"
} > "$OUTD/p15-$R-burst.txt"
wait $PID; RC=$?
cat "$OUTD/p15-$R-burst.txt"
grep -E "CHECK|phase-error" "$OUTD/p15-$R-runner-output.txt"
echo "runner_exit=$RC"
