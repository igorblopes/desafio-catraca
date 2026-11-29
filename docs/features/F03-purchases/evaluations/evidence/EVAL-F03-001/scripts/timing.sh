source /tmp/claude-0/-home-user/23783414-6d4e-5194-9dd8-9b56f8a9004e/scratchpad/ev/lib.sh
T=$EV/timing; mkdir -p $T; cd $T
C1=4000********0001; C2=4000********0002; C3=4000********0003; C4=4000********0004; C5=4000********0005; C99=4000********0099
E002=$(new_event $J/orgA.jar "EVAL-F03-001-CT-F03-002" 5 10000)
E006=$(new_event $J/orgA.jar "EVAL-F03-001-CT-F03-006" 5 10000)
E008=$(new_event $J/orgA.jar "EVAL-F03-001-CT-F03-008" 5 10000)
E009=$(new_event $J/orgA.jar "EVAL-F03-001-CT-F03-009" 2 10000)
E010=$(new_event $J/orgA.jar "EVAL-F03-001-CT-F03-010" 5 10000)
E57=$(new_event $J/orgA.jar "EVAL-F03-001-E57-reserva-pendente" 1 10000)
printf "E002=%s\nE006=%s\nE008=%s\nE009=%s\nE010=%s\nE57=%s\n" $E002 $E006 $E008 $E009 $E010 $E57 > events.env
echo "seats_before E009=$(seats $E009) E57=$(seats $E57)" > seats.txt
# pg_stat_activity sampler (CT-F03-002), 1/s por 12 s
( for i in $(seq 12); do echo "$(date -u +%T.%3N) $(sqlt "select count(*) from pg_stat_activity where datname='catraca' and state like 'idle in transaction%'")"; sleep 1; done > pgstat.txt ) &
for k in 1 2 3; do node $EV/track.mjs $J/part.jar $E002 $C3 45 CT002-$k > ct002-$k.json & done
for k in 1 2 3; do node $EV/track.mjs $J/part.jar $E006 $C1 8 CT006-$k > ct006-$k.json & done
for k in 1 2; do node $EV/track.mjs $J/part.jar $E008 $C3 45 CT008-$k > ct008-$k.json & done
for k in 1 2; do node $EV/track.mjs $J/part.jar $E009 $C4 45 CT009-$k > ct009-$k.json & done
node $EV/track.mjs $J/part.jar $E010 $C99 8 CT010-0099 > ct010-0099.json &
node $EV/track.mjs $J/part.jar $E010 $C5 8 CT010-0005 > ct010-0005.json &
node $EV/track.mjs $J/part.jar $E010 $C2 8 E59-0002 > e59-0002.json &
node $EV/track.mjs $J/part.jar $E57 $C4 45 E57-0004 > e57-0004.json &
# 5.7: leituras imediatas e antes de 30 s
sleep 1.5
{ echo "t+~1.5s seats E57=$(seats $E57) E009=$(seats $E009)"
  echo "nova compra E57 (P2, 0001):"; buy $J/part2.jar $E57 $C1 | tr '\n' ' '; echo
  echo "vitrine /api/public/events lista E57:"; curl -s $BASE/api/public/events | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);const a=(j.items||j).find(e=>e.id===process.argv[1]);console.log(JSON.stringify(a))})' $E57
} > e57-during.txt 2>&1
sleep 20; echo "t+~22s seats E57=$(seats $E57) E009=$(seats $E009)" >> e57-during.txt
wait
echo "seats_after(>=45s) E009=$(seats $E009) E57=$(seats $E57)" >> seats.txt
echo "E57 compra com 0001 após liberação:" >> e57-during.txt
node $EV/track.mjs $J/part2.jar $E57 $C1 8 E58-reuso-0001 > e58-reuse.json
echo "seats_final E57=$(seats $E57)" >> seats.txt
echo DONE > done.flag
