#!/usr/bin/env node
// Valida o project-state.json do Catraca contra as regras de governança (Passo 08).
//
// Uso:  node scripts/governance/validate-state.mjs [--state <arquivo>] [--root <dir>] [--final] [--no-git] [--summary]
//   --final    validação de entrega: todas as features COMPLETED, checkpoints PASSED, evidência de paralelismo
//   --no-git   não consulta o histórico Git (só regras do arquivo e do disco)
//   --summary  imprime a tabela de features e o estado derivado das waves
//
// Nunca altera arquivos. Códigos de saída: 0 válido · 1 inconsistências · 2 uso incorreto.
// Documentação: docs/development/project-state-guide.md

import { existsSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { readJson, validateState, deriveWaves, repoRoot, STATUS_PT } from './lib/governance.mjs';

const args = process.argv.slice(2);
let root = null;
let statePath = null;
let mode = 'development';
let useGit = true;
let summary = false;
for (let i = 0; i < args.length; i++) {
  const a = args[i];
  if (a === '--root') root = args[++i];
  else if (a === '--state') statePath = args[++i];
  else if (a === '--final') mode = 'final';
  else if (a === '--no-git') useGit = false;
  else if (a === '--summary') summary = true;
  else if (a === '-h' || a === '--help') { console.log('Uso: node scripts/governance/validate-state.mjs [--state <arquivo>] [--root <dir>] [--final] [--no-git] [--summary]'); process.exit(0); }
  else { console.error(`Argumento desconhecido: ${a}`); process.exit(2); }
}
if ((args.includes('--root') && !root) || (args.includes('--state') && !statePath)) { console.error('--root e --state exigem um valor'); process.exit(2); }
root = resolve(root ?? repoRoot());
statePath = resolve(statePath ?? join(root, 'project-state.json'));

if (!existsSync(statePath)) {
  console.error(`[state] FAIL arquivo de estado não encontrado: ${statePath}`);
  process.exit(1);
}
const { value: state, error } = readJson(statePath);
if (error) {
  console.error(`[state] FAIL ${error}`);
  process.exit(1);
}

const { errors, warnings } = validateState(state, { root, mode, useGit });

if (summary || errors.length === 0) {
  console.log(`Estado: ${statePath} (modo ${mode === 'final' ? 'entrega final' : 'desenvolvimento'})`);
  if (summary) {
    console.log('\nFeature | Wave | Status | Relatório mais recente | Veredito | Impedimentos abertos');
    for (const f of state.features ?? []) {
      const open = [...(f.blockers ?? []), ...(state.blockers ?? []).filter((b) => (b.affects ?? []).includes(f.id))]
        .filter((b) => b.status === 'OPEN').map((b) => b.id);
      console.log(`${f.id} | ${f.wave} | ${f.status} (${STATUS_PT[f.status] ?? '?'}) | ${f.evaluation?.latestReport ?? '—'} | ${f.evaluation?.verdict ?? '—'} | ${open.join(', ') || '—'}`);
    }
    console.log('\nWaves (derivadas das features):');
    for (const w of deriveWaves(state)) console.log(`${w.wave} [${w.features.join(', ')}]: ${w.status}`);
    const projectOpen = (state.blockers ?? []).filter((b) => b.status === 'OPEN');
    if (projectOpen.length) console.log(`\nImpedimentos do projeto abertos: ${projectOpen.map((b) => `${b.id}${b.critical ? ' (crítico)' : ''}`).join(', ')}`);
  }
}
for (const w of warnings) console.log(`[state] AVISO ${w}`);
for (const e of errors) console.error(`[state] FAIL ${e}`);
if (errors.length) {
  console.error(`[state] ${errors.length} inconsistência(s). Nenhum arquivo foi alterado.`);
  process.exit(1);
}
console.log(`[state] OK ${(state.features ?? []).length} features válidas${warnings.length ? `, ${warnings.length} aviso(s)` : ''}.`);
