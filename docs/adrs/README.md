# Catraca — Registro de decisões arquiteturais (ADRs)

> Índice das decisões do Passo 02. Todas estão **Accepted** desde 2026-11-29, por decisão do mantenedor ([CHG-001](../changes/CHG-001-accept-adrs.md)). Ponto de entrada da arquitetura planejada: [architecture.md](../architecture.md); arquitetura **implementada e verificada**: [as-built.md](../architecture/as-built.md).

> [!NOTE]
> **Atualização do Passo 19 (2026-11-30, consolidação documental).** O brief está em [docs/brief.md](../brief.md) desde 2026-11-29 (a frase "o brief original continua indisponível" desta página era da época do Passo 02). Os ADRs **não foram reescritos**: as colunas "Implementação" e "Evidência" abaixo foram acrescentadas a partir do código da `main` @ `9158041` e dos relatórios commitados. Nenhum ADR foi substituído; nenhum está `Proposed`, `Superseded` ou `Rejected`. Se uma decisão mudar, a mudança é um ADR novo que substitui o anterior (links nos dois sentidos), nunca uma edição deste.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

## Índice

| ADR | Decisão | Status | Implementação relacionada (verificada no Passo 19) | Evidência | Substituição |
|---|---|---|---|---|---|
| [ADR-001](ADR-001-architecture-style.md) | Monólito modular com hexagonal leve | Accepted | Um processo Spring Boot, 8 módulos + `shared` com `api/application/domain/persistence/web` ([as-built §3](../architecture/as-built.md#3-estilo-arquitetural)) | GATE-05 (35 regras ArchUnit) | — |
| [ADR-002](ADR-002-technology-stack.md) | Java + Spring Boot, JDBC explícito, PostgreSQL, Flyway, React + TS + Vite, Nginx, Playwright, Docker Compose | Accepted | Java 21, Boot 4.1.3, PostgreSQL 17.12, Flyway 12.4.0, React 19.3.1, Vite 8.4.0, Nginx 1.30.6, Playwright 1.65.1 ([as-built §4](../architecture/as-built.md#4-stack-efetivamente-utilizada)) | `pom.xml`, `package.json`, Dockerfiles | — |
| [ADR-003](ADR-003-data-persistence.md) | 5 tabelas, ocupação e indicadores derivados, preço histórico no ingresso | Accepted | `V1_001__base_schema.sql` (única migration; nenhuma feature criou outra) ([as-built §7](../architecture/as-built.md#7-persistência)) | `SchemaConstraintsIT` | — |
| [ADR-004](ADR-004-concurrency-control.md) | Lock pessimista na linha do evento, `READ COMMITTED`, ordem fixa de locks | Accepted | `JdbcEventLocks`, `TicketPurchaseService` (T-01), `lock_timeout` 5 s ([as-built §10](../architecture/as-built.md#10-garantia-de-r07-sob-concorrência)) | `PurchaseConcurrencyIT`, `PartnerApiConcurrencyIT` (GATE-16); XFV-001 §13 (5 × 202 / 25 × 409) | — |
| [ADR-005](ADR-005-async-payments.md) | Fila `payment_jobs` no banco + worker `@Scheduled` com `SKIP LOCKED` | Accepted | `SimulatedCardPolicy` (o ADR chama o adaptador de `SimulatedGateway`), `JobPaymentScheduler`, `PaymentWorker`, `PaymentResultProcessor` ([as-built §12](../architecture/as-built.md#12-fluxo-de-compra-e-gateway-simulado)) | `PaymentAsyncIT`, GATE-17 (tempos oficiais) | — |
| [ADR-006](ADR-006-state-machine.md) | Transições centralizadas em `TicketLifecycle` com UPDATE condicional | Accepted | `TicketLifecycleService` + `TicketWriteRepository` (`where status = :from`) ([as-built §8](../architecture/as-built.md#8-máquinas-de-estados)) | `TicketLifecycleIT`, ArchUnit "única escrita" | — |
| [ADR-007](ADR-007-event-cancellation.md) | Cancelamento e transição dos ingressos numa única transação | Accepted | `TransactionalEventCancellationService` + `cancelAllForEvent` ([as-built §13](../architecture/as-built.md#13-cancelamento-e-respostas-tardias-f06)) | `CancellationConcurrencyIT`, `CancellationHttpIT`; EVAL-F06-001 | — |
| [ADR-008](ADR-008-security.md) | Sessão + CSRF para pessoas, API Key para parceiros, dono no `WHERE`, 404 para recurso alheio | Accepted | `SecurityConfiguration` (duas cadeias), `PartnerKeyFilter`, `lockOwned*` ([as-built §16](../architecture/as-built.md#16-segurança)) | `SecurityPrefixIT`, `RoleMatrixIT`, `PartnerKeyIT`; XFV-001 §16 | — |
| [ADR-009](ADR-009-module-integration.md) | APIs por módulo, portas para inverter dependências, fundação compartilhada | Accepted | Imports só de `api`/`api.spi`; portas de pagamento em `tickets.api.spi` ([as-built §18](../architecture/as-built.md#18-provides-e-consumes-interfaces-reais)) | GATE-05 | — |
| [ADR-010](ADR-010-dashboard-consistency.md) | Indicadores calculados por uma única consulta | Accepted | `JdbcDashboardMetrics` (SQL igual ao do ADR), transação `readOnly` ([as-built §15](../architecture/as-built.md#15-painel-de-indicadores-f07)) | `DashboardMetricsIT`, `DashboardConcurrencyIT`; EVAL-F07-001 (O-1) | — |
| [ADR-011](ADR-011-testing-strategy.md) | Testes contra PostgreSQL real em containers, ArchUnit, Playwright, gates G1–G7 | Accepted | `scripts/gates.sh` com GATE-01..17 (GATE-16/17 acrescentados em `9432069`, na W3) ([as-built §20](../architecture/as-built.md#20-quality-gates)) | execuções em `artifacts/quality-gates/` e relatórios | — |
| [ADR-012](ADR-012-local-infrastructure.md) | Compose com projeto por worktree, gates efêmeros sem portas, comandos `npm` | Accepted | `docker-compose*.yml`, `scripts/lib/common.sh` (`catraca-<CATRACA_ENV>`) ([as-built §5.4](../architecture/as-built.md#54-implantação-local)) | GATE-11, `tests/infrastructure/isolation.sh` | — |

**Decisões ainda propostas ou não implementadas:** nenhuma. **Decisões fora de ADR** (registradas em handoffs e CHG, sem ADR próprio por serem de menor alcance): faixa rápida do gateway 2–4 s (HO-F03-001, BRF-02), `greatest(…, 0)` nas vagas do painel (HO-F07-001, O-1), seções da página de gestão registradas em `App.tsx` (HO-F05-001). A cobertura dos temas arquiteturais está em [documentation-consolidation.md §5](../validation/documentation-consolidation.md#5-decisões-consolidadas).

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
