// Testes da comprovação de paralelismo (scripts/governance/check-parallelism.mjs) no modo local
// (--range). As datas são definidas só neste repositório TEMPORÁRIO de teste, para exercitar a
// regra; o script em si nunca cria commits nem altera datas.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { cleanup, commitAll, gitIn, initGit, run, tempDir } from './helpers.mjs';

function commitAt(root, file, iso) {
  writeFileSync(join(root, file), `${iso}\n`);
  return commitAll(root, `feat: ${file}`, { GIT_AUTHOR_DATE: iso, GIT_COMMITTER_DATE: iso });
}

// base → branch A com commits em timesA, branch B com commits em timesB.
function twoBranches(timesA, timesB) {
  const root = initGit(tempDir());
  commitAt(root, 'base.txt', '2026-12-01T08:00:00Z');
  gitIn(root, ['branch', 'feature/F05']);
  gitIn(root, ['switch', '-q', '-c', 'feature/F04']);
  timesA.forEach((t, i) => commitAt(root, `a${i}.txt`, t));
  gitIn(root, ['switch', '-q', 'feature/F05']);
  timesB.forEach((t, i) => commitAt(root, `b${i}.txt`, t));
  return root;
}
const check = (root, extra = []) => run('check-parallelism.mjs', ['--root', root, '--range', 'F04=main..feature/F04', '--range', 'F05=main..feature/F05', ...extra]);

test('commits intercalados comprovam a execução simultânea', () => {
  const root = twoBranches(['2026-12-01T09:00:00Z', '2026-12-01T11:00:00Z'], ['2026-12-01T09:30:00Z', '2026-12-01T10:30:00Z']);
  try {
    const out = join(root, 'evidence.json');
    const r = check(root, ['--json', out]);
    assert.equal(r.code, 0, r.out);
    assert.match(r.out, /OK\s+first\(F04\) < last\(F05\)/);
    const ev = JSON.parse(readFileSync(out, 'utf8'));
    assert.equal(ev.parallel, true);
    assert.equal(ev.prs.length, 2);
  } finally {
    cleanup(root);
  }
});

test('features feitas uma depois da outra não comprovam paralelismo', () => {
  const root = twoBranches(['2026-12-01T09:00:00Z', '2026-12-01T10:00:00Z'], ['2026-12-01T11:00:00Z', '2026-12-01T12:00:00Z']);
  try {
    const r = check(root);
    assert.equal(r.code, 1, r.out);
    assert.match(r.out, /FAIL first\(F05\) < last\(F04\)/);
  } finally {
    cleanup(root);
  }
});

test('branch sem commits próprios é impedimento, não aprovação', () => {
  const root = twoBranches(['2026-12-01T09:00:00Z'], []);
  try {
    const r = check(root);
    assert.equal(r.code, 3, r.out);
  } finally {
    cleanup(root);
  }
});

test('uso incorreto retorna código 2', () => {
  const r = run('check-parallelism.mjs', ['--range', 'F04=main..x']);
  assert.equal(r.code, 2, r.out);
});
