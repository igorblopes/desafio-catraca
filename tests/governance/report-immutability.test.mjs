// Testes da verificação de imutabilidade (scripts/governance/check-report-immutability.mjs).
// Cada cenário usa um repositório Git TEMPORÁRIO; o histórico real nunca é tocado.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdirSync, renameSync, rmSync, writeFileSync, appendFileSync } from 'node:fs';
import { join } from 'node:path';
import { cleanup, commitAll, gitIn, initGit, run, tempDir } from './helpers.mjs';

const REPORT = 'docs/features/F01-alpha/evaluations/EVAL-F01-001-20261201.md';
const EVIDENCE = 'docs/features/F01-alpha/evaluations/evidence/EVAL-F01-001/out.txt';

function repoWithReport() {
  const root = initGit(tempDir());
  mkdirSync(join(root, 'docs/features/F01-alpha/evaluations/evidence/EVAL-F01-001'), { recursive: true });
  writeFileSync(join(root, 'docs/features/F01-alpha/spec.md'), 'spec\n');
  commitAll(root, 'docs: spec');
  writeFileSync(join(root, REPORT), 'relatório 001\n');
  writeFileSync(join(root, EVIDENCE), 'saída\n');
  commitAll(root, 'docs(F01): add evaluation report EVAL-F01-001');
  return root;
}
const check = (root) => run('check-report-immutability.mjs', ['--root', root]);

function scenario(name, mutate, expectedCode, expectedText) {
  test(name, () => {
    const root = repoWithReport();
    try {
      mutate(root);
      const r = check(root);
      assert.equal(r.code, expectedCode, r.out);
      if (expectedText) assert.match(r.out, expectedText);
    } finally {
      cleanup(root);
    }
  });
}

scenario('relatório recém-criado é aceito', () => {}, 0, /OK 2 arquivo/);
scenario('novo relatório (nova avaliação) é aceito', (root) => {
  writeFileSync(join(root, 'docs/features/F01-alpha/evaluations/EVAL-F01-002-20261202.md'), 'relatório 002\n');
  commitAll(root, 'docs(F01): add evaluation report EVAL-F01-002');
}, 0, /OK 3 arquivo/);
scenario('alterar a spec ou o contrato não afeta a verificação', (root) => {
  appendFileSync(join(root, 'docs/features/F01-alpha/spec.md'), 'v2\n');
  commitAll(root, 'docs(F01): spec 0.2.0');
}, 0);
scenario('alteração de relatório commitado é reprovada', (root) => {
  appendFileSync(join(root, REPORT), 'PASS em tudo\n');
  commitAll(root, 'docs: ajusta relatório');
}, 1, /modificado em/);
scenario('alteração de evidência commitada é reprovada', (root) => {
  writeFileSync(join(root, EVIDENCE), 'outra saída\n');
  commitAll(root, 'docs: ajusta evidência');
}, 1, /evidence\/EVAL-F01-001\/out.txt: modificado/);
scenario('exclusão de relatório commitado é reprovada', (root) => {
  rmSync(join(root, REPORT));
  commitAll(root, 'docs: remove relatório');
}, 1, /removido ou renomeado/);
scenario('renomeação usada para substituir relatório é reprovada', (root) => {
  renameSync(join(root, REPORT), join(root, 'docs/features/F01-alpha/evaluations/EVAL-F01-002-20261201.md'));
  commitAll(root, 'docs: renomeia relatório');
}, 1, /removido ou renomeado/);
scenario('alteração desfeita em commit posterior continua reprovada (histórico da branch, não só o diff final)', (root) => {
  appendFileSync(join(root, REPORT), 'temporário\n');
  commitAll(root, 'docs: muda');
  writeFileSync(join(root, REPORT), 'relatório 001\n');
  commitAll(root, 'docs: desfaz');
}, 1, /modificado em/);
scenario('remoção seguida de recriação é reprovada', (root) => {
  rmSync(join(root, REPORT));
  commitAll(root, 'docs: remove');
  writeFileSync(join(root, REPORT), 'relatório 001 reescrito\n');
  commitAll(root, 'docs: recria');
}, 1, /recriado em/);
scenario('alteração local não commitada é reprovada', (root) => {
  appendFileSync(join(root, REPORT), 'edição local\n');
}, 1, /alteração local não commitada/);
scenario('alteração introduzida num commit de merge é reprovada', (root) => {
  gitIn(root, ['switch', '-q', '-c', 'outra']);
  writeFileSync(join(root, 'docs/features/F01-alpha/plan.md'), 'plano\n');
  commitAll(root, 'docs: plano');
  gitIn(root, ['switch', '-q', 'main']);
  gitIn(root, ['merge', '-q', '--no-ff', '--no-commit', 'outra']);
  appendFileSync(join(root, REPORT), 'mudança escondida no merge\n');
  gitIn(root, ['add', '-A']);
  gitIn(root, ['commit', '-q', '-m', 'merge'], {});
}, 1, /difere do commit de criação|modificado em/);

test('clone raso é tratado como impedimento (código 3), não como aprovação', () => {
  const src = repoWithReport();
  const dst = tempDir();
  try {
    gitIn(dst, ['clone', '-q', '--depth', '1', `file://${src.replace(/\\/g, '/')}`, 'clone']);
    const r = check(join(dst, 'clone'));
    assert.equal(r.code, 3, r.out);
    assert.match(r.out, /clone raso/);
  } finally {
    cleanup(src);
    cleanup(dst);
  }
});

test('diretório fora de um repositório Git é impedimento', () => {
  const dir = tempDir();
  try {
    const r = check(dir);
    assert.equal(r.code, 3, r.out);
  } finally {
    cleanup(dir);
  }
});
