#!/usr/bin/env node
// Funções de relatório usadas por scripts/gates.sh (Passo 07). Só lê arquivos produzidos pelas
// ferramentas de teste e grava o resumo da execução: não executa nem decide nenhum gate.
//
// Subcomandos:
//   junit <arquivo-ou-diretório>...        → "tests failures errors skipped" (soma de <testsuite>)
//   coverage-jacoco <jacoco.csv>           → "linhas% branches%" (ou "n/a")
//   coverage-vitest <coverage-summary.json> → "linhas% branches%" (ou "n/a")
//   summary <gates.tsv> <meta.tsv> <saida.json>  → grava o summary.json da execução
//
// Node.js é um dos quatro requisitos do ambiente oficial (Linux/macOS, Docker, Git, Node LTS).

import { existsSync, readFileSync, readdirSync, statSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'

function xmlFiles(paths) {
  const out = []
  for (const p of paths) {
    if (!existsSync(p)) continue
    if (statSync(p).isDirectory()) {
      for (const f of readdirSync(p)) {
        const full = join(p, f)
        if (statSync(full).isDirectory()) out.push(...xmlFiles([full]))
        else if (f.endsWith('.xml')) out.push(full)
      }
    } else out.push(p)
  }
  return out
}

function attr(attrs, name) {
  const m = new RegExp(`\\b${name}="(\\d+)"`).exec(attrs)
  return m ? Number(m[1]) : 0
}

function junit(paths) {
  const total = { tests: 0, failures: 0, errors: 0, skipped: 0 }
  for (const file of xmlFiles(paths)) {
    const xml = readFileSync(file, 'utf8')
    // <testsuite ...> (não <testsuites>): evita contar duas vezes os totais agregados.
    for (const m of xml.matchAll(/<testsuite\s([^>]*)>/g)) {
      total.tests += attr(m[1], 'tests')
      total.failures += attr(m[1], 'failures')
      total.errors += attr(m[1], 'errors')
      total.skipped += attr(m[1], 'skipped')
    }
  }
  return total
}

function pct(covered, missed) {
  const all = covered + missed
  return all === 0 ? 'n/a' : `${((covered * 100) / all).toFixed(1)}%`
}

function coverageJacoco(file) {
  if (!existsSync(file)) return 'n/a n/a'
  const [header, ...rows] = readFileSync(file, 'utf8').trim().split(/\r?\n/)
  const cols = header.split(',')
  const idx = (n) => cols.indexOf(n)
  let lc = 0, lm = 0, bc = 0, bm = 0
  for (const row of rows) {
    const v = row.split(',')
    lc += Number(v[idx('LINE_COVERED')]); lm += Number(v[idx('LINE_MISSED')])
    bc += Number(v[idx('BRANCH_COVERED')]); bm += Number(v[idx('BRANCH_MISSED')])
  }
  return `${pct(lc, lm)} ${pct(bc, bm)}`
}

function coverageVitest(file) {
  if (!existsSync(file)) return 'n/a n/a'
  const t = JSON.parse(readFileSync(file, 'utf8')).total
  const f = (x) => (x && x.total > 0 ? `${Number(x.pct).toFixed(1)}%` : 'n/a')
  return `${f(t.lines)} ${f(t.branches)}`
}

function readTsv(file) {
  return readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean).map((l) => l.split('\t'))
}

function summary(gatesTsv, metaTsv, outFile) {
  const meta = Object.fromEntries(readTsv(metaTsv))
  const gates = readTsv(gatesTsv).map(([id, name, mandatory, status, seconds, evidence, detail, tests]) => {
    const g = { id, name, mandatory: mandatory === 'yes', status, durationSeconds: Number(seconds || 0), evidence: evidence || null, detail: detail || null }
    if (tests) {
      const [t, f, e, s] = tests.split(' ').map(Number)
      g.tests = { total: t, failures: f, errors: e, skipped: s, passed: t - f - e - s }
    }
    return g
  })
  const doc = {
    tool: 'catraca-quality-gates',
    schemaVersion: 1,
    runId: meta.runId,
    profile: meta.profile,
    startedAt: meta.startedAt,
    finishedAt: meta.finishedAt,
    git: { commit: meta.commit, branch: meta.branch, dirty: meta.dirty === 'yes' },
    host: { os: meta.os, docker: meta.docker, compose: meta.compose, node: process.version },
    result: meta.result,
    exitCode: Number(meta.exitCode),
    cleanup: meta.cleanup,
    coverage: { backend: meta.coverageBackend, frontend: meta.coverageFrontend, note: 'informativa; sem limite mínimo (testing-guide.md §18)' },
    gates,
    planned: (meta.planned || '').split('|').filter(Boolean),
    disclaimer: 'Gate aprovado ≠ feature aprovada (avaliação independente) ≠ produto homologado (fluxo oficial na main).',
  }
  writeFileSync(outFile, `${JSON.stringify(doc, null, 2)}\n`)
}

const [cmd, ...args] = process.argv.slice(2)
switch (cmd) {
  case 'junit': {
    const t = junit(args)
    console.log(`${t.tests} ${t.failures} ${t.errors} ${t.skipped}`)
    break
  }
  case 'coverage-jacoco': console.log(coverageJacoco(args[0])); break
  case 'coverage-vitest': console.log(coverageVitest(args[0])); break
  case 'summary': summary(args[0], args[1], args[2]); break
  default:
    console.error(`gates-report: subcomando desconhecido: ${cmd ?? '(nenhum)'}`)
    process.exit(2)
}
