import fs from 'node:fs'
const root = process.argv[2]
const prd = fs.readFileSync(`${root}/docs/PRD.md`, 'utf8').split('\n')
const rows = prd.filter((l) => /^\|\s*(AC|XAC)-[A-Z0-9-]+\d{3}\s*\|/.test(l))
const id = (l) => l.split('|')[1].trim()
const ac = rows.filter((l) => id(l).startsWith('AC-')), xac = rows.filter((l) => id(l).startsWith('XAC-'))
console.log(`linhas de critério: AC=${ac.length} XAC=${xac.length}`)
const rules = {}
for (let i = 1; i <= 13; i++) { const r = `R${String(i).padStart(2, '0')}`; rules[r] = rows.filter((l) => new RegExp(`\\b${r}\\b`).test(l)).map(id) }
for (const [r, a] of Object.entries(rules)) console.log(`${r}: ${a.length} critério(s) ${a.slice(0, 4).join(', ')}`)
// DEPs
const depRows = prd.filter((l) => /^\|\s*DEP-\d{3}\s*\|/.test(l))
const deps = [...new Set(depRows.map(id))]
const noX = deps.filter((d) => !xac.some((l) => l.includes(d)))
console.log(`DEP declaradas: ${deps.length}; sem XAC: ${noX.join(', ') || 'nenhuma'}`)
// contracts
const feats = fs.readdirSync(`${root}/docs/features`).filter((d) => fs.existsSync(`${root}/docs/features/${d}/contract.md`) && !d.startsWith('HML'))
const contracts = Object.fromEntries(feats.map((f) => [f, fs.readFileSync(`${root}/docs/features/${f}/contract.md`, 'utf8')]))
const all = Object.values(contracts).join('\n')
const expand = (txt) => { const s = new Set(); for (const m of txt.matchAll(/\b((?:X?AC)-[A-Z0-9-]+?-)(\d{3})(?:\s*(?:\.\.|–|-|a)\s*(?:\1)?(\d{3}))?\b/g)) { const a = +m[2], b = m[3] ? +m[3] : a; for (let i = a; i <= b && i - a < 200; i++) s.add(m[1] + String(i).padStart(3, '0')) } return s }
const allSet = expand(all)
const xMissing = xac.map(id).filter((x) => !allSet.has(x))
console.log(`XAC sem contrato: ${xMissing.length ? xMissing.join(', ') : 'nenhum'}`)
let acMiss = []
for (const l of ac) { const a = id(l); const f = a.split('-')[1]; const folder = feats.find((d) => d.startsWith(f + '-')); if (!folder) { acMiss.push(a + '(sem pasta)'); continue } if (!expand(contracts[folder]).has(a)) acMiss.push(a) }
console.log(`AC de feature sem item no próprio contrato: ${acMiss.length ? acMiss.join(', ') : 'nenhum'}`)
console.log(`features com contrato: ${feats.join(', ')}`)
