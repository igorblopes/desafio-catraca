# Catraca — Registro de decisões arquiteturais (ADRs)

> Índice das decisões do Passo 02. Todas estão **Accepted** desde 2026-11-29, por decisão do mantenedor ([CHG-001](../changes/CHG-001-accept-adrs.md)). O brief original continua indisponível: se ele contrariar uma decisão, a mudança é um ADR novo que a substitui. Ponto de entrada da arquitetura: [architecture.md](../architecture.md).

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

## Índice

| ADR | Decisão | Status | Depende de |
|---|---|---|---|
| [ADR-001](ADR-001-architecture-style.md) | Monólito modular com hexagonal leve | Accepted | — |
| [ADR-002](ADR-002-technology-stack.md) | Java + Spring Boot, JDBC explícito, PostgreSQL, Flyway, React + TS + Vite, Nginx, Playwright, Docker Compose | Accepted | 001 |
| [ADR-003](ADR-003-data-persistence.md) | 5 tabelas, ocupação e indicadores derivados, preço histórico no ingresso | Accepted | 002 |
| [ADR-004](ADR-004-concurrency-control.md) | Lock pessimista na linha do evento, `READ COMMITTED`, ordem fixa de locks | Accepted | 003 |
| [ADR-005](ADR-005-async-payments.md) | Fila `payment_jobs` no banco + worker `@Scheduled` com `SKIP LOCKED` | Accepted | 003, 004 |
| [ADR-006](ADR-006-state-machine.md) | Transições centralizadas em `TicketLifecycle` com UPDATE condicional | Accepted | 004 |
| [ADR-007](ADR-007-event-cancellation.md) | Cancelamento e transição dos ingressos numa única transação | Accepted | 004, 006 |
| [ADR-008](ADR-008-security.md) | Sessão + CSRF para pessoas, API Key para parceiros, dono no `WHERE`, 404 para recurso alheio | Accepted | 002 |
| [ADR-009](ADR-009-module-integration.md) | APIs por módulo, portas para inverter dependências, fundação compartilhada | Accepted | 001 |
| [ADR-010](ADR-010-dashboard-consistency.md) | Indicadores calculados por uma única consulta | Accepted | 003, 007 |
| [ADR-011](ADR-011-testing-strategy.md) | Testes contra PostgreSQL real em containers, ArchUnit, Playwright, gates G1–G7 | Accepted | 002, 012 |
| [ADR-012](ADR-012-local-infrastructure.md) | Compose com projeto por worktree, gates efêmeros sem portas, comandos `npm` | Accepted | 002 |

## Dependências entre decisões

```mermaid
flowchart LR
    A1["ADR-001 estilo"]:::infra --> A2["ADR-002 stack"]:::infra
    A1 --> A9["ADR-009 módulos"]:::proc
    A2 --> A3["ADR-003 dados"]:::dados
    A2 --> A8["ADR-008 segurança"]:::entrada
    A2 --> A12["ADR-012 infra"]:::infra
    A3 --> A4["ADR-004 concorrência"]:::risco
    A4 --> A5["ADR-005 pagamentos"]:::msg
    A4 --> A6["ADR-006 estados"]:::proc
    A6 --> A7["ADR-007 cancelamento"]:::proc
    A3 --> A10["ADR-010 painel"]:::dados
    A7 --> A10
    A12 --> A11["ADR-011 testes"]:::infra

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
```

## Convenções

- Status: `Proposed`, `Accepted`, `Superseded`, `Rejected`. Uma decisão só passa a `Accepted` após revisão humana.
- ADR aceito não é reescrito: mudança de decisão gera ADR novo que o substitui, com links nos dois sentidos.
- Detalhes técnicos moram nos documentos de [architecture/](../architecture/); o ADR registra a decisão e aponta para eles.
