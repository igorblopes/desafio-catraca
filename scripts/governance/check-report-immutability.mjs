#!/usr/bin/env node
// Verifica a imutabilidade dos relatórios formais de avaliação do Catraca (Passo 08).
//
// Protegidos: docs/features/<feature>/evaluations/EVAL-*.md e docs/features/<feature>/evaluations/evidence/**
// Regra: cada arquivo é criado em exatamente um commit e nunca mais muda (nem é removido ou renomeado).
//
// O que é verificado, em TODO o histórico alcançável pelo HEAD (não só o diff final do PR):
//   1. nenhum commit modifica (M), remove (D) ou troca o tipo (T) de um arquivo protegido;
//      renomeações aparecem como D + A (--no-renames) e são reprovadas;
//   2. nenhum arquivo protegido é adicionado mais de uma vez (remoção + recriação);
//   3. o conteúdo no HEAD é idêntico ao do commit de criação (pega alterações feitas em merges);
//   4. a árvore de trabalho não tem alteração nem remoção pendente de arquivo já commitado.
// Criar relatórios novos é sempre permitido.
//
// Uso:  node scripts/governance/check-report-immutability.mjs [--root <dir>]
// Códigos de saída: 0 íntegro · 1 violação · 2 uso incorreto · 3 impedimento (sem Git ou clone raso)
// Limites: docs/development/agent-governance.md §19.

import { resolve } from 'node:path';
import { git, repoRoot } from './lib/governance.mjs';

const args = process.argv.slice(2);
let root = null;
for (let i = 0; i < args.length; i++) {
  if (args[i] === '--root' && args[i + 1]) root = args[++i];
  else if (args[i] === '-h' || args[i] === '--help') { console.log('Uso: node scripts/governance/check-report-immutability.mjs [--root <dir>]'); process.exit(0); }
  else { console.error(`Argumento desconhecido: ${args[i]}`); process.exit(2); }
}
root = resolve(root ?? repoRoot());

const PROTECTED = /^docs\/features\/[^/]+\/evaluations\/(EVAL-[^/]+\.md|evidence\/.+)$/;
const PATHSPEC = [':(glob)docs/features/*/evaluations/EVAL-*.md', ':(glob)docs/features/*/evaluations/evidence/**'];

function blocked(msg) {
  console.error(`[immutability] BLOCKED ${msg}`);
  process.exit(3);
}

let inside = false;
let shallow = false;
try {
  inside = git(root, ['rev-parse', '--is-inside-work-tree']).trim() === 'true';
  shallow = git(root, ['rev-parse', '--is-shallow-repository']).trim() === 'true';
} catch {
  inside = false;
}
if (!inside) blocked(`Git indisponível ou ${root} não é um repositório Git`);
if (shallow) blocked('clone raso (shallow): o histórico completo é necessário. Na CI use actions/checkout com fetch-depth: 0; localmente: git fetch --unshallow');
let head = null;
try {
  head = git(root, ['rev-parse', '--verify', '-q', 'HEAD']).trim();
} catch {
  head = null; // repositório ainda sem commits: nada a verificar no histórico
}

const violations = [];
const created = new Map(); // caminho -> commit de criação
let checked = 0;

if (head) {
  const out = git(root, ['log', '--reverse', '--no-renames', '--format=%x1e%H', '--name-status', 'HEAD', '--', ...PATHSPEC]);
  for (const block of out.split('\x1e').filter((b) => b.trim())) {
    const lines = block.split('\n').map((l) => l.replace(/\r$/, '')).filter(Boolean);
    const commit = lines.shift();
    for (const line of lines) {
      const [status, ...rest] = line.split('\t');
      const path = rest[rest.length - 1];
      if (!PROTECTED.test(path)) continue;
      const code = status[0];
      if (code === 'A') {
        if (created.has(path)) violations.push(`${path}: recriado em ${commit.slice(0, 12)} depois de removido (criação original em ${created.get(path).slice(0, 12)})`);
        else created.set(path, commit);
      } else if (code === 'M') violations.push(`${path}: modificado em ${commit.slice(0, 12)}`);
      else if (code === 'D') violations.push(`${path}: removido ou renomeado em ${commit.slice(0, 12)}`);
      else if (code === 'T') violations.push(`${path}: tipo alterado em ${commit.slice(0, 12)}`);
      else violations.push(`${path}: alteração "${status}" em ${commit.slice(0, 12)}`);
    }
  }

  // Conteúdo no HEAD = conteúdo da criação (inclui alterações introduzidas por commits de merge).
  const inHead = new Set(git(root, ['ls-tree', '-r', '--name-only', 'HEAD', '--', 'docs/features']).split('\n').filter((p) => PROTECTED.test(p)));
  for (const [path, commit] of created) {
    if (!inHead.has(path)) {
      if (!violations.some((v) => v.startsWith(`${path}:`))) violations.push(`${path}: criado em ${commit.slice(0, 12)} e ausente no HEAD`);
      continue;
    }
    checked++;
    const original = git(root, ['rev-parse', `${commit}:${path}`]).trim();
    const current = git(root, ['rev-parse', `HEAD:${path}`]).trim();
    if (original !== current) violations.push(`${path}: conteúdo no HEAD difere do commit de criação ${commit.slice(0, 12)}`);
  }
  for (const path of inHead) if (!created.has(path)) violations.push(`${path}: presente no HEAD sem commit de criação identificável`);

  // Árvore de trabalho e índice: nada já commitado pode estar alterado ou removido.
  const local = git(root, ['diff', '--no-renames', '--name-status', 'HEAD', '--', ...PATHSPEC]);
  for (const line of local.split('\n').filter(Boolean)) {
    const [status, path] = line.split('\t');
    if (PROTECTED.test(path) && created.has(path) && status !== 'A') violations.push(`${path}: alteração local não commitada (${status}) em relatório já commitado`);
  }
}

if (violations.length) {
  for (const v of violations) console.error(`[immutability] FAIL ${v}`);
  console.error(`[immutability] ${violations.length} violação(ões). Relatórios commitados não podem ser editados, removidos ou renomeados: registre uma nova avaliação (novo EVAL-<F>-NNN).`);
  process.exit(1);
}
console.log(`[immutability] OK ${checked} arquivo(s) protegido(s) íntegro(s) no histórico de ${head ? head.slice(0, 12) : '(sem commits)'}.`);
