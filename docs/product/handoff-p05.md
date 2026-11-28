# Catraca — Handoff para o Passo 05 (inicialização do repositório e estrutura do projeto)

> Destinado ao agente do Passo 05. Autossuficiente: tudo o que ele precisa está nos documentos do repositório listados aqui. **Não antecipe a implementação**: o Passo 05 cria a estrutura; as funcionalidades e mecanismos da fundação são implementados na W0 (FND), seguindo [FND/plan.md](../features/FND-foundation/plan.md).

> [!WARNING]
> Antes de começar: (1) verificar se o brief chegou (`docs/brief.md`); se sim, reconciliar requirements, arquitetura, PRD e specs antes de qualquer código. (2) Os ADRs estão `Proposed`: registrar a decisão humana (aceitar ou "assumir para seguir") pelo menos para ADR-002 (stack) e ADR-012 (infraestrutura), que o Passo 05 materializa.

## 1. Resumo do produto

Venda de ingressos para pequenos eventos por vitrine web e API de parceiros, pagamento assíncrono por gateway simulado, check-in de uso único, cancelamento irreversível com estornos e painel de indicadores ([PRD §2–§3](../PRD.md#2-resumo-executivo)).

## 2. Stack e arquitetura (propostas, ADRs `Proposed`)

| Tema | Proposta | Fonte |
|---|---|---|
| Estilo | Monólito modular, hexagonal leve | ADR-001 |
| Backend | Java 21/25 LTS + Spring Boot, `JdbcClient`, Flyway | ADR-002 |
| Banco | PostgreSQL 17 | ADR-002, ADR-003 |
| Frontend | React + TypeScript + Vite + React Router; Nginx (estático + proxy `/api`) | ADR-002 |
| Testes | JUnit 5, AssertJ, ArchUnit, Spring Boot Test contra PostgreSQL real, Playwright | ADR-011 |
| Infra | Docker Compose v2; scripts `npm`; projeto Compose por worktree | ADR-012 |

Versões não verificadas (PEND-STACK-01): o Passo 05 verifica e registra.

## 3. Features, waves e módulos

| Wave | Feature | Módulos backend | Pasta frontend |
|---|---|---|---|
| W0 | ⬜ FND | `shared`, `events.api`, `tickets.api`/primitivas, `identity.api`, `config` | `src/shared/{api,routing}` |
| W1 | 🟩 F01 | `identity` | `src/features/auth` |
| W2 | 🟩 F02 | `events` | `src/features/{storefront,organizer-events}` |
| W3 | 🟩 F03 | `tickets`, `payments` | `src/features/tickets` (+ formulário em `storefront`) |
| W4 | 🟦 F04 ∥ 🟦 F05 | `partnerapi` ∥ `checkin` | — ∥ `src/features/checkin` |
| W5 | 🟩 F06 | `cancellation` | `src/features/cancellation` |
| W6 | 🟩 F07 | `dashboard` | `src/features/dashboard` |
| — | 🟧 IC-W4, HML | — | — |

## 4. Estrutura esperada do código (proposta)

```text
/
├── backend/                       # Maven; pacote raiz br.com.catraca (a confirmar)
│   ├── src/main/java/br/com/catraca/<modulo>/{api,api/spi,application,domain,persistence,web}
│   ├── src/main/resources/db/migration/   # V1_0NN (FND), V2_* (F02) ... V7_*
│   └── src/test/java/...                  # inclui architecture/ArchitectureTest
├── frontend/                      # Vite; src/features/<feature>, src/shared
├── scripts/                       # gates, seed, eval (concorrência oficial em F04)
├── reports/                       # saída dos gates (não versionada, salvo evidências copiadas)
├── docker-compose.yml             # db, api, web; perfil test: db-test, backend-tests, e2e
├── package.json                   # scripts up, down, down:clean, gates, seed, logs, db:sql
├── .env.example                   # só valores de desenvolvimento
├── AGENTS.md
├── README.md
└── docs/                          # já existe (Passos 01–04)
```

## 5. Artefatos e convenções disponíveis

| Item | Onde |
|---|---|
| Specs, planos e contratos | [docs/features/](../features/README.md) (FND, F01–F07, HML) |
| Regras comuns de avaliação, rotas, comandos, gestão de alterações | [features/README.md](../features/README.md) |
| Procedimentos compartilhados de teste | [shared-test-procedures.md](../features/shared-test-procedures.md) |
| Templates | [docs/templates/](../templates/): spec, plano, contrato, relatório de avaliação, handoff, estado |
| Rastreabilidade | [contract-traceability.md](contract-traceability.md) |
| Identificadores | RXX, RF, RNF, RE, INV, ADR, CAP, DEP, VAL, AC, XAC, AC-FND, AC-ENG (anteriores); TASK, CP, CT, TS, PROC, EVAL, DIV-P04, DEC-P04 (novos) |

## 6. Contratos compartilhados e restrições arquiteturais

- Interfaces da [FND spec §19](../features/FND-foundation/spec.md#19-interfaces-de-integração) e de [F03 spec §19](../features/F03-purchases/spec.md#19-interfaces-de-integração); congeladas no fim de W3 (tag `wave-3-done`).
- Contrato fixo da API de parceiros: [F04 spec §20](../features/F04-partner-api/spec.md#20-contratos-http).
- Lock na linha do evento, `READ COMMITTED`, ordem `events → tickets`, `lock_timeout` 5 s; `TicketLifecycle` única escrita de `tickets`; job de pagamento na transação da compra; cancelamento numa transação; painel por consulta única; dono no `WHERE`; tempos oficiais do gateway por padrão.
- `SecurityConfig` por prefixo de rota, fechado na FND.

## 7. Estratégia de testes e harness planejado

Gates G1 build, G2 unit + ArchUnit, G3 integração, G4 concorrência e assíncrono, G5 E2E, G6 ambiente (clone limpo), G7 higiene. Comandos **[PLANEJADO]**: `npm run up`, `down`, `down:clean`, `gates`, `seed`, `logs`, `db:sql`; `eval:concurrency` em F04. O avaliador tem só Linux/macOS, Docker, Git e Node LTS.

## 8. Seed, infraestrutura e isolamento

- Seed idempotente: mecanismo na FND (`SeedContributor`); contas na F01: Organizador A, Organizador B, Participante (e-mails propostos `organizador.a@catraca.test`, `organizador.b@catraca.test`, `participante@catraca.test`; senha em `CATRACA_SEED_PASSWORD`) e uma chave de parceiro (`CATRACA_SEED_PARTNER_KEY`). Eventos de exemplo: nenhum (OPEN-P-14).
- Compose: `db` sem porta publicada; `web` em `${CATRACA_HTTP_PORT:-8080}`; sem `container_name`; volumes prefixados pelo projeto.
- Isolamento: nome do projeto derivado da pasta; gates em projeto efêmero sem portas e com `tmpfs`; dois worktrees rodam gates ao mesmo tempo.

## 9. Avaliação independente

Sessão nova por avaliação; relatórios em `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<data>.md`, imutáveis; evidências em `evaluations/evidence/`; estado em `docs/project-state.md`; handoff por feature em `docs/features/<pasta>/handoff.md` ([README §5–§6](../features/README.md#5-protocolo-do-avaliador-independente)).

## 10. O que preparar na fundação para não bloquear as waves

| Mecanismo | Por que tem de existir antes | Quem implementa |
|---|---|---|
| Esquema completo com `buyer_email`, `checked_in`, `payment_jobs`, `partner_credentials` | Evita migrations em W4 (wave paralela) | FND (TASK-FND-003) |
| `EventLocks`, `OccupancyQuery`, `TicketLifecycle` com **todas** as transições, `TicketQueries` | Quebra F02↔F03; F05 e F06 não escrevem `tickets` por conta própria | FND |
| `SecurityConfig` por prefixo (`/api/partner/**`, `/api/organizer/**`, `/api/me/**`, `/api/public/**`, `/api/auth/**`) | Features não editam o arquivo | FND |
| Registro de rotas do frontend (uma linha por feature) e registro de ações da página de gestão | F05, F06, F07 estendem sem editar arquivos de F02 | FND (rotas), F02 (ações) |
| Gates G1–G7 com relatórios e projeto efêmero | Avaliação reproduzível desde W0 | FND |
| Configuração do gateway com padrão oficial | AC-F03-011 | FND (propriedades), F03 (uso) |
| `AGENTS.md`, `docs/project-state.md`, `.env.example` | Governança desde a primeira wave | FND |

O Passo 05 cria a **estrutura** (pastas, builds vazios, Compose mínimo, `package.json` com scripts esqueleto, README e `AGENTS.md` iniciais). A implementação desses mecanismos é da W0.

## 11. Riscos, pendências e decisões que precisam de revisão

| Tipo | Itens |
|---|---|
| Riscos | PRISK-01..13 (PRD §33); SRISK-01..05 ([specification-review §7](specification-review.md#7-riscos-identificados-neste-passo)) |
| Pendências | OPEN-P-01 (brief), 02 (ADRs), 03, 04 (`startsAt`), 06, 07, 10..15 |
| Decisões para revisão humana | ADR-001..012; DEC-05 (`buyer_email` na FND); DEC-08 (merge sem squash); DIV-P04-05..07 (esquema, código, migrations); DIV-P04-11, 12 (rotas internas, tela da alternativa); DEC-P04-01..08 |
