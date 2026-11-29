#!/usr/bin/env node
// Comprova (ou refuta) a execução paralela de uma wave a partir dos commits REAIS dos PRs (Passo 08).
//
// Regra do desafio: o primeiro commit de cada PR da wave é anterior ao último commit de cada um
// dos demais PRs. Com F04 e F05: first(F04) < last(F05) e first(F05) < last(F04).
//
// Fontes (uma das duas):
//   --github <dono/repo> --pr F04=<número> --pr F05=<número>   lista de commits dos PRs na API pública do GitHub
//   --range F04=<base>..<branch> --range F05=<base>..<branch>  histórico Git local (antes de abrir os PRs)
// Opções: --date committer|author (padrão: committer) · --json <arquivo> grava a evidência em JSON
//
// O script só LÊ: não cria commits, não altera datas, não chama nada além de git e api.github.com.
// Códigos de saída: 0 paralelismo comprovado · 1 não comprovado · 2 uso incorreto · 3 impedimento (rede, PR ou range inexistente)

import { writeFileSync } from 'node:fs';
import { git, repoRoot } from './lib/governance.mjs';

const args = process.argv.slice(2);
const sources = [];
let mode = null;
let repo = null;
let dateKind = 'committer';
let jsonOut = null;
let root = null;
for (let i = 0; i < args.length; i++) {
  const a = args[i];
  const v = args[i + 1];
  if (a === '--github') { repo = v; i++; }
  else if (a === '--pr' || a === '--range') {
    const kind = a.slice(2);
    if (mode && mode !== kind) usage('use só --pr ou só --range');
    mode = kind;
    const m = /^([A-Za-z0-9]+)=(.+)$/.exec(v ?? '');
    if (!m) usage(`${a} espera <FEATURE>=<valor>`);
    sources.push({ feature: m[1], ref: m[2] });
    i++;
  } else if (a === '--date') { dateKind = v; i++; }
  else if (a === '--json') { jsonOut = v; i++; }
  else if (a === '--root') { root = v; i++; }
  else if (a === '-h' || a === '--help') usage(null, 0);
  else usage(`argumento desconhecido: ${a}`);
}
function usage(msg, code = 2) {
  if (msg) console.error(`[parallelism] ${msg}`);
  console.error('Uso: node scripts/governance/check-parallelism.mjs (--github <dono/repo> --pr F04=<n> --pr F05=<n> | --range F04=<base>..<branch> --range F05=<base>..<branch>) [--date committer|author] [--json <arquivo>]');
  process.exit(code);
}
if (sources.length < 2) usage('informe ao menos dois PRs ou ranges');
if (!['committer', 'author'].includes(dateKind)) usage('--date deve ser committer ou author');
if (mode === 'pr' && !/^[^/\s]+\/[^/\s]+$/.test(repo ?? '')) usage('--pr exige --github <dono/repo>');
root = root ?? repoRoot();

function blocked(msg) {
  console.error(`[parallelism] BLOCKED ${msg}`);
  process.exit(3);
}

async function fromGithub(src) {
  const base = `https://api.github.com/repos/${repo}/pulls/${src.ref}`;
  const headers = { Accept: 'application/vnd.github+json', 'User-Agent': 'catraca-governance-check' };
  let pr;
  try {
    const r = await fetch(base, { headers });
    if (!r.ok) blocked(`PR ${src.ref}: HTTP ${r.status} em ${base}`);
    pr = await r.json();
  } catch (e) { blocked(`PR ${src.ref}: ${e.message}`); }
  const commits = [];
  for (let page = 1; page <= 3; page++) { // a API lista no máximo 250 commits por PR
    let list;
    try {
      const r = await fetch(`${base}/commits?per_page=100&page=${page}`, { headers });
      if (!r.ok) blocked(`commits do PR ${src.ref}: HTTP ${r.status}`);
      list = await r.json();
    } catch (e) { blocked(`commits do PR ${src.ref}: ${e.message}`); }
    for (const c of list) commits.push({ sha: c.sha, date: c.commit[dateKind].date });
    if (list.length < 100) break;
  }
  return {
    feature: src.feature, source: pr.html_url, state: pr.merged_at ? 'merged' : pr.state,
    branch: pr.head?.ref ?? null, mergeCommit: pr.merge_commit_sha ?? null, commits,
  };
}

function fromRange(src) {
  let out;
  try {
    out = git(root, ['log', '--reverse', `--format=%H%x09%${dateKind === 'committer' ? 'cI' : 'aI'}`, src.ref]);
  } catch (e) { blocked(`range ${src.ref}: ${e.message.split('\n')[0]}`); }
  const commits = out.split('\n').filter(Boolean).map((l) => { const [sha, date] = l.split('\t'); return { sha, date }; });
  return { feature: src.feature, source: src.ref, state: 'local', branch: src.ref.split('..')[1] ?? null, mergeCommit: null, commits };
}

const prs = [];
for (const s of sources) prs.push(mode === 'pr' ? await fromGithub(s) : fromRange(s));
for (const p of prs) {
  if (p.commits.length === 0) blocked(`${p.feature}: nenhum commit em ${p.source}`);
  const times = p.commits.map((c) => Date.parse(c.date));
  p.first = p.commits[times.indexOf(Math.min(...times))];
  p.last = p.commits[times.indexOf(Math.max(...times))];
}

const checks = [];
for (const a of prs) for (const b of prs) {
  if (a === b) continue;
  const ok = Date.parse(a.first.date) < Date.parse(b.last.date);
  checks.push({ rule: `first(${a.feature}) < last(${b.feature})`, left: a.first.date, right: b.last.date, ok });
}
const ok = checks.every((c) => c.ok);

console.log(`Data usada: ${dateKind}`);
for (const p of prs) console.log(`${p.feature}: ${p.commits.length} commit(s) · primeiro ${p.first.date} (${p.first.sha.slice(0, 12)}) · último ${p.last.date} (${p.last.sha.slice(0, 12)}) · ${p.source} · ${p.state}`);
for (const c of checks) console.log(`${c.ok ? 'OK  ' : 'FAIL'} ${c.rule}: ${c.left} < ${c.right}`);
if (mode === 'pr' && prs.some((p) => p.state !== 'merged')) console.log('AVISO: nem todos os PRs estão merged; a entrega exige os PRs integrados à main.');

if (jsonOut) {
  writeFileSync(jsonOut, `${JSON.stringify({ checkedAt: new Date().toISOString(), dateKind, mode, repository: repo, prs: prs.map(({ commits, ...rest }) => ({ ...rest, commitCount: commits.length, commits })), checks, parallel: ok }, null, 2)}\n`);
  console.log(`Evidência gravada em ${jsonOut}`);
}
console.log(ok ? '[parallelism] OK execução simultânea comprovada pelas datas dos commits.' : '[parallelism] FAIL as datas dos commits não comprovam execução simultânea.');
process.exit(ok ? 0 : 1);
