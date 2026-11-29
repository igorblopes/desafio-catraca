// Testes do validador de estado (scripts/governance/validate-state.mjs). Cenários da Etapa 7.40.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { baseState, cleanup, makeRepo, run, writeReport, writeState, REPO, SHA_A, SHA_B } from './helpers.mjs';

function validate(root, extra = []) {
  return run('validate-state.mjs', ['--root', root, '--no-git', ...extra]);
}

// Estado com F01 aprovada e integrada, pronto para receber variações.
function completedF01(root, reportOpts = {}) {
  const s = baseState();
  const rel = writeReport(root, { commit: SHA_A, ...reportOpts });
  Object.assign(s.features[0], {
    status: 'COMPLETED',
    implementation: { branch: 'feature/F01-alpha', candidateCommit: SHA_A, gatesEvidence: 'https://github.com/example/fixture/actions/runs/1' },
    evaluation: { latestReport: rel, evaluatedCommit: SHA_A, verdict: reportOpts.verdict ?? 'APROVADA' },
    integration: { pullRequest: 'https://github.com/example/fixture/pull/1', integratedCommit: SHA_B },
  });
  return s;
}

function scenario(name, build, expectedCode, expectedText) {
  test(name, () => {
    const root = makeRepo();
    try {
      const state = build(root);
      if (state !== undefined) writeState(root, state);
      const r = validate(root);
      assert.equal(r.code, expectedCode, r.out);
      if (expectedText) assert.match(r.out, expectedText);
    } finally {
      cleanup(root);
    }
  });
}

scenario('estado válido com features planejadas e sem relatório é aprovado', () => baseState(), 0, /OK 3 features/);
scenario('JSON inválido é reprovado', () => '{ "schemaVersion": 1,', 1, /JSON inválido/);
scenario('feature duplicada é reprovada', () => { const s = baseState(); s.features.push(structuredClone(s.features[0])); return s; }, 1, /id duplicado/);
scenario('estado desconhecido é reprovado', () => { const s = baseState(); s.features[0].status = 'DONE'; return s; }, 1, /status desconhecido "DONE"/);
scenario('dependência inexistente é reprovada', () => { const s = baseState(); s.features[1].dependsOn = ['F09']; return s; }, 1, /feature inexistente "F09"/);
scenario('autodependência é reprovada', () => { const s = baseState(); s.features[0].dependsOn = ['F01']; return s; }, 1, /própria feature/);
scenario('dependência circular é reprovada', () => { const s = baseState(); s.features[0].validationDependsOn = ['F02']; return s; }, 1, /ciclo de dependências/);
scenario('caminho de relatório inexistente é reprovado', () => {
  const s = baseState();
  Object.assign(s.features[0].evaluation, { latestReport: 'docs/features/F01-alpha/evaluations/EVAL-F01-001-20261201.md', evaluatedCommit: SHA_A, verdict: 'REPROVADA' });
  return s;
}, 1, /arquivo inexistente/);
scenario('feature aprovada (aguardando integração) sem relatório é reprovada', () => {
  const s = baseState();
  Object.assign(s.features[0], { status: 'AWAITING_INTEGRATION', implementation: { branch: 'feature/F01-alpha', candidateCommit: SHA_A, gatesEvidence: 'ci' } });
  return s;
}, 1, /exige evaluation.latestReport/);
scenario('feature concluída com item FAIL é reprovada', (root) => completedF01(root, { results: { '001': 'PASS', '002': 'FAIL', '003': 'PASS' } }), 1, /APROVADA com itens fora de PASS: CT-F01-002=FAIL/);
scenario('feature concluída válida é aprovada', (root) => completedF01(root), 0);
scenario('item complementar em FAIL também reprova (brief: todos os itens)', (root) => completedF01(root, { results: { '001': 'PASS', '002': 'PASS', '003': 'FAIL' } }), 1, /APROVADA com itens fora de PASS: CT-F01-003=FAIL/);
scenario('item complementar anotado "(Comp)" na tabela é reconhecido (CHG-004)', (root) => completedF01(root, { labels: { '003': ' (Comp)' } }), 0);
scenario('item anotado "(Comp)" em FAIL continua reprovando (CHG-004)', (root) => completedF01(root, { labels: { '003': ' (Comp)' }, results: { '001': 'PASS', '002': 'PASS', '003': 'FAIL' } }), 1, /APROVADA com itens fora de PASS: CT-F01-003=FAIL/);
scenario('outra anotação na célula do item não é aceita como o item', (root) => completedF01(root, { labels: { '003': ' (opcional)' } }), 1, /itens do contrato omitidos: CT-F01-003/);
scenario('item complementar omitido é reprovado', (root) => completedF01(root, { results: { '001': 'PASS', '002': 'PASS' } }), 1, /itens do contrato omitidos: CT-F01-003/);
scenario('item obrigatório omitido do relatório é reprovado', (root) => completedF01(root, { results: { '001': 'PASS' } }), 1, /omitidos: CT-F01-002, CT-F01-003/);
scenario('relatório aprovado sem ferramenta e modelo é reprovado', (root) => completedF01(root, { tool: '', model: '' }), 1, /metadados obrigatórios ausentes: agentTool, agentModel/);
scenario('relatório aprovado sem contexto independente é reprovado', (root) => completedF01(root, { independent: 'no' }), 1, /independentContext: yes/);
scenario('veredito do estado diferente do relatório é reprovado', (root) => { const s = completedF01(root); s.features[0].evaluation.verdict = 'APROVADA_PARCIALMENTE'; return s; }, 1, /difere do relatório/);
scenario('commit avaliado diferente do relatório é reprovado', (root) => { const s = completedF01(root); s.features[0].evaluation.evaluatedCommit = SHA_B; return s; }, 1, /evaluatedCommit .* difere do relatório/);
scenario('relatório mais recente substituído por um anterior é reprovado', (root) => {
  const s = completedF01(root);
  writeReport(root, { n: 2, commit: SHA_A, verdict: 'REPROVADA', results: { '001': 'PASS', '002': 'FAIL', '003': 'PASS' } });
  return s;
}, 1, /o mais recente é .*EVAL-F01-002/);
scenario('número de avaliação duplicado é reprovado', (root) => {
  const s = completedF01(root);
  const dir = join(root, 'docs/features/F01-alpha/evaluations');
  writeFileSync(join(dir, 'EVAL-F01-001-20261202.md'), 'x');
  return s;
}, 1, /número de avaliação duplicado 001/);
scenario('relatório de outra feature na pasta é reprovado', (root) => {
  const dir = join(root, 'docs/features/F01-alpha/evaluations');
  mkdirSync(dir, { recursive: true });
  writeFileSync(join(dir, 'EVAL-F02-001-20261201.md'), 'x');
  return baseState();
}, 1, /fora do padrão ou de outra feature/);
scenario('relatório existente sem referência no estado é reprovado', (root) => { writeReport(root, { verdict: 'REPROVADA', results: { '001': 'FAIL', '002': 'PASS' } }); return baseState(); }, 1, /latestReport é null/);
scenario('feature bloqueada sem impedimento é reprovada', () => { const s = baseState(); Object.assign(s.features[0], { status: 'BLOCKED', blockedFrom: 'PLANNED' }); return s; }, 1, /BLOCKED exige ao menos um impedimento OPEN/);
scenario('feature bloqueada por impedimento do projeto é aprovada', () => {
  const s = baseState();
  Object.assign(s.features[0], { status: 'BLOCKED', blockedFrom: 'PLANNED' });
  s.blockers.push({ id: 'BLK-001', category: 'MISSING_SOURCE_DOCUMENT', description: 'd', impact: 'i', affects: ['F01'], evidence: [], attempts: [], action: 'a', owner: 'HUMAN', critical: true, status: 'OPEN' });
  return s;
}, 0);
scenario('feature iniciada sem a dependência integrada é reprovada', () => { const s = baseState(); Object.assign(s.features[1], { status: 'READY' }); return s; }, 1, /exige a dependência F01 integrada/);
scenario('feature iniciada com impedimento crítico aberto é reprovada', () => {
  const s = baseState();
  s.features[0].status = 'READY';
  s.blockers.push({ id: 'BLK-001', category: 'ARCHITECTURE_DECISION_PENDING', description: 'd', impact: 'i', affects: ['F01'], evidence: [], attempts: [], action: 'a', owner: 'HUMAN', critical: true, status: 'OPEN' });
  return s;
}, 1, /impedimento crítico aberto: BLK-001/);
scenario('concluída sem PR integrado é reprovada', (root) => { const s = completedF01(root); s.features[0].integration.pullRequest = null; return s; }, 1, /exige integration.pullRequest/);
scenario('pasta de feature sem entrada no estado é reprovada', () => { const s = baseState(); s.features.pop(); s.parallelWave.features = ['F02', 'F01']; s.parallelWave.wave = 'W2'; return s; }, 1, /feature sem entrada no estado/);

test('modo --final reprova features que não estão concluídas', () => {
  const root = makeRepo();
  try {
    const r = validate(root, ['--final']);
    assert.equal(r.code, 1, r.out);
    assert.match(r.out, /entrega final exige COMPLETED/);
  } finally {
    cleanup(root);
  }
});

test('o validador não altera o arquivo de estado', () => {
  const root = makeRepo();
  try {
    const s = baseState();
    s.features[0].status = 'DONE';
    writeState(root, s);
    const before = JSON.stringify(s, null, 2);
    validate(root);
    assert.equal(readFileSync(join(root, 'project-state.json'), 'utf8').trim(), before);
  } finally {
    cleanup(root);
  }
});

test('o project-state.json real do repositório é válido', () => {
  const r = run('validate-state.mjs', ['--root', REPO], { cwd: REPO });
  assert.equal(r.code, 0, r.out);
});
