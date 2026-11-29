# uso: conc.sh <eventId> <outdir> <n>  — n compras simultâneas, 1 participante por processo (xargs -P n)
source /tmp/claude-0/-home-user/23783414-6d4e-5194-9dd8-9b56f8a9004e/scratchpad/ev/lib.sh
EVID=$1; OUT=$2; N=${3:-30}; mkdir -p $OUT
one() { i=$(printf %02d $1); jar=$J/c/p$i.jar; X=$(awk '$6=="XSRF-TOKEN"{print $7}' $jar)
  curl -s -o $OUT/out-$i.json -w "$i %{http_code} %{time_total}\n" -b $jar -H "X-XSRF-TOKEN: $X" -H "Content-Type: application/json" \
    -d '{"cardNumber":"4000********0001"}' -X POST $BASE/api/me/events/$EVID/purchases; }
export -f one; export J BASE OUT EVID
seq $N | xargs -P $N -I{} bash -c 'one {}' > $OUT/codes.txt
