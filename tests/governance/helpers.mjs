// Fixtures isoladas para os testes da governança (Passo 08). Tudo é criado em diretórios
// temporários: nenhum teste toca o project-state.json real nem as pastas reais das features.

import { mkdtempSync, mkdirSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, dirname } from 'node:path';
import { spawnSync, execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

export const REPO = join(dirname(fileURLToPath(import.meta.url)), '..', '..');
export const SCRIPTS = join(REPO, 'scripts', 'governance');

export const SHA_A = 'a'.repeat(40);
export const SHA_B = 'b'.repeat(40);
export const SHA_C = 'c'.repeat(40);

const DIRS = { F01: 'F01-alpha', F02: 'F02-beta', F03: 'F03-gamma' };

const CONTRACT = (id) => `# ${id} — Contrato (fixture)

#### CT-${id}-001 — Primeiro item

#### CT-${id}-002 — Segundo item

#### CT-${id}-003 — Item complementar (Comp)
`;

export function tempDir(prefix = 'catraca-gov-') {
  return mkdtempSync(join(tmpdir(), prefix));
}

export function cleanup(dir) {
  rmSync(dir, { recursive: true, force: true });
}

export function feature(id, wave, extra = {}) {
  const dir = DIRS[id];
  return {
    id, name: `Feature ${id}`, wave, status: 'PLANNED', blockedFrom: null,
    dependsOn: [], validationDependsOn: [],
    artifacts: {
      spec: `docs/features/${dir}/spec.md`, plan: `docs/features/${dir}/plan.md`,
      contract: `docs/features/${dir}/contract.md`, evaluationsDir: `docs/features/${dir}/evaluations`,
    },
    implementation: { branch: null, candidateCommit: null, gatesEvidence: null },
    evaluation: { latestReport: null, evaluatedCommit: null, verdict: null },
    integration: { pullRequest: null, integratedCommit: null },
    pendingValidations: [], blockers: [], lastTransition: null, notes: [],
    ...extra,
  };
}

export function baseState() {
  return {
    schemaVersion: 1, project: 'catraca-fixture', repository: 'https://github.com/example/fixture',
    mainBranch: 'main', currentPhase: 'implementation', waveOrder: ['W1', 'W2', 'W3'],
    features: [
      feature('F01', 'W1'),
      feature('F02', 'W2', { dependsOn: ['F01'] }),
      feature('F03', 'W2', { dependsOn: ['F01'] }),
    ],
    checkpoints: [{ id: 'HML', description: 'fixture', status: 'PLANNED', commit: null, evidence: [] }],
    parallelWave: { wave: 'W2', features: ['F02', 'F03'], baseCommit: null, pullRequests: { F02: null, F03: null }, evidence: null },
    blockers: [],
  };
}

// Cria a árvore mínima de docs/features e grava o estado. Retorna a raiz.
export function makeRepo(state = baseState(), root = tempDir()) {
  for (const dir of Object.values(DIRS)) {
    const d = join(root, 'docs', 'features', dir);
    mkdirSync(d, { recursive: true });
    const id = dir.split('-')[0];
    writeFileSync(join(d, 'spec.md'), `# ${id} spec\n`);
    writeFileSync(join(d, 'plan.md'), `# ${id} plan\n`);
    writeFileSync(join(d, 'contract.md'), CONTRACT(id));
  }
  writeState(root, state);
  return root;
}

export function writeState(root, state) {
  writeFileSync(join(root, 'project-state.json'), typeof state === 'string' ? state : `${JSON.stringify(state, null, 2)}\n`);
}

// Relatório de avaliação no formato do template (front matter + tabela "Resultado por item").
export function reportText({ id = 'F01', n = 1, commit = SHA_A, verdict = 'APROVADA', results = { '001': 'PASS', '002': 'PASS', '003': 'PASS' }, tool = 'Claude Code', model = 'modelo-x', independent = 'yes', notes = {}, labels = {} } = {}) {
  const num = String(n).padStart(3, '0');
  const rows = Object.entries(results).map(([k, r]) => `| CT-${id}-${k}${labels[k] ?? ''} | AC-x | ${r} | evidence/x.txt | ${notes[k] ?? ''} |`).join('\n');
  return `---
evaluationId: EVAL-${id}-${num}
feature: ${id}
previousEvaluation: none
evaluatedAt: 2026-12-01T10:00:00Z
evaluatedCommit: ${commit}
evaluatedBranch: feature/${id}-x
contractVersion: 0.1.0
moment: W1
agentTool: ${tool}
agentModel: ${model}
evaluatorSession: fixture
independentContext: ${independent}
verdict: ${verdict}
---

# EVAL-${id}-${num} — fixture

## 4. Resultado por item

| Item | Critério | Resultado | Evidência | Observação |
|---|---|---|---|---|
${rows}

## 5. Falhas encontradas

| Item | Esperado | Observado | Evidência |
|---|---|---|---|
| CT-${id}-001 | x | y | z |
`;
}

export function writeReport(root, opts = {}) {
  const id = opts.id ?? 'F01';
  const n = String(opts.n ?? 1).padStart(3, '0');
  const rel = `docs/features/${DIRS[id]}/evaluations/EVAL-${id}-${n}-20261201.md`;
  mkdirSync(join(root, dirname(rel)), { recursive: true });
  writeFileSync(join(root, rel), reportText(opts));
  return rel;
}

export function run(script, args, opts = {}) {
  const r = spawnSync(process.execPath, [join(SCRIPTS, script), ...args], { encoding: 'utf8', ...opts });
  return { code: r.status, out: `${r.stdout}${r.stderr}` };
}

const GIT_ENV = {
  ...process.env,
  GIT_AUTHOR_NAME: 'Fixture', GIT_AUTHOR_EMAIL: 'fixture@example.invalid',
  GIT_COMMITTER_NAME: 'Fixture', GIT_COMMITTER_EMAIL: 'fixture@example.invalid',
  GIT_CONFIG_NOSYSTEM: '1',
};

// Git num repositório temporário de teste (nunca no repositório real).
export function gitIn(root, args, env = {}) {
  return execFileSync('git', ['-c', 'commit.gpgsign=false', '-c', 'core.autocrlf=false', ...args], { cwd: root, encoding: 'utf8', env: { ...GIT_ENV, ...env }, stdio: ['ignore', 'pipe', 'pipe'] });
}

export function initGit(root) {
  gitIn(root, ['init', '-q', '-b', 'main']);
  return root;
}

export function commitAll(root, message, env = {}) {
  gitIn(root, ['add', '-A']);
  gitIn(root, ['commit', '-q', '--allow-empty', '-m', message], env);
  return gitIn(root, ['rev-parse', 'HEAD']).trim();
}
