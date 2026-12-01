// Passo 22 — auditoria mecânica dos artefatos (passo oficial 18). Somente leitura. Uso: node audit.mjs <clone>
import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'
const R = process.argv[2]
const rd = (p) => fs.readFileSync(path.join(R, p), 'utf8')
const out = []
const say = (s) => { out.push(s); console.log(s) }
const prd = rd('docs/PRD.md')

// 18.1 PRD
const featHeads = [...prd.matchAll(/^## \d+\. (F0\d) — (.+)$/gm)].map((m) => `${m[1]} ${m[2]}`)
say(`18.1 features com seção no PRD (${featHeads.length}): ${featHeads.join(' | ')}`)
for (const [k, re] of [['Provides e Consumes', /^## 21\. Provides e Consumes/m], ['Grafo de dependências', /^## 22\. Grafo de dependências/m], ['Waves', /^## 23\. Waves de implementação/m], ['Wave paralela (W4 F04 ∥ F05)', /W4 \| Canais e entrada \| F04 ∥ F05/], ['Fora de escopo', /^## 8\. Fora de escopo/m], ['Critérios individuais', /^## 25\. Critérios de aceite individuais/m], ['Critérios cross-feature', /^## 26\. Critérios de aceite cross-feature/m]]) say(`18.1 ${k}: ${re.test(prd) ? 'presente' : 'AUSENTE'}`)
const rules = [...new Set([...prd.matchAll(/\bR(0[1-9]|1[0-3])\b/g)].map((m) => 'R' + m[1]))].sort()
say(`18.1 regras R01–R13 citadas no PRD: ${rules.length}/13 (${rules.join(',')})`)
const ac = new Set([...prd.matchAll(/\bAC-F0\d-\d{3}\b/g)].map((m) => m[0]))
const xacDefined = new Set([...prd.matchAll(/^\|\s*(XAC-[A-Z0-9-]+?-\d{3})\s*\|/gm)].map((m) => m[1]))
say(`18.1 AC individuais distintos citados: ${ac.size}; XAC definidos em tabela no PRD: ${xacDefined.size}`)

// 18.2 dependências → XAC
const expand = (s) => {
  const ids = []
  for (const m of s.matchAll(/(XAC-[A-Z0-9]+(?:-[A-Z0-9]+)*?)-(\d{3})(?:\.\.(\d{3}))?/g)) {
    const a = Number(m[2]); const b = m[3] ? Number(m[3]) : a
    for (let i = a; i <= b; i++) ids.push(`${m[1]}-${String(i).padStart(3, '0')}`)
  }
  // "XAC-M-005, 006" → abreviações
  for (const m of s.matchAll(/(XAC-[A-Z0-9-]+?)-(\d{3})((?:,\s*\d{3})+)/g)) for (const n of m[3].match(/\d{3}/g)) ids.push(`${m[1]}-${n}`)
  return [...new Set(ids)]
}
const deps = []
for (const m of prd.matchAll(/^\| (DEP-\d{3}|VAL-\d{3}) \|([^\n]+)$/gm)) deps.push({ id: m[1], xac: expand(m[2]) })
for (const m of prd.matchAll(/(DEP-0(?:1[6-9]|2[0-2])) FND → (F0\d) \((XAC-FND-F0\d-\d{3})\)/g)) deps.push({ id: m[1], xac: [m[3]] })
const contracts = fs.readdirSync(path.join(R, 'docs/features')).filter((d) => /^(FND|F0\d)-/.test(d)).map((d) => ({ d, txt: fs.existsSync(path.join(R, 'docs/features', d, 'contract.md')) ? rd(`docs/features/${d}/contract.md`) : '' }))
let depGaps = 0; let xacNotInContract = 0
for (const dep of deps) {
  const missingDef = dep.xac.filter((x) => !xacDefined.has(x))
  const notInContract = dep.xac.filter((x) => !contracts.some((c) => c.txt.includes(x)))
  if (dep.xac.length === 0 || missingDef.length) depGaps++
  xacNotInContract += notInContract.length
  say(`18.2 ${dep.id}: ${dep.xac.length} XAC [${dep.xac.join(' ')}] · sem definição no PRD: ${missingDef.join(' ') || '—'} · fora de contrato: ${notInContract.join(' ') || '—'}`)
}
say(`18.2 dependências: ${deps.length}; sem XAC correspondente definido: ${depGaps}`)
const allXac = [...xacDefined]
const orphan = allXac.filter((x) => !contracts.some((c) => c.txt.includes(x)))
say(`18.3 XAC definidos no PRD que não aparecem em nenhum contrato: ${orphan.length} ${orphan.join(' ')}`)

// 18.3 por feature
for (const { d, txt } of contracts) {
  const has = (f) => fs.existsSync(path.join(R, 'docs/features', d, f))
  const env = /pr[ée]-requisitos|ambiente/i.test(txt)
  const items = (txt.match(/^\|\s*CT-[A-Z0-9]+-\d{3}/gm) || []).length
  const acMap = new Set((txt.match(/\bAC-(?:F0\d|FND)-\d{3}\b/g) || [])).size
  say(`18.3 ${d}: spec=${has('spec.md')} plan=${has('plan.md')} contract=${has('contract.md')} prereq/ambiente=${env} itensCT=${items} ACmapeados=${acMap}`)
}

// 18.4 / 18.5 relatórios
const state = JSON.parse(rd('project-state.json'))
const reports = execFileSync('git', ['-C', R, 'ls-files', 'docs/features/*/evaluations/EVAL-*.md'], { encoding: 'utf8' }).trim().split('\n')
for (const rp of reports) {
  const t = rd(rp)
  const field = (re) => (t.match(re) || [])[1]?.trim()
  const commit = field(/[Cc]ommit (?:avaliado|candidato)[^|\n]*\|\s*`?([0-9a-f]{7,40})/) || field(/[Cc]ommit avaliado[^0-9a-f]*([0-9a-f]{7,40})/)
  const tool = /Ferramenta/i.test(t); const model = /Modelo/i.test(t)
  const date = field(/\|\s*Data[^|]*\|\s*([^|]+)\|/)
  const pass = (t.match(/\|\s*PASS\s*\|/g) || []).length; const fail = (t.match(/\|\s*FAIL\s*\|/g) || []).length
  const blocked = (t.match(/\|\s*BLOCKED\s*\|/g) || []).length; const notrun = (t.match(/\|\s*NOT_RUN\s*\|/g) || []).length
  const verdict = field(/(APROVADA(?: PARCIALMENTE)?|REPROVADA)/)
  const sep = /contexto|sessão (nova|separada)|subagente|independente/i.test(t)
  const evid = /evid[êe]ncia/i.test(t)
  const log = execFileSync('git', ['-C', R, 'log', '--follow', '--format=%h %ad', '--date=iso', '--', rp], { encoding: 'utf8' }).trim().split('\n')
  say(`18.4 ${rp}: data=${date} commit=${commit} ferramenta=${tool} modelo=${model} PASS=${pass} FAIL=${fail} BLOCKED=${blocked} NOT_RUN=${notrun} veredito=${verdict} separacao=${sep} evidencias=${evid}`)
  say(`18.5 ${rp}: commits no histórico=${log.length} → ${log.join(' ; ')}`)
}
for (const [f, e] of Object.entries(state.features || {})) say(`18.6 estado ${f}: status=${e.status} relatório=${e.latestReport?.path || e.latestEvaluation?.path || JSON.stringify(e.latestReport || e.latestEvaluation || null)}`)
fs.writeFileSync(process.argv[3], out.join('\n') + '\n')
