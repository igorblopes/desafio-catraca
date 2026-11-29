// Testes do utilitário de transições (scripts/governance/state.mjs): o ciclo completo de uma
// feature, recusas sem efeito colateral e bloqueio/desbloqueio. Tudo em fixtures temporárias.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { baseState, cleanup, makeRepo, run, writeReport, writeState, SHA_A, SHA_B } from './helpers.mjs';

const state = (root) => JSON.parse(readFileSync(join(root, 'project-state.json'), 'utf8'));
const cli = (root, ...args) => run('state.mjs', ['--root', root, ...args]);

function withRepo(fn, initial = baseState()) {
  const root = makeRepo(initial);
  try { fn(root); } finally { cleanup(root); }
}

test('transição não permitida é recusada e o arquivo fica intacto', () => withRepo((root) => {
  const before = readFileSync(join(root, 'project-state.json'), 'utf8');
  const r = cli(root, 'transition', 'F01', 'IN_PROGRESS', '--branch', 'feature/F01-alpha');
  assert.equal(r.code, 1, r.out);
  assert.match(r.out, /PLANNED → IN_PROGRESS não permitida/);
  assert.equal(readFileSync(join(root, 'project-state.json'), 'utf8'), before);
}));

test('ciclo completo: planejada → concluída, lendo commit e veredito do relatório', () => withRepo((root) => {
  assert.equal(cli(root, 'transition', 'F01', 'READY').code, 0);
  assert.equal(cli(root, 'transition', 'F01', 'IN_PROGRESS').code, 1, 'exige --branch');
  assert.equal(cli(root, 'transition', 'F01', 'IN_PROGRESS', '--branch', 'feature/F01-alpha').code, 0);
  assert.equal(cli(root, 'transition', 'F01', 'AWAITING_EVALUATION', '--candidate', SHA_A).code, 1, 'exige evidência dos gates');
  assert.equal(cli(root, 'transition', 'F01', 'AWAITING_EVALUATION', '--candidate', SHA_A, '--gates-evidence', 'https://ci/run/1').code, 0);
  assert.equal(cli(root, 'transition', 'F01', 'IN_EVALUATION').code, 0);

  // Primeira avaliação reprova.
  const r1 = writeReport(root, { n: 1, commit: SHA_A, verdict: 'REPROVADA', results: { '001': 'PASS', '002': 'FAIL', '003': 'PASS' } });
  let r = cli(root, 'transition', 'F01', 'CHANGES_REQUIRED', '--report', r1);
  assert.equal(r.code, 0, r.out);
  assert.equal(state(root).features[0].evaluation.verdict, 'REPROVADA');

  // Correção, novo candidato e nova avaliação (relatório novo; o anterior permanece).
  assert.equal(cli(root, 'transition', 'F01', 'IN_PROGRESS').code, 0);
  assert.equal(cli(root, 'transition', 'F01', 'AWAITING_EVALUATION', '--candidate', SHA_B, '--gates-evidence', 'https://ci/run/2').code, 0);
  assert.equal(cli(root, 'transition', 'F01', 'IN_EVALUATION').code, 0);
  r = cli(root, 'transition', 'F01', 'AWAITING_INTEGRATION', '--report', r1);
  assert.equal(r.code, 1, 'relatório antigo não serve para a nova avaliação');
  const wrongCommit = writeReport(root, { n: 2, commit: SHA_A, verdict: 'APROVADA' });
  r = cli(root, 'transition', 'F01', 'AWAITING_INTEGRATION', '--report', wrongCommit);
  assert.equal(r.code, 1, r.out);
  assert.match(r.out, /avaliou a{40}, mas o candidato é b{40}/);
  const r2 = writeReport(root, { n: 3, commit: SHA_B, verdict: 'APROVADA' });
  // O relatório 002 (commit errado) continua existindo; o estado deve apontar o mais recente (003).
  r = cli(root, 'transition', 'F01', 'AWAITING_INTEGRATION', '--report', r2);
  assert.equal(r.code, 0, r.out);

  // Concluir exige PR e commit de integração.
  r = cli(root, 'transition', 'F01', 'COMPLETED');
  assert.equal(r.code, 1, r.out);
  assert.match(r.out, /exige integration.pullRequest/);
  r = cli(root, 'transition', 'F01', 'COMPLETED', '--pr', 'https://github.com/example/fixture/pull/7', '--integrated', 'c'.repeat(40));
  assert.equal(r.code, 0, r.out);
  const f = state(root).features[0];
  assert.equal(f.status, 'COMPLETED');
  assert.equal(f.evaluation.latestReport, r2);
  assert.deepEqual(f.lastTransition.from, 'AWAITING_INTEGRATION');

  // Regressão: reabrir exige motivo.
  assert.equal(cli(root, 'transition', 'F01', 'IN_PROGRESS').code, 1);
  assert.equal(cli(root, 'transition', 'F01', 'IN_PROGRESS', '--reason', 'regressão em CT-F01-002 na main').code, 0);
}));

test('relatório com veredito incoerente é recusado na transição', () => withRepo((root) => {
  const s = baseState();
  Object.assign(s.features[0], { status: 'IN_EVALUATION', implementation: { branch: 'feature/F01-alpha', candidateCommit: SHA_A, gatesEvidence: 'ci' } });
  writeState(root, s);
  const rel = writeReport(root, { commit: SHA_A, verdict: 'APROVADA', results: { '001': 'PASS', '002': 'NOT_RUN', '003': 'PASS' } });
  const r = cli(root, 'transition', 'F01', 'AWAITING_INTEGRATION', '--report', rel);
  assert.equal(r.code, 1, r.out);
  assert.match(r.out, /relatório incoerente/);
}));

test('bloqueio exige impedimento registrado e o desbloqueio volta ao estado anterior', () => withRepo((root) => {
  assert.equal(cli(root, 'transition', 'F01', 'BLOCKED').code, 1);
  let r = cli(root, 'block', 'F01', '--id', 'BLK-010', '--category', 'INFRASTRUCTURE_FAILURE', '--description', 'Docker indisponível', '--impact', 'gates não rodam', '--action', 'reiniciar o daemon', '--owner', 'HUMAN');
  assert.equal(r.code, 0, r.out);
  assert.equal(state(root).features[0].status, 'BLOCKED');
  assert.equal(state(root).features[0].blockedFrom, 'PLANNED');
  r = cli(root, 'unblock', 'F01', '--id', 'BLK-010', '--resolution', 'daemon reiniciado');
  assert.equal(r.code, 0, r.out);
  const f = state(root).features[0];
  assert.equal(f.status, 'PLANNED');
  assert.equal(f.blockedFrom, null);
  assert.equal(f.blockers[0].status, 'RESOLVED');
}));

test('validação pendente só é removida com o item em PASS no relatório mais recente', () => withRepo((root) => {
  const s = baseState();
  const rel = writeReport(root, { commit: SHA_A, verdict: 'APROVADA_PARCIALMENTE', results: { '001': 'PASS', '002': 'BLOCKED', '003': 'PASS' }, notes: { '002': 'aguarda F02 integrada (IC)' } });
  Object.assign(s.features[0], {
    status: 'AWAITING_CROSS_FEATURE',
    implementation: { branch: 'feature/F01-alpha', candidateCommit: SHA_A, gatesEvidence: 'ci' },
    evaluation: { latestReport: rel, evaluatedCommit: SHA_A, verdict: 'APROVADA_PARCIALMENTE' },
    integration: { pullRequest: 'https://github.com/example/fixture/pull/1', integratedCommit: SHA_B },
    pendingValidations: [{ item: 'CT-F01-002', description: 'cross-feature', closesAt: 'IC' }],
  });
  writeState(root, s);
  assert.equal(run('validate-state.mjs', ['--root', root, '--no-git']).code, 0);
  let r = cli(root, 'pending-remove', 'F01', '--item', 'CT-F01-002');
  assert.equal(r.code, 1, r.out);
  r = cli(root, 'transition', 'F01', 'COMPLETED');
  assert.equal(r.code, 1, 'não conclui com pendência');
  // Avaliação no checkpoint: o novo relatório aprova o item e encerra a pendência na transição.
  const rel2 = writeReport(root, { n: 2, commit: SHA_B, verdict: 'APROVADA' });
  assert.equal(run('validate-state.mjs', ['--root', root, '--no-git']).code, 1, 'existe relatório mais novo que o apontado');
  r = cli(root, 'transition', 'F01', 'COMPLETED', '--report', rel2);
  assert.equal(r.code, 0, r.out);
  assert.match(r.out, /pendências encerradas pelo relatório: CT-F01-002/);
  const f = state(root).features[0];
  assert.equal(f.status, 'COMPLETED');
  assert.deepEqual(f.pendingValidations, []);
}));
