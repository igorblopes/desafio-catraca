#!/bin/bash
. /tmp/claude-0/eval/env.sh
for i in $(seq -w 1 30); do em="p$i-eval-f04-001@catraca.test"; jar=$J/p$i.jar
  curl -s -c $jar -b $jar "$BASE/api/auth/me" -o /dev/null; X=$(awk '$6=="XSRF-TOKEN"{print $7}' $jar)
  c=$(curl -s -o /dev/null -w '%{http_code}' -c $jar -b $jar -H "X-XSRF-TOKEN: $X" -H "Content-Type: application/json" -d "{\"name\":\"Participante $i EVAL-F04-001\",\"email\":\"$em\",\"password\":\"<senha dos participantes de carga>\"}" $BASE/api/auth/register)
  login $jar $em <senha dos participantes de carga> > /dev/null; echo "$em register=$c me=$(call $jar GET /api/auth/me | tail -1)"; done
