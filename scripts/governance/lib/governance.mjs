// Núcleo da governança do Catraca (Passo 08): modelo do project-state.json, leitura dos
// relatórios de avaliação e dos contratos, regras de consistência e transições de estado.
// Sem dependências externas: só Node.js LTS e Git, como o ambiente oficial do avaliador.
// Documentação: docs/development/project-state-guide.md

import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { join, resolve, relative, sep } from 'node:path';
import { execFileSync } from 'node:child_process';

export const SCHEMA_VERSION = 1;

// Estados das features. Mapeamento 1:1 com os estados do PRD §31.1, mais AWAITING_EVALUATION
// (DIV-P08-01): separa "commit candidato registrado" de "avaliador trabalhando".
export const STATUSES = [
  'PLANNED', 'READY', 'IN_PROGRESS', 'AWAITING_EVALUATION', 'IN_EVALUATION', 'CHANGES_REQUIRED',
  'AWAITING_INTEGRATION', 'AWAITING_CROSS_FEATURE', 'COMPLETED', 'BLOCKED',
];

export const STATUS_PT = {
  PLANNED: 'Planejada', READY: 'Pronta', IN_PROGRESS: 'Em implementação',
  AWAITING_EVALUATION: 'Aguardando avaliação', IN_EVALUATION: 'Em avaliação', CHANGES_REQUIRED: 'Reprovada',
  AWAITING_INTEGRATION: 'Aguardando integração', AWAITING_CROSS_FEATURE: 'Aguardando validação cross-feature',
  COMPLETED: 'Concluída', BLOCKED: 'Bloqueada',
};

// Transições permitidas. BLOCKED não aparece como origem: uma feature bloqueada só volta ao
// estado em que estava (blockedFrom), depois que todos os impedimentos dela forem resolvidos.
export const TRANSITIONS = {
  PLANNED: ['READY', 'BLOCKED'],
  READY: ['IN_PROGRESS', 'PLANNED', 'BLOCKED'],
  IN_PROGRESS: ['AWAITING_EVALUATION', 'BLOCKED'],
  AWAITING_EVALUATION: ['IN_EVALUATION', 'IN_PROGRESS', 'BLOCKED'],
  IN_EVALUATION: ['CHANGES_REQUIRED', 'AWAITING_INTEGRATION', 'AWAITING_EVALUATION', 'BLOCKED'],
  CHANGES_REQUIRED: ['IN_PROGRESS', 'BLOCKED'],
  AWAITING_INTEGRATION: ['AWAITING_CROSS_FEATURE', 'COMPLETED', 'AWAITING_EVALUATION', 'IN_PROGRESS', 'BLOCKED'],
  AWAITING_CROSS_FEATURE: ['COMPLETED', 'CHANGES_REQUIRED', 'BLOCKED'],
  COMPLETED: ['IN_PROGRESS'],
  BLOCKED: [],
};

export const VERDICTS = ['APROVADA', 'APROVADA_PARCIALMENTE', 'REPROVADA'];
export const ITEM_RESULTS = ['PASS', 'FAIL', 'BLOCKED', 'NOT_RUN'];
export const BLOCKER_CATEGORIES = [
  'DEPENDENCY_UNAVAILABLE', 'DOCUMENT_INCONSISTENCY', 'INFRASTRUCTURE_FAILURE', 'TEST_FAILURE',
  'EVALUATION_FAILURE', 'INTEGRATION_CONFLICT', 'TOOL_LIMITATION', 'MISSING_AUTHORIZATION',
  'ARCHITECTURE_DECISION_PENDING', 'MISSING_SOURCE_DOCUMENT',
];
export const BLOCKER_OWNERS = ['HUMAN', 'COORDINATOR', 'IMPLEMENTER', 'EVALUATOR', 'INTEGRATOR'];
export const CHECKPOINT_STATUSES = ['PLANNED', 'IN_PROGRESS', 'PASSED', 'FAILED'];

// Agrupamentos usados pelas regras.
const NEEDS_CANDIDATE = ['AWAITING_EVALUATION', 'IN_EVALUATION', 'CHANGES_REQUIRED', 'AWAITING_INTEGRATION', 'AWAITING_CROSS_FEATURE', 'COMPLETED'];
const NEEDS_REPORT = ['CHANGES_REQUIRED', 'AWAITING_INTEGRATION', 'AWAITING_CROSS_FEATURE', 'COMPLETED'];
const NEEDS_INTEGRATION = ['AWAITING_CROSS_FEATURE', 'COMPLETED'];
const ALLOWED_VERDICTS = {
  CHANGES_REQUIRED: ['REPROVADA'],
  AWAITING_INTEGRATION: ['APROVADA', 'APROVADA_PARCIALMENTE'],
  AWAITING_CROSS_FEATURE: ['APROVADA', 'APROVADA_PARCIALMENTE'],
  COMPLETED: ['APROVADA'],
};
// Uma feature "disponível" para as dependentes: integrada à main (PRD §30, features/README §4.3).
export const INTEGRATED = ['AWAITING_CROSS_FEATURE', 'COMPLETED'];
// Estados em que a feature está começando: as dependências e a ordem das waves são conferidas aqui.
const STARTING = ['READY', 'IN_PROGRESS'];

const SHA_RE = /^[0-9a-f]{40}$/;
const PR_RE = /^https:\/\/github\.com\/[^/\s]+\/[^/\s]+\/pull\/\d+$/;
const FEATURE_ID_RE = /^(FND|F\d{2})$/;
const FEATURE_DIR_RE = /^(FND|F\d{2})-[a-z0-9-]+$/;
const WAVE_RE = /^W\d+$/;
const BLOCKER_ID_RE = /^BLK-\d{3}$/;
const ITEM_ID_RE = /^CT-[A-Z0-9]+-\d{3}$/;
export const REPORT_NAME_RE = /^EVAL-(FND|F\d{2})-(\d{3})-(\d{8})\.md$/;

// ---------------------------------------------------------------- utilitários

const toPosix = (p) => p.split(sep).join('/');
const isObj = (v) => v !== null && typeof v === 'object' && !Array.isArray(v);
const nonEmpty = (v) => typeof v === 'string' && v.trim() !== '';

export function readJson(file) {
  const text = readFileSync(file, 'utf8');
  try {
    return { value: JSON.parse(text) };
  } catch (err) {
    return { error: `JSON inválido em ${file}: ${err.message}` };
  }
}

export function git(root, args, opts = {}) {
  return execFileSync('git', ['-c', 'core.quotepath=false', ...args], { cwd: root, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'], maxBuffer: 64 * 1024 * 1024, ...opts });
}

export function gitInfo(root) {
  try {
    const inside = git(root, ['rev-parse', '--is-inside-work-tree']).trim() === 'true';
    if (!inside) return { available: false };
    const shallow = git(root, ['rev-parse', '--is-shallow-repository']).trim() === 'true';
    let head = null;
    try { head = git(root, ['rev-parse', 'HEAD']).trim(); } catch { head = null; }
    return { available: true, shallow, head };
  } catch {
    return { available: false };
  }
}

function commitExists(root, sha) {
  try { git(root, ['cat-file', '-e', `${sha}^{commit}`]); return true; } catch { return false; }
}

function isAncestor(root, sha, head) {
  try { git(root, ['merge-base', '--is-ancestor', sha, head]); return true; } catch { return false; }
}

// ---------------------------------------------------------------- contratos e relatórios

// Itens verificáveis do contrato: cabeçalhos "#### CT-F01-001 — título". "(Comp)" marca item
// complementar (não vem do brief, mas também precisa de PASS); "Retirado" marca item removido.
export function parseContract(text) {
  const items = new Map();
  for (const line of text.split(/\r?\n/)) {
    const m = /^#{2,6}\s+(CT-[A-Z0-9]+-\d{3})\b(.*)$/.exec(line);
    if (!m) continue;
    const rest = m[2];
    if (/retirad[oa]/i.test(rest)) continue;
    items.set(m[1], { id: m[1], complementary: /\(Comp\)/.test(rest) });
  }
  return items;
}

// Relatório: front matter "chave: valor" entre linhas "---" e a tabela da seção
// "Resultado por item" (uma linha por item CT-*).
export function parseReport(text) {
  const lines = text.split(/\r?\n/);
  const meta = {};
  const problems = [];
  if (lines[0] !== '---') {
    problems.push('relatório sem front matter de metadados (linha 1 deve ser "---")');
  } else {
    let i = 1;
    for (; i < lines.length && lines[i] !== '---'; i++) {
      const m = /^([A-Za-z][A-Za-z0-9]*):\s*(.*)$/.exec(lines[i]);
      if (m) meta[m[1]] = m[2].trim();
    }
    if (i >= lines.length) problems.push('front matter sem linha de fechamento "---"');
  }
  const items = [];
  let inResults = false;
  for (const line of lines) {
    if (/^#{1,6}\s/.test(line)) {
      inResults = /Resultado por item/i.test(line);
      continue;
    }
    if (!inResults) continue;
    // A célula do item aceita só o ID, opcionalmente anotado com "(Comp)" (CHG-004).
    const m = /^\|\s*(CT-[A-Z0-9]+-\d{3})(?:\s*\(Comp\))?\s*\|(.*)\|\s*$/.exec(line);
    if (!m) continue;
    const cells = m[2].split('|').map((c) => c.trim());
    const result = cells.find((c) => ITEM_RESULTS.includes(c)) ?? null;
    items.push({ id: m[1], result, note: cells[cells.length - 1] ?? '' });
  }
  return { meta, items, problems };
}

const PLACEHOLDER_RE = /^(|<.*>|-|—|n\/a|tbd|todo|\?)$/i;
const REQUIRED_META = ['evaluationId', 'feature', 'evaluatedAt', 'evaluatedCommit', 'evaluatedBranch', 'contractVersion', 'agentTool', 'agentModel', 'independentContext', 'verdict'];

// Confere um relatório contra o contrato da feature. Retorna erros (impedem aprovação) e
// avisos. Não executa nada: só garante que o que está escrito é coerente.
export function checkReport({ reportPath, reportText, featureId, contractItems }) {
  const errors = [];
  const warnings = [];
  const { meta, items, problems } = parseReport(reportText);
  problems.forEach((p) => errors.push(`${reportPath}: ${p}`));
  const name = reportPath.split('/').pop();
  const nm = REPORT_NAME_RE.exec(name);
  if (!nm) errors.push(`${reportPath}: nome fora do padrão EVAL-<F>-NNN-AAAAMMDD.md`);
  if (nm && nm[1] !== featureId) errors.push(`${reportPath}: o nome indica a feature ${nm[1]}, mas o relatório está em ${featureId}`);
  if (nm && meta.evaluationId && meta.evaluationId !== `EVAL-${nm[1]}-${nm[2]}`) errors.push(`${reportPath}: evaluationId "${meta.evaluationId}" não corresponde ao nome do arquivo`);
  if (meta.feature && meta.feature !== featureId) errors.push(`${reportPath}: feature "${meta.feature}" no relatório, esperado ${featureId}`);

  const verdict = meta.verdict ?? null;
  const approval = verdict === 'APROVADA' || verdict === 'APROVADA_PARCIALMENTE';
  const missingMeta = REQUIRED_META.filter((k) => !nonEmpty(meta[k] ?? '') || PLACEHOLDER_RE.test(meta[k].trim()));
  if (missingMeta.length) {
    const msg = `${reportPath}: metadados obrigatórios ausentes: ${missingMeta.join(', ')}`;
    // Sem metadados o relatório não sustenta aprovação; uma reprovação continua registrada.
    (approval || missingMeta.includes('verdict') ? errors : warnings).push(msg);
  }
  if (verdict !== null && !VERDICTS.includes(verdict)) errors.push(`${reportPath}: veredito desconhecido "${verdict}" (use ${VERDICTS.join(', ')})`);
  if (meta.evaluatedCommit && !SHA_RE.test(meta.evaluatedCommit)) errors.push(`${reportPath}: evaluatedCommit deve ser o hash completo (40 caracteres hexadecimais)`);
  if (meta.evaluatedAt && Number.isNaN(Date.parse(meta.evaluatedAt))) errors.push(`${reportPath}: evaluatedAt não é uma data ISO 8601`);
  if (approval && meta.independentContext !== 'yes') errors.push(`${reportPath}: aprovação exige independentContext: yes (sessão separada do implementador)`);

  const seen = new Set();
  for (const it of items) {
    if (seen.has(it.id)) errors.push(`${reportPath}: item ${it.id} aparece mais de uma vez`);
    seen.add(it.id);
    if (!it.result) errors.push(`${reportPath}: item ${it.id} sem resultado (${ITEM_RESULTS.join(', ')})`);
    if (contractItems && !contractItems.has(it.id)) errors.push(`${reportPath}: item ${it.id} não existe no contrato atual da feature`);
  }
  if (items.length === 0) errors.push(`${reportPath}: nenhuma linha de item na seção "Resultado por item"`);
  const byId = new Map(items.map((it) => [it.id, it]));
  // O brief exige que o relatório mais recente aprove TODOS os itens do contrato, inclusive os
  // marcados (Comp): a distinção não afeta o veredito.
  const required = contractItems ? [...contractItems.values()] : [];
  const missing = required.filter((c) => !byId.has(c.id)).map((c) => c.id);
  if (missing.length) errors.push(`${reportPath}: itens do contrato omitidos: ${missing.join(', ')}`);

  const notPass = items.filter((it) => it.result !== 'PASS');
  if (verdict === 'APROVADA' && notPass.length) {
    errors.push(`${reportPath}: veredito APROVADA com itens fora de PASS: ${notPass.map((i) => `${i.id}=${i.result}`).join(', ')}`);
  }
  if (verdict === 'APROVADA_PARCIALMENTE') {
    const fails = notPass.filter((it) => it.result === 'FAIL');
    if (fails.length) errors.push(`${reportPath}: APROVADA_PARCIALMENTE não admite FAIL: ${fails.map((i) => i.id).join(', ')}`);
    if (notPass.length === 0) errors.push(`${reportPath}: todos os itens estão PASS; o veredito deveria ser APROVADA`);
    const noReason = notPass.filter((it) => !nonEmpty(it.note) || PLACEHOLDER_RE.test(it.note));
    if (noReason.length) errors.push(`${reportPath}: itens pendentes sem motivo na observação: ${noReason.map((i) => i.id).join(', ')}`);
  }
  if (verdict === 'REPROVADA' && items.every((it) => it.result === 'PASS')) {
    errors.push(`${reportPath}: veredito REPROVADA, mas nenhum item está fora de PASS`);
  }
  return { meta, items, errors, warnings };
}

// Relatórios existentes de uma feature, ordenados por número.
export function listReports(root, evaluationsDir, featureId) {
  const abs = join(root, evaluationsDir);
  if (!existsSync(abs) || !statSync(abs).isDirectory()) return { reports: [], strays: [] };
  const reports = [];
  const strays = [];
  for (const name of readdirSync(abs)) {
    if (!name.startsWith('EVAL-')) continue;
    const m = REPORT_NAME_RE.exec(name);
    if (!m || m[1] !== featureId) { strays.push(name); continue; }
    reports.push({ name, path: `${evaluationsDir.replace(/\/$/, '')}/${name}`, number: Number(m[2]) });
  }
  reports.sort((a, b) => a.number - b.number || a.name.localeCompare(b.name));
  return { reports, strays };
}

// ---------------------------------------------------------------- validação do estado

// validateState(state, { root, mode: 'development' | 'final', useGit })
// Retorna { errors, warnings }. Nunca altera o estado nem o disco.
export function validateState(state, { root, mode = 'development', useGit = true } = {}) {
  const errors = [];
  const warnings = [];
  const err = (m) => errors.push(m);
  const warn = (m) => warnings.push(m);
  root = resolve(root ?? '.');

  if (!isObj(state)) return { errors: ['o arquivo de estado deve ser um objeto JSON'], warnings };
  if (state.schemaVersion !== SCHEMA_VERSION) err(`schemaVersion deve ser ${SCHEMA_VERSION}`);
  for (const k of ['project', 'repository', 'mainBranch', 'currentPhase']) if (!nonEmpty(state[k])) err(`campo obrigatório ausente: ${k}`);
  if (!Array.isArray(state.waveOrder) || state.waveOrder.length === 0 || !state.waveOrder.every((w) => WAVE_RE.test(w))) err('waveOrder deve listar as waves (W0, W1, ...)');
  if (!Array.isArray(state.features) || state.features.length === 0) { err('features deve ser uma lista não vazia'); return { errors, warnings }; }
  const waveOrder = Array.isArray(state.waveOrder) ? state.waveOrder : [];

  // Identificadores e campos de cada feature.
  const byId = new Map();
  for (const [i, f] of state.features.entries()) {
    const where = isObj(f) && nonEmpty(f.id) ? f.id : `features[${i}]`;
    if (!isObj(f)) { err(`${where}: deve ser um objeto`); continue; }
    if (!FEATURE_ID_RE.test(f.id ?? '')) err(`${where}: id inválido (use FND ou F01..F99)`);
    if (byId.has(f.id)) err(`${where}: id duplicado`);
    byId.set(f.id, f);
    if (!nonEmpty(f.name)) err(`${where}: name obrigatório`);
    if (!waveOrder.includes(f.wave)) err(`${where}: wave "${f.wave}" não está em waveOrder`);
    if (!STATUSES.includes(f.status)) err(`${where}: status desconhecido "${f.status}" (válidos: ${STATUSES.join(', ')})`);
    for (const k of ['dependsOn', 'validationDependsOn', 'pendingValidations', 'blockers', 'notes']) {
      if (!Array.isArray(f[k])) err(`${where}: ${k} deve ser uma lista`);
    }
    for (const k of ['artifacts', 'implementation', 'evaluation', 'integration']) {
      if (!isObj(f[k])) err(`${where}: ${k} deve ser um objeto`);
    }
  }
  if (errors.length) return { errors, warnings };

  // Pastas de features em docs/features: cada uma precisa de exatamente uma entrada.
  const featuresDir = join(root, 'docs', 'features');
  if (existsSync(featuresDir)) {
    const dirs = readdirSync(featuresDir).filter((d) => FEATURE_DIR_RE.test(d) && statSync(join(featuresDir, d)).isDirectory());
    for (const d of dirs) {
      const id = d.split('-')[0];
      if (!byId.has(id)) err(`docs/features/${d}: feature sem entrada no estado`);
    }
    for (const id of byId.keys()) {
      if (!dirs.some((d) => d.split('-')[0] === id)) err(`${id}: não existe pasta docs/features/${id}-* (feature desconhecida)`);
    }
  } else {
    err('docs/features não encontrado (o validador precisa da raiz do repositório)');
  }

  // Dependências: existência, autorrelação e ciclos.
  for (const f of byId.values()) {
    for (const k of ['dependsOn', 'validationDependsOn']) {
      const seen = new Set();
      for (const d of f[k]) {
        if (d === f.id) err(`${f.id}: ${k} referencia a própria feature`);
        else if (!byId.has(d)) err(`${f.id}: ${k} referencia feature inexistente "${d}"`);
        if (seen.has(d)) err(`${f.id}: ${k} repete "${d}"`);
        seen.add(d);
      }
    }
  }
  const cycle = findCycle(byId);
  if (cycle) err(`ciclo de dependências: ${cycle.join(' → ')}`);

  // Impedimentos (do projeto e das features): ids únicos e campos obrigatórios.
  const blockerIds = new Set();
  const checkBlocker = (b, scope) => {
    const where = `${scope} ${isObj(b) && b.id ? b.id : '(impedimento)'}`;
    if (!isObj(b)) { err(`${where}: deve ser um objeto`); return; }
    if (!BLOCKER_ID_RE.test(b.id ?? '')) err(`${where}: id deve ser BLK-NNN`);
    if (blockerIds.has(b.id)) err(`${where}: id de impedimento duplicado`);
    blockerIds.add(b.id);
    for (const k of ['description', 'impact', 'action']) if (!nonEmpty(b[k])) err(`${where}: ${k} obrigatório`);
    if (!BLOCKER_CATEGORIES.includes(b.category)) err(`${where}: categoria inválida "${b.category}"`);
    if (!BLOCKER_OWNERS.includes(b.owner)) err(`${where}: responsável inválido "${b.owner}"`);
    if (!['OPEN', 'RESOLVED'].includes(b.status)) err(`${where}: status deve ser OPEN ou RESOLVED`);
    for (const k of ['affects', 'evidence', 'attempts']) if (!Array.isArray(b[k])) err(`${where}: ${k} deve ser uma lista`);
    if (typeof b.critical !== 'boolean') err(`${where}: critical deve ser true ou false`);
    if (Array.isArray(b.affects)) for (const a of b.affects) if (!byId.has(a) && !['HML', 'PROJECT'].includes(a)) err(`${where}: affects referencia "${a}", que não é feature (nem HML/PROJECT)`);
  };
  if (!Array.isArray(state.blockers)) err('blockers (do projeto) deve ser uma lista');
  else state.blockers.forEach((b) => checkBlocker(b, 'projeto'));
  for (const f of byId.values()) f.blockers.forEach((b) => checkBlocker(b, f.id));

  const git = useGit ? gitInfo(root) : { available: false };
  if (useGit && git.available && git.shallow) warn('repositório raso (shallow): verificações de commits no histórico não foram feitas');
  const canCheckHistory = git.available && !git.shallow && git.head;

  // Regras por feature.
  for (const f of byId.values()) {
    const id = f.id;
    const a = f.artifacts;
    for (const k of ['spec', 'plan', 'contract']) {
      if (!nonEmpty(a[k])) err(`${id}: artifacts.${k} obrigatório`);
      else if (!existsSync(join(root, a[k]))) err(`${id}: artifacts.${k} aponta para arquivo inexistente: ${a[k]}`);
      else if (!toPosix(a[k]).startsWith(`docs/features/${id}-`)) err(`${id}: artifacts.${k} fora da pasta da feature: ${a[k]}`);
    }
    if (!nonEmpty(a.evaluationsDir) || !toPosix(a.evaluationsDir).startsWith(`docs/features/${id}-`) || !/\/evaluations\/?$/.test(a.evaluationsDir)) {
      err(`${id}: artifacts.evaluationsDir deve ser docs/features/${id}-*/evaluations`);
    }

    const s = f.status;
    const impl = f.implementation;
    const ev = f.evaluation;
    const integ = f.integration;

    // Commit candidato e evidência dos gates.
    if (NEEDS_CANDIDATE.includes(s)) {
      if (!nonEmpty(impl.branch)) err(`${id}: status ${s} exige implementation.branch`);
      if (!SHA_RE.test(impl.candidateCommit ?? '')) err(`${id}: status ${s} exige implementation.candidateCommit (hash completo)`);
      if (!nonEmpty(impl.gatesEvidence)) err(`${id}: status ${s} exige implementation.gatesEvidence (execução de ./scripts/gates.sh no commit candidato)`);
    } else if (impl.candidateCommit !== null && impl.candidateCommit !== undefined && !SHA_RE.test(impl.candidateCommit)) {
      err(`${id}: implementation.candidateCommit deve ser null ou hash completo`);
    }

    // Relatórios existentes e o relatório mais recente.
    let contractItems = null;
    if (nonEmpty(a.contract) && existsSync(join(root, a.contract))) contractItems = parseContract(readFileSync(join(root, a.contract), 'utf8'));
    const { reports, strays } = nonEmpty(a.evaluationsDir) ? listReports(root, a.evaluationsDir, id) : { reports: [], strays: [] };
    strays.forEach((n) => err(`${id}: arquivo de avaliação fora do padrão ou de outra feature: ${a.evaluationsDir}/${n}`));
    const numbers = new Map();
    for (const r of reports) {
      if (numbers.has(r.number)) err(`${id}: número de avaliação duplicado ${String(r.number).padStart(3, '0')} (${numbers.get(r.number)} e ${r.name})`);
      numbers.set(r.number, r.name);
    }
    const newest = reports.length ? reports[reports.length - 1] : null;

    if (ev.latestReport === null || ev.latestReport === undefined) {
      if (newest) err(`${id}: existe relatório (${newest.path}) mas evaluation.latestReport é null`);
      if (ev.evaluatedCommit != null || ev.verdict != null) err(`${id}: evaluatedCommit e verdict devem ser null sem relatório`);
      if (NEEDS_REPORT.includes(s)) err(`${id}: status ${s} exige evaluation.latestReport`);
    } else {
      const rp = toPosix(ev.latestReport);
      if (!existsSync(join(root, rp))) {
        err(`${id}: evaluation.latestReport aponta para arquivo inexistente: ${rp}`);
      } else if (!rp.startsWith(toPosix(a.evaluationsDir).replace(/\/?$/, '/'))) {
        err(`${id}: o relatório ${rp} não pertence à pasta de avaliações da feature`);
      } else {
        if (newest && newest.path !== rp) err(`${id}: latestReport aponta para ${rp}, mas o mais recente é ${newest.path}`);
        const r = checkReport({ reportPath: rp, reportText: readFileSync(join(root, rp), 'utf8'), featureId: id, contractItems });
        // Nos estados que se apoiam no relatório, qualquer incoerência é erro. Antes disso
        // (ex.: correção em andamento com o contrato revisado) vira aviso.
        r.errors.forEach((m) => (NEEDS_REPORT.includes(s) ? err : warn)(m));
        r.warnings.forEach(warn);
        if (r.meta.evaluatedCommit !== ev.evaluatedCommit) err(`${id}: evaluation.evaluatedCommit (${ev.evaluatedCommit}) difere do relatório (${r.meta.evaluatedCommit})`);
        if (r.meta.verdict !== ev.verdict) err(`${id}: evaluation.verdict (${ev.verdict}) difere do relatório (${r.meta.verdict})`);
      }
      if (ALLOWED_VERDICTS[s] && !ALLOWED_VERDICTS[s].includes(ev.verdict)) err(`${id}: status ${s} incompatível com o veredito ${ev.verdict} (permitidos: ${ALLOWED_VERDICTS[s].join(', ')})`);
      if (s === 'AWAITING_INTEGRATION' && ev.evaluatedCommit !== impl.candidateCommit) err(`${id}: o relatório avaliou ${ev.evaluatedCommit}, mas o commit candidato é ${impl.candidateCommit}`);
    }
    if (!NEEDS_REPORT.includes(s) && ev.verdict && !VERDICTS.includes(ev.verdict)) err(`${id}: veredito desconhecido ${ev.verdict}`);

    // Integração.
    if (NEEDS_INTEGRATION.includes(s)) {
      if (!PR_RE.test(integ.pullRequest ?? '')) err(`${id}: status ${s} exige integration.pullRequest (URL do PR no GitHub)`);
      if (!SHA_RE.test(integ.integratedCommit ?? '')) err(`${id}: status ${s} exige integration.integratedCommit (hash completo)`);
    } else {
      // Uma feature reaberta por regressão mantém o registro da integração anterior.
      if (integ.integratedCommit != null && !SHA_RE.test(integ.integratedCommit)) err(`${id}: integration.integratedCommit deve ser null ou hash completo`);
      if (integ.pullRequest != null && !PR_RE.test(integ.pullRequest)) err(`${id}: integration.pullRequest deve ser null ou URL de PR`);
    }

    // Validações pendentes.
    for (const p of f.pendingValidations) {
      if (!isObj(p) || !ITEM_ID_RE.test(p.item ?? '') || !nonEmpty(p.closesAt) || !nonEmpty(p.description)) err(`${id}: pendingValidations precisa de {item: CT-..., description, closesAt}`);
      else if (contractItems && !contractItems.has(p.item)) err(`${id}: validação pendente ${p.item} não existe no contrato`);
    }
    if (s === 'AWAITING_CROSS_FEATURE' && f.pendingValidations.length === 0) err(`${id}: AWAITING_CROSS_FEATURE exige ao menos uma validação pendente`);
    if (s === 'COMPLETED' && f.pendingValidations.length > 0) err(`${id}: COMPLETED não admite validações pendentes`);

    // Impedimentos e bloqueio.
    const open = f.blockers.filter((b) => b.status === 'OPEN');
    const openWithProject = [...open, ...(state.blockers ?? []).filter((b) => b.status === 'OPEN' && Array.isArray(b.affects) && b.affects.includes(id))];
    if (s === 'BLOCKED') {
      if (openWithProject.length === 0) err(`${id}: BLOCKED exige ao menos um impedimento OPEN (da feature ou do projeto, com a feature em affects)`);
      if (!STATUSES.includes(f.blockedFrom) || ['BLOCKED', 'COMPLETED'].includes(f.blockedFrom)) err(`${id}: BLOCKED exige blockedFrom com o estado anterior`);
    } else if (f.blockedFrom != null) {
      err(`${id}: blockedFrom só existe no status BLOCKED`);
    }
    if (s === 'COMPLETED' && open.length) err(`${id}: COMPLETED com impedimento aberto (${open.map((b) => b.id).join(', ')})`);

    // Dependências e ordem das waves ao iniciar.
    if (STARTING.includes(s)) {
      for (const d of f.dependsOn) {
        const dep = byId.get(d);
        if (dep && !INTEGRATED.includes(dep.status)) err(`${id}: status ${s} exige a dependência ${d} integrada (está ${dep.status})`);
      }
      const myWave = waveOrder.indexOf(f.wave);
      for (const other of byId.values()) {
        if (waveOrder.indexOf(other.wave) < myWave && !INTEGRATED.includes(other.status)) {
          err(`${id}: a wave ${f.wave} não pode começar com ${other.id} (${other.wave}) ainda em ${other.status}`);
        }
      }
      const projectOpen = [
        ...(state.blockers ?? []).filter((b) => Array.isArray(b.affects) && b.affects.includes(id)),
        ...f.blockers,
      ].filter((b) => b.status === 'OPEN' && b.critical === true);
      if (projectOpen.length) err(`${id}: status ${s} com impedimento crítico aberto: ${projectOpen.map((b) => b.id).join(', ')}`);
    }

    // Commits conferidos no Git (quando o histórico completo está disponível).
    if (canCheckHistory) {
      if (SHA_RE.test(integ.integratedCommit ?? '')) {
        if (!commitExists(root, integ.integratedCommit)) err(`${id}: integratedCommit ${integ.integratedCommit} não existe no repositório`);
        else if (!isAncestor(root, integ.integratedCommit, git.head)) err(`${id}: integratedCommit ${integ.integratedCommit} não está no histórico do HEAD`);
      }
      for (const k of ['candidateCommit']) {
        const sha = impl[k];
        if (SHA_RE.test(sha ?? '') && !commitExists(root, sha)) warn(`${id}: implementation.${k} ${sha} não foi encontrado localmente (faça fetch da branch)`);
      }
      if (SHA_RE.test(ev.evaluatedCommit ?? '') && !commitExists(root, ev.evaluatedCommit)) warn(`${id}: evaluatedCommit ${ev.evaluatedCommit} não foi encontrado localmente`);
    }

    // Validação final da entrega (só com --final).
    if (mode === 'final' && s !== 'COMPLETED') err(`${id}: entrega final exige COMPLETED (está ${s})`);
  }

  // Checkpoints (partida comum da W4, IC-W4, HML).
  if (!Array.isArray(state.checkpoints)) err('checkpoints deve ser uma lista');
  else {
    const ids = new Set();
    for (const c of state.checkpoints) {
      if (!isObj(c) || !nonEmpty(c.id)) { err('checkpoint sem id'); continue; }
      if (ids.has(c.id)) err(`checkpoint ${c.id} duplicado`);
      ids.add(c.id);
      if (!CHECKPOINT_STATUSES.includes(c.status)) err(`checkpoint ${c.id}: status inválido "${c.status}"`);
      if (c.commit != null && !SHA_RE.test(c.commit)) err(`checkpoint ${c.id}: commit deve ser null ou hash completo`);
      if (!Array.isArray(c.evidence)) err(`checkpoint ${c.id}: evidence deve ser uma lista`);
      if (c.status === 'PASSED' && (!SHA_RE.test(c.commit ?? '') || !Array.isArray(c.evidence) || c.evidence.length === 0)) err(`checkpoint ${c.id}: PASSED exige commit e evidências`);
      if (Array.isArray(c.evidence)) for (const e of c.evidence) if (nonEmpty(e) && !/^https?:\/\//.test(e) && !existsSync(join(root, e))) err(`checkpoint ${c.id}: evidência inexistente ${e}`);
      if (mode === 'final' && c.status !== 'PASSED') err(`checkpoint ${c.id}: entrega final exige PASSED (está ${c.status})`);
    }
  }

  // Wave paralela.
  const pw = state.parallelWave;
  if (!isObj(pw)) err('parallelWave deve ser um objeto');
  else {
    if (!waveOrder.includes(pw.wave)) err(`parallelWave.wave "${pw.wave}" não está em waveOrder`);
    if (!Array.isArray(pw.features) || pw.features.length < 2) err('parallelWave.features precisa de duas ou mais features');
    else for (const fid of pw.features) {
      const f = byId.get(fid);
      if (!f) err(`parallelWave: feature inexistente ${fid}`);
      else if (f.wave !== pw.wave) err(`parallelWave: ${fid} está na wave ${f.wave}, não em ${pw.wave}`);
    }
    if (pw.baseCommit != null && !SHA_RE.test(pw.baseCommit)) err('parallelWave.baseCommit deve ser null ou hash completo');
    if (pw.evidence != null && (!nonEmpty(pw.evidence) || !existsSync(join(root, pw.evidence)))) err(`parallelWave.evidence aponta para arquivo inexistente: ${pw.evidence}`);
    if (mode === 'final' && pw.evidence == null) err('entrega final exige parallelWave.evidence (saída de check-parallelism.mjs sobre os PRs reais)');
  }

  if (mode === 'final') {
    const openProject = (state.blockers ?? []).filter((b) => b.status === 'OPEN');
    if (openProject.length) err(`entrega final com impedimentos do projeto abertos: ${openProject.map((b) => b.id).join(', ')}`);
  }
  return { errors, warnings };
}

function findCycle(byId) {
  const color = new Map();
  const stack = [];
  const visit = (id) => {
    color.set(id, 1);
    stack.push(id);
    const f = byId.get(id);
    for (const d of [...(f.dependsOn ?? []), ...(f.validationDependsOn ?? [])]) {
      if (!byId.has(d) || d === id) continue;
      if (color.get(d) === 1) return [...stack.slice(stack.indexOf(d)), d];
      if (!color.get(d)) { const c = visit(d); if (c) return c; }
    }
    stack.pop();
    color.set(id, 2);
    return null;
  };
  for (const id of byId.keys()) if (!color.get(id)) { const c = visit(id); if (c) return c; }
  return null;
}

// ---------------------------------------------------------------- waves derivadas

// O estado de uma wave é derivado das features (não é gravado, para não divergir).
export function deriveWaves(state) {
  const out = [];
  for (const w of state.waveOrder ?? []) {
    const fs = (state.features ?? []).filter((f) => f.wave === w);
    if (!fs.length) continue;
    const st = fs.map((f) => f.status);
    let derived;
    if (st.includes('BLOCKED')) derived = 'BLOQUEADA';
    else if (st.every((s) => s === 'COMPLETED')) derived = 'CONCLUÍDA';
    else if (st.every((s) => s === 'PLANNED')) derived = 'PLANEJADA';
    else if (st.every((s) => s === 'READY' || s === 'PLANNED') && st.includes('READY')) derived = st.every((s) => s === 'READY') ? 'APTA A INICIAR' : 'PARCIALMENTE APTA';
    else if (st.some((s) => ['IN_PROGRESS', 'CHANGES_REQUIRED', 'READY'].includes(s))) derived = 'EM EXECUÇÃO';
    else if (st.some((s) => ['AWAITING_EVALUATION', 'IN_EVALUATION'].includes(s))) derived = 'AGUARDANDO AVALIAÇÕES';
    else if (st.some((s) => s === 'AWAITING_INTEGRATION')) derived = 'AGUARDANDO INTEGRAÇÃO';
    else derived = 'AGUARDANDO VALIDAÇÃO CROSS-FEATURE';
    out.push({ wave: w, features: fs.map((f) => f.id), status: derived });
  }
  return out;
}

export function repoRoot(start = process.cwd()) {
  try { return git(start, ['rev-parse', '--show-toplevel']).trim(); } catch { return resolve(start); }
}

export const _internal = { toPosix, relative, SHA_RE, PR_RE };
