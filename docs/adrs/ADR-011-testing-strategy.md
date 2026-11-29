# ADR-011 — Estratégia de testes e quality gates

| Campo | Valor |
|---|---|
| Identificador | ADR-011 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-002](ADR-002-technology-stack.md), [ADR-012](ADR-012-local-infrastructure.md) |
| Detalhe (fonte de verdade) | [testing-strategy.md](../architecture/testing-strategy.md) |

## Contexto

A versão anterior não tinha avaliação independente. Os invariantes críticos são de concorrência e só aparecem com banco real e requisições simultâneas. O avaliador tem apenas Docker, Git e Node LTS.

## Problema

Definir níveis de teste, infraestrutura e gates que produzam evidência reproduzível para implementadores e avaliadores.

## Direcionadores

ASR-001, ASR-012, ASR-014.

## Requisitos relacionados

R07, R10..R13; RE-008, RE-010, RE-017, RE-018.

## Alternativas

| Tema | Alternativas | Escolha |
|---|---|---|
| Banco nos testes de garantia | H2/mocks; Testcontainers; serviço `db-test` do Compose | **`db-test`** (sem socket do Docker dentro de containers) |
| Regras de arquitetura | Nenhuma; ArchUnit; Spring Modulith | **ArchUnit** |
| E2E | Cypress; Playwright | **Playwright** em container |
| Prova do fluxo oficial de concorrência | Só teste Java; script HTTP | **Ambos** (Java para depurar, script HTTP como evidência) |

## Decisão

Pirâmide unitário → integração → concorrência/assíncrono → E2E, mais ArchUnit; tudo executado por comandos únicos que rodam em containers, iguais no local e no CI; gates G1–G7.

## Justificativa

Garantias transacionais exigem o mesmo banco; comandos idênticos permitem que o avaliador reproduza a evidência sem confiar no implementador.

## Consequências

- ➕ Evidência confiável; regressões de concorrência detectadas.
- ➖ Gates mais lentos (imagens Maven/Playwright; pagamento lento no modo oficial).

## Riscos

Testes de concorrência intermitentes → barreira de largada, repetição N=20, logs de cada rodada.

## Estratégia de validação

O próprio gate G4 executado pelo avaliador em sessão separada.

## Referências

JUnit 5 User Guide; ArchUnit User Guide; Playwright Docs.

## Condições para revisar

Brief definir gates específicos (OPEN-014).
