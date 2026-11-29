#!/usr/bin/env node
// Atualiza o project-state.json do Catraca por transições controladas (Passo 08).
// Altera SÓ a entrada da feature indicada, valida o arquivo inteiro antes de gravar e recusa
// qualquer resultado inconsistente (nesse caso o arquivo fica intacto).
//
// Comandos:
//   show                                      tabela das features e waves derivadas
//   transition <F> <STATUS> [opções]          muda o status da feature
//       --branch <nome>          implementation.branch           (IN_PROGRESS)
//       --candidate <sha>        implementation.candidateCommit  (AWAITING_EVALUATION)
//       --gates-evidence <ref>   execução de ./scripts/gates.sh no candidato (URL da CI ou pasta)
//       --report <caminho>       relatório EVAL-* novo: commit avaliado e veredito são LIDOS do arquivo
//       --pr <url>               integration.pullRequest
//       --integrated <sha>       integration.integratedCommit (merge na main)
//       --reason <texto>         motivo (obrigatório para reabrir COMPLETED)
//   block <F> --id BLK-NNN --category <C> --description <t> --impact <t> --action <t> --owner <O> [--critical]
//   unblock <F> --id BLK-NNN [--resolution <t>]      resolve; volta ao estado anterior se não restar impedimento
//   pending-add <F> --item CT-... --description <t> --closes-at <momento>
//   pending-remove <F> --item CT-...                 só se o relatório mais recente tiver o item em PASS
//   (na transição AWAITING_CROSS_FEATURE → COMPLETED|CHANGES_REQUIRED com --report, as pendências
//    que o novo relatório aprovou são encerradas automaticamente)
//
// Opções globais: --root <dir> (raiz do repositório), --state <arquivo>, --dry-run (não grava).
// Códigos de saída: 0 sucesso · 1 recusado (transição ou estado inválido) · 2 uso incorreto.
// Documentação: docs/development/project-state-guide.md

import { existsSync, readFileSync, renameSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import {
  BLOCKER_CATEGORIES, BLOCKER_OWNERS, STATUSES, TRANSITIONS, STATUS_PT,
  checkReport, deriveWaves, parseContract, parseReport, readJson, repoRoot, validateState,
} from './lib/governance.mjs';

const BOOL_FLAGS = new Set(['--dry-run', '--critical']);
function parseArgs(argv) {
  const pos = [];
  const opt = {};
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a.startsWith('--')) {
      if (BOOL_FLAGS.has(a)) { opt[a.slice(2)] = true; continue; }
      if (i + 1 >= argv.length) usage(`${a} exige um valor`);
      opt[a.slice(2)] = argv[++i];
    } else pos.push(a);
  }
  return { pos, opt };
}
function usage(msg) {
  if (msg) console.error(`[state] ${msg}`);
  console.error('Uso: node scripts/governance/state.mjs <show|transition|block|unblock|pending-add|pending-remove> ... (ver cabeçalho do script)');
  process.exit(2);
}
function refuse(msg) {
  console.error(`[state] RECUSADO ${msg}`);
  console.error('[state] Nenhuma alteração gravada.');
  process.exit(1);
}

const { pos, opt } = parseArgs(process.argv.slice(2));
const cmd = pos[0];
if (!cmd) usage();
const root = resolve(opt.root ?? repoRoot());
const statePath = resolve(opt.state ?? join(root, 'project-state.json'));
if (!existsSync(statePath)) refuse(`arquivo de estado não encontrado: ${statePath}`);
const original = readFileSync(statePath, 'utf8');
const { value: state, error } = readJson(statePath);
if (error) refuse(error);

if (cmd === 'show') {
  for (const f of state.features) console.log(`${f.id.padEnd(4)} ${f.wave.padEnd(3)} ${f.status.padEnd(23)} ${(STATUS_PT[f.status] ?? '').padEnd(36)} ${f.evaluation.latestReport ?? '—'}`);
  console.log('');
  for (const w of deriveWaves(state)) console.log(`${w.wave.padEnd(3)} [${w.features.join(', ')}] ${w.status}`);
  process.exit(0);
}

const featureId = pos[1];
if (!featureId) usage('informe a feature');
const f = state.features.find((x) => x.id === featureId);
if (!f) refuse(`feature desconhecida: ${featureId}`);
const now = new Date().toISOString().replace(/\.\d{3}Z$/, 'Z');
const from = f.status;

function setTransition(to, reason) {
  f.status = to;
  f.lastTransition = { from, to, at: now, reason: reason ?? null };
}

function readReportFacts(path) {
  const abs = join(root, path);
  if (!existsSync(abs)) refuse(`relatório inexistente: ${path}`);
  const text = readFileSync(abs, 'utf8');
  const contractAbs = join(root, f.artifacts.contract);
  const contractItems = existsSync(contractAbs) ? parseContract(readFileSync(contractAbs, 'utf8')) : null;
  const r = checkReport({ reportPath: path, reportText: text, featureId: f.id, contractItems });
  if (r.errors.length) refuse(`relatório incoerente:\n  - ${r.errors.join('\n  - ')}`);
  return r.meta;
}

if (cmd === 'transition') {
  const to = pos[2];
  if (!STATUSES.includes(to)) usage(`status inválido: ${to} (válidos: ${STATUSES.join(', ')})`);
  if (to === 'BLOCKED') refuse('use o comando "block" para bloquear (exige impedimento registrado)');
  if (from === 'BLOCKED') refuse('use o comando "unblock" para sair de BLOCKED');
  if (!TRANSITIONS[from].includes(to)) refuse(`transição ${from} → ${to} não permitida para ${f.id} (permitidas: ${TRANSITIONS[from].join(', ') || 'nenhuma'})`);

  if (opt.branch) f.implementation.branch = opt.branch;
  if (opt.candidate) f.implementation.candidateCommit = opt.candidate;
  if (opt['gates-evidence']) f.implementation.gatesEvidence = opt['gates-evidence'];
  if (opt.pr) f.integration.pullRequest = opt.pr;
  if (opt.integrated) f.integration.integratedCommit = opt.integrated;

  if (to === 'IN_PROGRESS' && from === 'READY' && !opt.branch) refuse('READY → IN_PROGRESS exige --branch (feature/<ID>-<slug>)');
  if (to === 'IN_PROGRESS' && from === 'COMPLETED' && !opt.reason) refuse('reabrir uma feature COMPLETED exige --reason (regressão observada)');
  if (to === 'AWAITING_EVALUATION') {
    if (!opt.candidate) refuse('AWAITING_EVALUATION exige --candidate <sha completo do commit candidato>');
    if (!opt['gates-evidence']) refuse('AWAITING_EVALUATION exige --gates-evidence (./scripts/gates.sh = 0 no candidato)');
    // Nova rodada: o relatório anterior continua apontado até existir um novo.
  }
  if (['CHANGES_REQUIRED', 'AWAITING_INTEGRATION'].includes(to) || (from === 'AWAITING_CROSS_FEATURE' && ['COMPLETED', 'CHANGES_REQUIRED'].includes(to))) {
    if (!opt.report) refuse(`${from} → ${to} exige --report com o relatório NOVO desta avaliação`);
    if (opt.report === f.evaluation.latestReport) refuse('o relatório informado já era o mais recente: cada avaliação gera um arquivo novo');
    const meta = readReportFacts(opt.report);
    f.evaluation.latestReport = opt.report;
    f.evaluation.evaluatedCommit = meta.evaluatedCommit;
    f.evaluation.verdict = meta.verdict;
    if (from === 'IN_EVALUATION' && meta.evaluatedCommit !== f.implementation.candidateCommit) refuse(`o relatório avaliou ${meta.evaluatedCommit}, mas o candidato é ${f.implementation.candidateCommit}`);
    if (from === 'AWAITING_CROSS_FEATURE') {
      // Avaliação no checkpoint: as pendências cujos itens o novo relatório aprovou são encerradas.
      const { items } = parseReport(readFileSync(join(root, opt.report), 'utf8'));
      const passed = new Set(items.filter((it) => it.result === 'PASS').map((it) => it.id));
      const closed = f.pendingValidations.filter((p) => passed.has(p.item)).map((p) => p.item);
      f.pendingValidations = f.pendingValidations.filter((p) => !passed.has(p.item));
      if (closed.length) console.log(`[state] pendências encerradas pelo relatório: ${closed.join(', ')}`);
    }
  } else if (opt.report) {
    refuse(`--report não se aplica à transição ${from} → ${to}`);
  }
  if (to === 'COMPLETED' && f.pendingValidations.length) refuse(`COMPLETED com validações pendentes: ${f.pendingValidations.map((p) => p.item).join(', ')}`);
  setTransition(to, opt.reason);
} else if (cmd === 'block') {
  if (from === 'COMPLETED') refuse('feature COMPLETED não é bloqueada: reabra com "transition <F> IN_PROGRESS --reason"');
  const projectBlocker = opt.id ? state.blockers.find((x) => x.id === opt.id && x.status === 'OPEN' && Array.isArray(x.affects) && x.affects.includes(f.id)) : null;
  if (projectBlocker) {
    // Impedimento já registrado no projeto: só bloqueia a feature, sem duplicar o registro.
    if (from === 'BLOCKED') refuse(`${f.id} já está BLOCKED`);
    f.blockedFrom = from;
    setTransition('BLOCKED', `${projectBlocker.id}: ${projectBlocker.description}`);
  } else {
  for (const k of ['id', 'category', 'description', 'impact', 'action', 'owner']) if (!opt[k]) usage(`block exige --${k}`);
  if (!BLOCKER_CATEGORIES.includes(opt.category)) usage(`categoria inválida (válidas: ${BLOCKER_CATEGORIES.join(', ')})`);
  if (!BLOCKER_OWNERS.includes(opt.owner)) usage(`responsável inválido (válidos: ${BLOCKER_OWNERS.join(', ')})`);
  f.blockers.push({
    id: opt.id, category: opt.category, description: opt.description, impact: opt.impact,
    affects: [f.id], evidence: opt.evidence ? [opt.evidence] : [], attempts: opt.attempts ? [opt.attempts] : [],
    action: opt.action, owner: opt.owner, critical: Boolean(opt.critical), status: 'OPEN',
  });
  if (from !== 'BLOCKED') { f.blockedFrom = from; setTransition('BLOCKED', opt.description); }
  }
} else if (cmd === 'unblock') {
  // Resolve um impedimento da feature ou do projeto (que afete a feature) e, se nenhum outro
  // continuar aberto, devolve a feature ao estado em que estava. Sem --id: só tenta devolver.
  const affecting = (x) => Array.isArray(x.affects) && x.affects.includes(f.id);
  if (opt.id) {
    const b = f.blockers.find((x) => x.id === opt.id) ?? state.blockers.find((x) => x.id === opt.id && affecting(x));
    if (!b) refuse(`${f.id} não tem (nem é afetada por) o impedimento ${opt.id}`);
    if (b.status === 'OPEN') {
      b.status = 'RESOLVED';
      if (opt.resolution) b.resolution = opt.resolution;
    }
  }
  const stillOpen = [...f.blockers, ...state.blockers.filter(affecting)].filter((x) => x.status === 'OPEN');
  if (from === 'BLOCKED') {
    if (stillOpen.length) {
      console.log(`[state] ${f.id} continua BLOCKED: ${stillOpen.map((x) => x.id).join(', ')}`);
    } else {
      const back = f.blockedFrom;
      f.blockedFrom = null;
      setTransition(back, `impedimentos resolvidos${opt.id ? ` (${opt.id})` : ''}`);
    }
  } else if (!opt.id) {
    refuse(`${f.id} não está BLOCKED`);
  }
} else if (cmd === 'pending-add') {
  for (const k of ['item', 'description', 'closes-at']) if (!opt[k]) usage(`pending-add exige --${k}`);
  if (f.pendingValidations.some((p) => p.item === opt.item)) refuse(`${opt.item} já está pendente`);
  f.pendingValidations.push({ item: opt.item, description: opt.description, closesAt: opt['closes-at'] });
} else if (cmd === 'pending-remove') {
  if (!opt.item) usage('pending-remove exige --item');
  const idx = f.pendingValidations.findIndex((p) => p.item === opt.item);
  if (idx < 0) refuse(`${opt.item} não está pendente em ${f.id}`);
  const rp = f.evaluation.latestReport;
  if (!rp || !existsSync(join(root, rp))) refuse('sem relatório mais recente para comprovar o item');
  const { items } = parseReport(readFileSync(join(root, rp), 'utf8'));
  const it = items.find((x) => x.id === opt.item);
  if (!it || it.result !== 'PASS') refuse(`o relatório mais recente (${rp}) não tem ${opt.item} em PASS`);
  f.pendingValidations.splice(idx, 1);
} else {
  usage(`comando desconhecido: ${cmd}`);
}

// Valida o arquivo inteiro com a alteração antes de gravar.
const { errors, warnings } = validateState(state, { root });
warnings.forEach((w) => console.log(`[state] AVISO ${w}`));
if (errors.length) refuse(`o estado resultante é inválido:\n  - ${errors.join('\n  - ')}`);

// Proteção contra sobrescrita: o arquivo não pode ter mudado desde a leitura.
if (readFileSync(statePath, 'utf8') !== original) refuse('project-state.json mudou durante a operação; rode de novo');
if (opt['dry-run']) {
  console.log(`[state] OK (dry-run) ${f.id}: ${from} → ${f.status}`);
  process.exit(0);
}
const tmp = `${statePath}.tmp-${process.pid}`;
writeFileSync(tmp, `${JSON.stringify(state, null, 2)}\n`);
renameSync(tmp, statePath);
console.log(`[state] OK ${f.id}: ${from} → ${f.status}. Commit o project-state.json junto com a evidência correspondente.`);
