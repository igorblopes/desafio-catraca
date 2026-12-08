// CT-F04-022 (CHG-012, W7): `npm run eval:concurrency -- --base <url> --env <id>` lê banco e log
// de OUTRO ambiente local, somente leitura. O `docker` e o `curl` são substituídos por stubs que
// registram cada chamada: nenhum container real é usado e nada é escrito em ambiente nenhum.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, mkdirSync, writeFileSync, readFileSync, existsSync, rmSync, chmodSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, dirname } from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const REPO = join(dirname(fileURLToPath(import.meta.url)), '..', '..');
const LIB = join(REPO, 'scripts', 'eval', 'lib', 'target-env.sh').replace(/\\/g, '/');
const SCRIPT = join(REPO, 'scripts', 'eval', 'official-concurrency.sh').replace(/\\/g, '/');

// Stub do docker: responde a ps/inspect/exec/logs para o projeto "catraca-<alvo>" e grava cada
// chamada em $STUB_LOG. Variáveis: STUB_PROJECT (projeto existente), STUB_HEALTH (saúde do db).
const DOCKER_STUB = `#!/usr/bin/env bash
printf 'docker %s\\n' "$*" >> "$STUB_LOG"
case "$1" in
  ps)
    proj=""; svc=""
    for a in "$@"; do
      case "$a" in
        label=com.docker.compose.project=*) proj="\${a#label=com.docker.compose.project=}" ;;
        label=com.docker.compose.service=*) svc="\${a#label=com.docker.compose.service=}" ;;
      esac
    done
    [ -n "$STUB_PROJECT" ] && [ "$proj" = "$STUB_PROJECT" ] && echo "cid-$svc"
    exit 0 ;;
  inspect) echo "\${STUB_HEALTH:-healthy}"; exit 0 ;;
  exec) shift; [ "$1" = -i ] && shift; c="$1"; shift
    [ "$c" = cid-db ] || { echo "container inesperado $c" >&2; exit 1; }
    echo "SQL-OK $*"; exit 0 ;;
  logs) echo "purchase.rejected eventId=E1 channel=partner reason=sold_out"; exit 0 ;;
  *) echo "comando docker inesperado: $*" >&2; exit 99 ;;
esac
`;
const CURL_STUB = `#!/usr/bin/env bash
printf 'curl %s\\n' "$*" >> "$STUB_LOG"
exit 7
`;

function sandbox(env = {}) {
  const dir = mkdtempSync(join(tmpdir(), 'catraca-evalenv-'));
  const bin = join(dir, 'bin');
  mkdirSync(bin, { recursive: true });
  writeFileSync(join(bin, 'docker'), DOCKER_STUB);
  writeFileSync(join(bin, 'curl'), CURL_STUB);
  chmodSync(join(bin, 'docker'), 0o755);
  chmodSync(join(bin, 'curl'), 0o755);
  const log = join(dir, 'calls.log');
  writeFileSync(log, '');
  const fullEnv = { ...process.env, STUB_LOG: log.replace(/\\/g, '/'), STUB_PROJECT: '', STUB_HEALTH: 'healthy', ...env };
  const pathSep = process.platform === 'win32' ? ';' : ':';
  fullEnv.PATH = `${bin}${pathSep}${process.env.PATH}`;
  const bash = (script, args = []) => {
    const r = spawnSync('bash', ['-c', script, 'test', ...args], { env: fullEnv, encoding: 'utf8', cwd: REPO });
    return { code: r.status, out: `${r.stdout}${r.stderr}` };
  };
  const calls = () => (existsSync(log) ? readFileSync(log, 'utf8') : '');
  return { dir, bash, calls, done: () => rmSync(dir, { recursive: true, force: true }) };
}

const PATH_FIX = 'export PATH="$(cygpath -u "$STUB_BIN" 2>/dev/null || echo "$STUB_BIN"):$PATH"; ';

function withSandbox(env, fn) {
  const s = sandbox(env);
  const bin = join(s.dir, 'bin').replace(/\\/g, '/');
  const run = (script, args) => s.bash(`STUB_BIN='${bin}'; ${PATH_FIX}${script}`, args);
  try { fn({ ...s, run }); } finally { s.done(); }
}

test('[CT-F04-022] identificador inválido é recusado sem tocar no docker', () => withSandbox({}, ({ run, calls }) => {
  const r = run(`source '${LIB}'; target_env_check 'Bad!Id'`);
  assert.equal(r.code, 2, r.out);
  assert.match(r.out, /--env inválido/);
  assert.equal(calls(), '');
}));

test('[CT-F04-022] ambiente inexistente → código 3', () => withSandbox({ STUB_PROJECT: 'catraca-outro' }, ({ run }) => {
  const r = run(`source '${LIB}'; target_env_check w7alvo`);
  assert.equal(r.code, 3, r.out);
  assert.match(r.out, /catraca-w7alvo/);
}));

test('[CT-F04-022] banco não saudável → código 3', () => withSandbox({ STUB_PROJECT: 'catraca-w7alvo', STUB_HEALTH: 'starting' }, ({ run }) => {
  const r = run(`source '${LIB}'; target_env_check w7alvo`);
  assert.equal(r.code, 3, r.out);
  assert.match(r.out, /não está saudável/);
}));

test('[CT-F04-022] banco e log do ambiente alvo são lidos somente leitura', () => withSandbox({ STUB_PROJECT: 'catraca-w7alvo' }, ({ run, calls }) => {
  const r = run(`source '${LIB}'; target_env_check w7alvo && target_db_sql "select 1" && target_api_logs`);
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /SQL-OK/);
  assert.match(r.out, /select 1/);
  assert.match(r.out, /purchase\.rejected eventId=E1/);
  const log = calls();
  // Só consultas: ps, inspect, exec do psql no db e logs do api. Nada de compose up/down/rm/stop.
  for (const line of log.trim().split('\n')) {
    assert.match(line, /^docker (ps|inspect|exec -i cid-db sh -c|logs cid-api)\b/, `chamada inesperada: ${line}`);
  }
  assert.doesNotMatch(log, /^docker (compose|rm|stop|kill|restart|start|run|cp|volume|network)\b/m);
}));

test('[CT-F04-022] official-concurrency.sh: --env inválido sai com 2 e --env inexistente com 3, antes de qualquer compra', () => withSandbox({ STUB_PROJECT: '' }, ({ run, calls }) => {
  const bad = run(`bash '${SCRIPT}' --base http://localhost:1 --env 'X Y' --out "$(mktemp -d)"`);
  assert.equal(bad.code, 2, bad.out);
  const missing = run(`bash '${SCRIPT}' --base http://localhost:1 --env ninguem --out "$(mktemp -d)"`);
  assert.equal(missing.code, 3, missing.out);
  assert.doesNotMatch(calls(), /^curl /m, 'nenhuma requisição HTTP antes da validação do ambiente');
}));

test('[CT-F04-022] --help documenta --env', () => withSandbox({}, ({ run }) => {
  const r = run(`bash '${SCRIPT}' --help`);
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /--env <id>/);
}));
