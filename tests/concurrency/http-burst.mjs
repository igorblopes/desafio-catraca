#!/usr/bin/env node
// Rajada de requisições HTTP simultâneas, com contagem por status e coleta das respostas.
// Utilitário dos testes de concorrência (Passo 07; docs/development/testing-guide.md §12).
//
// Reproduz o comando oficial do fluxo do avaliador sem depender de curl/xargs:
//   seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w "%{http_code}\n" -X POST ... | sort | uniq -c
// e acrescenta o que o comando oficial não mostra: corpo de cada resposta (ex.: código
// sold_out nos 409), erros de rede, tempo de cada requisição e verificação automática.
//
// Uso:
//   node tests/concurrency/http-burst.mjs --url <URL> [--count 30] [--method POST]
//        [--header "Nome: valor"]... [--body '<json com {i}>'] [--timeout-ms 30000]
//        [--expect 202=5,409=25] [--output resultado.json] [--label rodada-1]
//
//   {i} no corpo é trocado pelo índice da requisição (1..N), como o {} do xargs.
//
// Saída: uma linha "<quantidade> <status>" por status (igual a sort | uniq -c) e, com
// --output, um JSON com cada resposta. Números de cartão (13 a 19 dígitos) e o valor de
// cabeçalhos de credencial (X-Api-Key, Authorization, Cookie) são mascarados nas evidências.
//
// Código de saída: 0 = todas as requisições receberam resposta HTTP (e bateram com --expect,
// se informado); 1 = erro de rede, timeout ou divergência do --expect; 2 = uso incorreto.

import { writeFileSync } from 'node:fs'

const SENSITIVE_HEADERS = new Set(['x-api-key', 'authorization', 'cookie'])

function usage(message) {
  if (message) console.error(`http-burst: ${message}`)
  console.error('Uso: node tests/concurrency/http-burst.mjs --url <URL> [--count N] [--method M] [--header "K: V"] [--body JSON] [--timeout-ms MS] [--expect 202=5,409=25] [--output arquivo.json] [--label nome]')
  process.exit(2)
}

function parseArgs(argv) {
  const opts = { count: 30, method: 'GET', headers: {}, body: undefined, timeoutMs: 30_000, expect: undefined, output: undefined, label: undefined }
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i]
    const next = () => {
      if (i + 1 >= argv.length) usage(`falta o valor de ${arg}`)
      return argv[++i]
    }
    switch (arg) {
      case '--url': opts.url = next(); break
      case '--count': opts.count = Number(next()); break
      case '--method': opts.method = next().toUpperCase(); break
      case '--header': {
        const h = next()
        const idx = h.indexOf(':')
        if (idx < 1) usage(`cabeçalho inválido: ${h}`)
        opts.headers[h.slice(0, idx).trim()] = h.slice(idx + 1).trim()
        break
      }
      case '--body': opts.body = next(); break
      case '--timeout-ms': opts.timeoutMs = Number(next()); break
      case '--expect': opts.expect = next(); break
      case '--output': opts.output = next(); break
      case '--label': opts.label = next(); break
      case '-h': case '--help': usage()
      default: usage(`argumento desconhecido: ${arg}`)
    }
  }
  if (!opts.url) usage('--url é obrigatório')
  try { new URL(opts.url) } catch { usage(`URL inválida: ${opts.url}`) }
  if (!Number.isInteger(opts.count) || opts.count < 1 || opts.count > 1000) usage('--count deve ser um inteiro entre 1 e 1000')
  if (!Number.isInteger(opts.timeoutMs) || opts.timeoutMs < 1) usage('--timeout-ms deve ser um inteiro positivo')
  if (opts.expect !== undefined) {
    const parsed = {}
    for (const part of opts.expect.split(',')) {
      const m = /^\s*(\d{3}|ERR)\s*=\s*(\d+)\s*$/.exec(part)
      if (!m) usage(`--expect inválido: ${part} (use 202=5,409=25)`)
      parsed[m[1]] = Number(m[2])
    }
    opts.expect = parsed
  }
  return opts
}

export function maskSecrets(text) {
  return String(text).replace(/\b\d{13,19}\b/g, (d) => `${'*'.repeat(d.length - 4)}${d.slice(-4)}`)
}

function maskedHeaders(headers) {
  return Object.fromEntries(Object.entries(headers).map(([k, v]) => [k, SENSITIVE_HEADERS.has(k.toLowerCase()) ? '***' : v]))
}

async function fire(opts, index, gate) {
  await gate // barreira de largada: nenhuma requisição sai antes de todas estarem prontas
  const started = performance.now()
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), opts.timeoutMs)
  try {
    const res = await fetch(opts.url, {
      method: opts.method,
      headers: opts.headers,
      body: opts.body === undefined ? undefined : opts.body.replaceAll('{i}', String(index)),
      signal: controller.signal,
    })
    const text = await res.text()
    return { index, status: res.status, ms: Math.round(performance.now() - started), body: maskSecrets(text.slice(0, 2000)) }
  } catch (e) {
    const reason = controller.signal.aborted ? `timeout após ${opts.timeoutMs} ms` : `${e.name}: ${e.cause?.code ?? e.message}`
    return { index, status: 'ERR', ms: Math.round(performance.now() - started), error: reason }
  } finally {
    clearTimeout(timer)
  }
}

async function main() {
  const opts = parseArgs(process.argv.slice(2))
  let release
  const gate = new Promise((resolve) => { release = resolve })
  const pending = Array.from({ length: opts.count }, (_, k) => fire(opts, k + 1, gate))
  const startedAt = new Date()
  release()
  const results = await Promise.all(pending)

  const counts = {}
  for (const r of results) counts[r.status] = (counts[r.status] ?? 0) + 1
  for (const status of Object.keys(counts).sort()) console.log(`${String(counts[status]).padStart(7)} ${status}`)

  const problems = []
  if (counts.ERR) problems.push(`${counts.ERR} requisição(ões) sem resposta HTTP`)
  if (opts.expect) {
    const statuses = new Set([...Object.keys(opts.expect), ...Object.keys(counts)])
    for (const s of statuses) {
      if ((opts.expect[s] ?? 0) !== (counts[s] ?? 0)) problems.push(`status ${s}: esperado ${opts.expect[s] ?? 0}, obtido ${counts[s] ?? 0}`)
    }
  }

  if (opts.output) {
    const report = {
      tool: 'http-burst',
      label: opts.label ?? null,
      startedAt: startedAt.toISOString(),
      request: { method: opts.method, url: opts.url, count: opts.count, headers: maskedHeaders(opts.headers), bodyTemplate: opts.body === undefined ? null : maskSecrets(opts.body), timeoutMs: opts.timeoutMs },
      expected: opts.expect ?? null,
      counts,
      result: problems.length === 0 ? 'PASS' : 'FAIL',
      problems,
      responses: results,
    }
    writeFileSync(opts.output, `${JSON.stringify(report, null, 2)}\n`)
  }
  if (problems.length) {
    for (const p of problems) console.error(`http-burst: FALHA: ${p}`)
    process.exit(1)
  }
}

main().catch((e) => {
  console.error(`http-burst: erro inesperado: ${e.stack ?? e}`)
  process.exit(1)
})
