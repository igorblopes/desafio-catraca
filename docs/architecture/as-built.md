# Catraca — Arquitetura implementada (as-built)

> Retrato **verificado** do sistema que existe na `main`: componentes, módulos, persistência, protocolos de consistência, gateway simulado, segurança, contratos, testes e infraestrutura local. Produzido no **Passo 19 (consolidação documental)** a partir do código, das configurações executáveis e das evidências commitadas. A arquitetura **planejada** continua em [architecture.md](../architecture.md) e nos documentos desta pasta (registro histórico do Passo 02); as decisões, nos [ADRs](../adrs/README.md). Onde planejado e implementado diferem, a diferença está na [§24](#24-reconciliação-planejado--implementado) e no [relatório de consolidação](../validation/documentation-consolidation.md).

> **Legenda de cores:** 🟦 Entrada (UI, HTTP) · 🟩 Domínio e serviços · 🟧 Processamento assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

> [!IMPORTANT]
> **O que este documento afirma e com que força.** "Implementado" = existe no código da baseline abaixo (arquivo citado). "Verificado" = há teste automatizado nos gates ou evidência de avaliação independente vinculada a commit. Comportamento apenas declarado em spec não aparece aqui como fato. Este documento **não** é avaliação independente nem homologação.

## 1. Identificação

| Campo | Valor |
|---|---|
| Baseline do código | `main` @ `9158041d0a7b` (merge do PR #33). Código de produção idêntico ao de `a8c3c0fd8812` (PR #31), validado na [XFV-001](../validation/cross-feature/evaluation-001.md): os commits posteriores alteram só `project-state.json` e documentação |
| Features presentes | FND, F01–F07 ([project-state.json](../../project-state.json)) |
| Produzido em | 2026-11-30, Passo 19 (sessão de consolidação documental; não implementou nem avaliou features) |
| Fontes | `backend/src/main/**`, `backend/src/main/resources/{application.yml,application-test.yml,db/migration/V1_001__base_schema.sql}`, `docker-compose*.yml`, `backend/Dockerfile`, `frontend/{Dockerfile,nginx.conf,package.json}`, `tests/e2e/Dockerfile`, `scripts/**`, `.github/workflows/ci.yml`, relatórios `EVAL-*` e XFV-001 |

## 2. Objetivo e atores

O Catraca vende ingressos de eventos pequenos com uma garantia central: **as vagas ocupadas nunca passam da lotação**, inclusive com compras simultâneas pela vitrine e pela API, e o que uma feature produz chega correto às outras (check-in, cancelamento, painel).

| Ator | Como entra | O que faz no produto |
|---|---|---|
| Visitante | navegador, sem sessão | vê a vitrine (`/`) e o detalhe de evento publicado |
| Participante | cadastro próprio (`/register`) e sessão | compra 1 ingresso por vez, vê "Meus ingressos" |
| Organizador | contas da seed (sem cadastro) e sessão | cria, edita, publica, cancela eventos próprios; check-in e painel na página de gestão |
| Parceiro | sistema externo, cabeçalho `X-Api-Key` | lista eventos à venda, compra, consulta ingresso de qualquer canal |
| Gateway de pagamento | **simulado dentro do backend** (nenhum sistema externo existe) | decide aprovação/recusa e atraso pelo final do cartão |

## 3. Estilo arquitetural

**Monólito modular** em um único processo Spring Boot, com um único PostgreSQL ([ADR-001](../adrs/ADR-001-architecture-style.md)). Os oito módulos de negócio são **pacotes Java do mesmo processo**, não serviços independentes: compartilham a JVM, o pool de conexões e as transações do banco. A integridade (R07, R10, R11) depende de transações ACID locais, por isso não há fila externa, cache ou segundo banco. O "worker" de pagamentos é um agendador (`@Scheduled`) **dentro do mesmo processo** da API.

Cada módulo segue um hexagonal leve: `api/` (único pacote visível a outros módulos; `api.spi` para portas invertidas), `application/`, `domain/`, `persistence/` (único lugar com SQL), `web/`. As fronteiras são verificadas por 35 testes ArchUnit no GATE-05 ([ADR-009](../adrs/ADR-009-module-integration.md)).

## 4. Stack efetivamente utilizada

Versões lidas dos manifests, lockfiles e Dockerfiles da baseline (não da internet).

| Camada | Tecnologia | Versão real | Fonte | Finalidade |
|---|---|---|---|---|
| Runtime backend | Java (Eclipse Temurin) | JDK `21.0.13_9-jdk-noble` (build), JRE `21.0.13_9-jre-alpine` (execução) | `backend/Dockerfile`, `pom.xml` (`java.version` 21) | Processo único da API e do worker |
| Framework | Spring Boot (webmvc, jdbc, flyway, security, actuator) | 4.1.3 (parent) · Spring Framework 7.0.11 · Spring Security 7.1.3 | `backend/pom.xml` (versões gerenciadas pelo parent) | HTTP, transações, segurança, agendamento |
| Acesso a dados | Spring JDBC (`JdbcClient`), SQL explícito | via Boot 4.1.3 | `*/persistence/*.java` | Locks e UPDATE condicional visíveis no código (sem JPA) |
| Migrations | Flyway (+ `flyway-database-postgresql`) | 12.4.0 | `pom.xml`, `db/migration/V1_001__base_schema.sql` | Esquema versionado aplicado na subida |
| Banco | PostgreSQL | `postgres:17.12-alpine` · driver JDBC 42.7.14 | `docker-compose.yml`, `pom.xml` | Fonte única da verdade |
| Build backend | Maven Wrapper | wrapper 3.3.4, Maven 3.9.16 | `.mvn/wrapper/maven-wrapper.properties` | Build dentro do container |
| Frontend | React · React Router · TypeScript · Vite | 19.3.1 · 8.5.3 · 7.0.2 · 8.4.0 | `frontend/package.json` (versões exatas + lockfile) | SPA |
| Lint/teste frontend | oxlint · Vitest · Testing Library · jsdom | 1.94.0 · 5.1.2 · react 16.3.3 · 31.0.1 | `frontend/package.json` | GATE-07..10 |
| Build frontend | Node.js | `node:24.22.3-bookworm-slim` | `frontend/Dockerfile` | Build da SPA em container |
| Servidor web | Nginx (sem root) | `nginxinc/nginx-unprivileged:1.30.6-alpine` | `frontend/Dockerfile`, `nginx.conf` | SPA + proxy same-origin `/api` |
| Testes backend | JUnit Jupiter + AssertJ (Boot), ArchUnit, JaCoCo | JUnit Jupiter 6.0.3 (gerenciado pelo Boot), ArchUnit 1.5.1, JaCoCo 0.8.16 | `pom.xml` | GATE-04/05/06/16 |
| E2E | Playwright | `@playwright/test` 1.65.1, imagem `mcr.microsoft.com/playwright:v1.65.1-noble` | `tests/e2e/` | GATE-13 |
| Análise de shell | ShellCheck | `koalaman/shellcheck-alpine:v0.11.0` | `scripts/gates.sh` | GATE-02 |
| Contêineres | Docker + Compose v2 | Compose v2+ | `docker-compose*.yml` | Ambiente local e gates |
| CI | GitHub Actions | `ubuntu-24.04`, Node 24 | `.github/workflows/ci.yml` | Roda `./scripts/gates.sh` em PR, push e manual |
| Harness/governança | Bash + Node.js (sem dependências npm na raiz) | Node ≥ 24 (`package.json` `engines`) | `scripts/`, `scripts/governance/` | Comandos e validação do estado |

**Restrição do brief.** No host do avaliador bastam **Docker, Git, Node.js LTS e Bash** (Linux/macOS; Windows via WSL 2). Java, Maven, PostgreSQL, Nginx e navegadores rodam em containers. O único uso de Java no host é opcional (`cd backend && ./mvnw test`, seção "Desenvolvimento sem Docker" do guia operacional) e não é pré-requisito. Conformidade verificada nos Dockerfiles e scripts; nenhum script do harness invoca `java`/`mvn`/`psql` no host.

**Por que a stack serve ao MVP.** Transações locais e locks de linha do PostgreSQL resolvem R07/R10/R11 sem infraestrutura adicional; SQL explícito deixa o protocolo de lock auditável; um processo e um banco tornam a subida por um comando simples e reproduzível; tudo em containers atende à máquina mínima do avaliador.

## 5. Diagramas C4

> Diagramas de **implementação**: todo elemento abaixo existe na baseline. Formato `flowchart` (o `C4Context` do Mermaid renderiza mal no GitHub), como em [diagrams.md](diagrams.md).

### 5.1 Contexto (C4 nível 1)

```mermaid
flowchart TB
    V["Visitante"]:::ext
    P["Participante"]:::ext
    O["Organizador A / B (seed)"]:::ext
    PA["Parceiro (X-Api-Key)"]:::ext
    C["Sistema Catraca<br/>vitrine, compra, check-in,<br/>cancelamento, painel, API de parceiros"]:::dom
    V -- "HTTP, navegador" --> C
    P -- "HTTP, navegador (sessão)" --> C
    O -- "HTTP, navegador (sessão)" --> C
    PA -- "HTTP/JSON (CLI)" --> C
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
    classDef dom fill:#DCFCE7,stroke:#16A34A,color:#14532D
```

Não há sistema externo de pagamento, e-mail ou notificação: o gateway é simulado dentro do backend (§12).

### 5.2 Containers (C4 nível 2)

```mermaid
flowchart LR
    U["Navegador / curl"]:::ext -- "HTTP :8080 (127.0.0.1)" --> W
    subgraph CATRACA["Projeto Compose catraca-&lt;CATRACA_ENV&gt;"]
      W["web<br/>Nginx 1.30.6 + SPA React<br/>/ → SPA · /api → api"]:::ent
      A["api<br/>Spring Boot 4.1.3 (JRE 21)<br/>REST + worker de pagamentos @Scheduled"]:::dom
      D[("db<br/>PostgreSQL 17.12<br/>volume db-data")]:::dados
    end
    W -- "HTTP proxy_pass (rede frontend)" --> A
    A -- "JDBC (rede backend, internal)" --> D
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
    classDef ent fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef dom fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
```

Três containers. O processamento assíncrono **não** é um container separado: é uma thread do agendador do Spring dentro de `api`, que lê a tabela `payment_jobs`.

### 5.3 Componentes do backend (C4 nível 3)

Dependências reais de código entre módulos (imports de `br.com.catraca.<módulo>`, extraídos da baseline). Toda seta aponta para o pacote `api`/`api.spi` do destino.

```mermaid
flowchart TB
    subgraph web["Adaptadores HTTP (web)"]
      PAPI["partnerapi.web<br/>/api/partner/**"]:::ent
    end
    ID["identity<br/>sessão, papéis, API Key, seed"]:::dom
    EV["events<br/>eventos, EventLocks, EventCancellation"]:::dom
    TK["tickets<br/>PurchaseService, TicketLifecycle, TicketQueries"]:::dom
    PY["payments<br/>CardPolicy, PaymentScheduler, PaymentWorker"]:::msg
    CI["checkin<br/>CheckInService"]:::dom
    CA["cancellation<br/>EventCancellationService"]:::dom
    DB["dashboard<br/>DashboardQuery (SQL só leitura)"]:::dados
    SH["shared<br/>ApiError, Money, Clock, seed, logs"]:::infra
    EV --> ID
    TK --> EV
    TK --> ID
    PY -- "implementa tickets.api.spi" --> TK
    PY --> EV
    PAPI --> TK
    PAPI --> EV
    PAPI --> ID
    CI --> TK
    CI --> EV
    CI --> ID
    CA --> TK
    CA --> EV
    CA --> ID
    DB --> EV
    DB --> ID
    TK -. "implementa events.api.spi.OccupancyQuery" .-> EV
    DB -. "lê tabelas events/tickets (exceção ADR-009/010)" .-> TK
    classDef ent fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef dom fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
```

| Módulo | Pacotes presentes | Responsabilidade | Depende de (código) |
|---|---|---|---|
| `identity` | api, application, domain, persistence, seed, web | contas, login/logout/cadastro, `CurrentActor`, `PartnerAuthenticator`, `SecurityConfiguration`, seed das contas e da chave | `shared` |
| `events` | api (+spi), application, domain, persistence, web | CRUD de evento, publicação, vitrine, `EventLocks` (único que trava `events`), `EventCancellation` | `identity.api`, `shared` |
| `tickets` | api (+spi), application, domain, persistence, web | `PurchaseService` (compra única dos dois canais), `TicketLifecycle` (única escrita em `tickets`), consultas, "Meus ingressos" | `events.api`, `identity.api` |
| `payments` | application, domain, persistence | gateway simulado (`SimulatedCardPolicy`), agendamento (`JobPaymentScheduler`), `PaymentWorker` | `tickets.api`(+spi), `events.api` |
| `partnerapi` | web | adaptador HTTP do contrato fixo; não tem regra própria | `tickets.api`, `events.api`, `identity.api` |
| `checkin` | api, application, domain, web | precedência R10 e uso único | `tickets.api`, `events.api`, `identity.api` |
| `cancellation` | api, application, domain, web | cancelamento irreversível e transição em lote | `tickets.api`, `events.api`, `identity.api` |
| `dashboard` | api, application, persistence, web | seis indicadores por uma consulta | `events.api`, `identity.api` (+ SQL de leitura em `events`/`tickets`) |
| `shared` | error, logging, money, seed, time | erro padrão, máscara de dados sensíveis, `Money`, `Clock`, `SeedRunner` | — |

Nenhum ciclo entre módulos; `partnerapi`, `checkin`, `cancellation` e `dashboard` não se chamam entre si (dependências funcionais F04–F07 só de validação, PRD §22.2).

### 5.4 Implantação local

```mermaid
flowchart TB
    subgraph HOST["Host do avaliador (Linux/macOS/WSL 2): Docker, Git, Node.js LTS, Bash"]
      S["./scripts/up.sh · down.sh · gates.sh"]:::infra
      subgraph PROJ["Projeto Compose catraca-&lt;CATRACA_ENV&gt; (padrão: nome da pasta)"]
        WEB["web · nginx-unprivileged:1.30.6-alpine<br/>porta 127.0.0.1:${CATRACA_HTTP_PORT:-8080} → 8080<br/>health: GET /index.html"]:::ent
        API["api · build backend/Dockerfile (JRE 21 alpine, uid 10001)<br/>sem porta publicada<br/>health: /actuator/health/readiness (start_period 120 s)"]:::dom
        DBC[("db · postgres:17.12-alpine<br/>sem porta publicada (opcional: docker-compose.db-port.yml)<br/>health: pg_isready")]:::dados
        VOL[["volume db-data"]]:::dados
      end
    end
    S --> PROJ
    WEB -- "rede frontend" --> API
    API -- "rede backend (internal: true)" --> DBC
    DBC --- VOL
    classDef ent fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef dom fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
```

| Item | Valor real |
|---|---|
| Ordem de subida | `db` (healthy) → `api` (healthy: Flyway + seed concluídos) → `web` (healthy); `up.sh` espera até `CATRACA_WAIT_TIMEOUT` (300 s) |
| Única porta publicada | `web:8080` em `127.0.0.1:${CATRACA_HTTP_PORT:-8080}` |
| Redes | `frontend` (web↔api), `backend` (`internal: true`, api↔db) |
| Volume | `db-data` (persistente; removido só por `reset.sh --yes`) |
| Isolamento | nome do projeto `catraca-<CATRACA_ENV>`; sem `container_name` nem nomes globais |
| Gates | projeto Compose efêmero por execução (`docker-compose.gates.yml`): `db-test` (tmpfs, rede `gates` interna), `backend-tests` (estágio `test` do Dockerfile), stack completa sem portas (`docker-compose.no-ports.yml`), Playwright; tudo removido ao final |

## 6. Modelo de domínio

| Conceito | Representação real | Identificador | Atributos relevantes | Relacionamentos | Estados | Invariantes | Módulo dono |
|---|---|---|---|---|---|---|---|
| Usuário (participante ou organizador) | tabela `users`, `UserAccount`, `Actor` | UUID | `email` (minúsculo, único), `password_hash` (BCrypt), `name`, `role` | organizador → N eventos; participante → N ingressos | — (papel fixo) | e-mail único; papel ∈ {participant, organizer}; organizador só pela seed | `identity` |
| Credencial de parceiro | `partner_credentials`, `Partner` | UUID | `name` (único), `key_hash` (SHA-256, único), `active` | parceiro → N ingressos (canal `partner`) | ativo/inativo | chave nunca gravada em claro | `identity` |
| Evento | `events`, `EventSnapshot`/`EventView`/`PublicEventView` | UUID | `name`, `venue`, `starts_at`, `capacity` (≥ 1), `price_cents` (> 0), `status`, `published_at`, `cancelled_at` | pertence a 1 organizador; N ingressos | `draft` → `published` → `cancelled` | capacidade ≥ ocupadas; cancelado terminal | `events` |
| Ingresso | `tickets`, `TicketView` | UUID + `code` (8 caracteres Crockford, único) | `event_id`, `channel`, `participant_id` **ou** `partner_id`, `buyer_email` (parceiro), `price_cents` (histórico), `status`, `checked_in`, `checked_in_at` | pertence a 1 evento; a 1 participante (vitrine) ou 1 parceiro (API) | `pending`, `confirmed`, `declined`, `cancelled`, `refunded` | só `TicketLifecycle` escreve; transições condicionais | `tickets` |
| Pagamento simulado | `payment_jobs`, `PaymentJob` | `ticket_id` (PK, 1:1 com ingresso) | `card_last4`, `simulated_outcome`, `due_at`, `state`, `attempts`, `processed_at`, `result_note` | 1:1 com ingresso | `scheduled` → `done` | criado na mesma transação da compra; cartão completo nunca gravado | `payments` |
| Indicadores do painel | `EventMetrics` (**modelo de leitura**, não persistido) | `eventId` | confirmed, pending, checkIns, availableSeats, revenueCents, refunded | derivado de `events` + `tickets` | — | uma instrução, um snapshot | `dashboard` |

Distinções preservadas: `EventView` (privada, com lotação e status) e `PublicEventView` (vitrine/API, sem dono nem status) são DTOs diferentes; `PartnerDtos` são os DTOs literais do contrato fixo; `EventMetrics` é modelo de leitura; não há entidade JPA.

## 7. Persistência

Esquema em uma única migration Flyway, [`V1_001__base_schema.sql`](../../backend/src/main/resources/db/migration/V1_001__base_schema.sql), criada pela FND e **nunca editada**; nenhuma feature precisou de migration nova (as faixas `V1_1NN`, `V<n>_*` previstas não foram usadas). Aplicada automaticamente na subida (`validate-on-migrate: true`, `out-of-order: false`); falha de migration impede a readiness.

```mermaid
erDiagram
    users ||--o{ events : "organizer_id"
    users |o--o{ tickets : "participant_id (vitrine)"
    partner_credentials |o--o{ tickets : "partner_id (API)"
    events ||--o{ tickets : "event_id"
    tickets ||--|| payment_jobs : "ticket_id (PK)"
    users { uuid id PK
      text email UK
      text password_hash
      text name
      text role }
    events { uuid id PK
      uuid organizer_id FK
      text name
      text venue
      timestamptz starts_at
      int capacity
      bigint price_cents
      text status
      timestamptz cancelled_at }
    tickets { uuid id PK
      text code UK
      uuid event_id FK
      uuid participant_id FK
      uuid partner_id FK
      text channel
      bigint price_cents
      text status
      bool checked_in
      timestamptz checked_in_at }
    partner_credentials { uuid id PK
      text name UK
      text key_hash UK
      bool active }
    payment_jobs { uuid ticket_id PK
      char card_last4
      text simulated_outcome
      timestamptz due_at
      text state }
```

| Garantia | Mecanismo na persistência (verificado no SQL) |
|---|---|
| Unicidade | `users_email_key`, `tickets_code_key`, `partner_credentials_name_key`, `partner_credentials_key_hash_key`; `payment_jobs` com PK = `ticket_id` (1 job por ingresso) |
| Integridade referencial | FKs `events.organizer_id → users`, `tickets.event_id → events`, `tickets.participant_id → users`, `tickets.partner_id → partner_credentials`, `payment_jobs.ticket_id → tickets` |
| Domínio dos valores | `events_capacity_check (≥ 1)`, `events_price_check (> 0)`, `events_status_check`, `events_cancelled_at_check` (cancelado ⇔ `cancelled_at`), `tickets_status_check` (5 literais), `tickets_channel_check`, `tickets_channel_owner_check` (vitrine ⇒ participante; parceiro ⇒ parceiro), `tickets_partner_buyer_check`, `tickets_price_check`, `tickets_checked_in_at_check`, `tickets_checked_in_status_check`, `payment_jobs_last4_check` (`^[0-9]{4}$`) |
| Autorização por propriedade | `events.organizer_id`; toda leitura/escrita privada filtra `organizer_id` no `WHERE` (`EventLocks.lockOwned*`, `EventRepository.findOwned/updateDetails/publishDraft`, `JdbcDashboardMetrics`) |
| Concorrência | lock de linha em `events` (`FOR UPDATE`/`FOR SHARE`, §11); `FOR UPDATE SKIP LOCKED` em `payment_jobs`; UPDATE condicional por status em `tickets` |
| Histórico | `tickets.price_cents` gravado na compra (preço vigente sob o lock); `checked_in`/`checked_in_at` preservados no estorno; `status_changed_at`; `payment_jobs.processed_at/result_note` |
| Ocupação | **sem contador**: `count(*)` de `tickets` com `status in ('pending','confirmed')` (`TicketOccupancyQuery`), índice `tickets_event_status_idx` |
| Índices | `events_organizer_idx`, `events_status_starts_at_idx`, `tickets_event_status_idx`, `tickets_participant_idx`, `payment_jobs_due_idx` (parcial, `state = 'scheduled'`) |

**Inicialização e seed.** Com o perfil `seed` (padrão `default,seed`), o `SeedRunner` roda depois do Flyway e antes da readiness. O único contribuidor é `IdentitySeedContributor`: cria Organizador A, Organizador B, Participante e "Parceiro Demo" com `INSERT … ON CONFLICT DO NOTHING` (idempotente; reexecução não altera nem duplica). Não há eventos de exemplo (OPEN-P-14). `./scripts/seed.sh` reaplica a seed num processo sem servidor web.

## 8. Máquinas de estados

### 8.1 Evento

```mermaid
stateDiagram-v2
    [*] --> draft: POST /api/organizer/events (sempre nasce rascunho)
    draft --> published: POST .../publish (dono; UPDATE ... where status='draft')
    published --> cancelled: POST .../cancel (dono; EventCancellation.markCancelled where status='published')
    cancelled --> [*]
```

Representação interna `draft`/`published`/`cancelled` (rótulos Rascunho/Publicado/Cancelado). Edição (`PUT`) é aceita em `draft` e `published` (`updateDetails ... and status <> 'cancelled'`); em `cancelled` responde 409 `event_cancelled`. Não existe transição de saída de `cancelled` (irreversível), nem cancelamento de rascunho (409 `not_cancellable`). Só a vitrine/API listam `published`.

### 8.2 Ingresso

```mermaid
stateDiagram-v2
    [*] --> pending: compra aceita (T-01): ocupa vaga
    pending --> confirmed: worker, resultado approved (UPDATE where status='pending')
    pending --> declined: worker, resultado declined: libera vaga
    pending --> cancelled: cancelamento do evento (lote)
    confirmed --> refunded: cancelamento do evento (lote)
    declined --> [*]
    cancelled --> [*]
    refunded --> [*]
```

| Transição | Gatilho | Pré-condição (no `WHERE`) | Responsável | Ocupação | Receita |
|---|---|---|---|---|---|
| → `pending` | compra (vitrine ou API) | evento `published`, ocupadas < lotação, sob lock | `TicketLifecycle.createPending` | +1 | — |
| `pending → confirmed` | job vencido, `approved` | `status = 'pending'` | `PaymentResultProcessor` → `TicketLifecycle.confirm` | mantém | + preço histórico |
| `pending → declined` | job vencido, `declined` | `status = 'pending'` | `TicketLifecycle.decline` | −1 (libera) | — |
| `pending → cancelled` | cancelamento do evento | `status in ('pending','confirmed')`, mesma transação | `TicketLifecycle.cancelAllForEvent` | −1 (evento passa a 0 vagas) | — |
| `confirmed → refunded` | cancelamento do evento | idem | idem | −1 | − (estorno não é receita) |

Terminais: `declined`, `cancelled`, `refunded`. **Respostas tardias:** o resultado do gateway só altera `pending`; contra qualquer outro status o UPDATE afeta 0 linhas e o job termina `ignored_not_pending` (log `payment.late_response_ignored`). `checkedIn` é coluna independente (`checked_in`), não status: não existe `used`; o check-in mantém `confirmed`, e o estorno mantém `checked_in = true` como histórico.

## 9. Invariantes de negócio

| Invariante | Regra | Componente | Mecanismo | Tipo de garantia | Evidência |
|---|---|---|---|---|---|
| Ocupadas ≤ lotação | R05, R07, INV-001 | `TicketPurchaseService`, `EventManagementService` | lock exclusivo da linha do evento + contagem na mesma transação; edição conta ocupadas sob o mesmo lock | **transacional** | `PurchaseConcurrencyIT`, `PartnerApiConcurrencyIT` (GATE-16); XFV-001 §13 |
| Web e API compartilham vagas | R06, INV-013 | `PurchaseService` único | `partnerapi` e `tickets.web` chamam o mesmo serviço; ocupação derivada da mesma tabela | **estrutural** (um caminho) | ArchUnit (GATE-05); XAC-M-006 em XFV-001 |
| Pendente reserva vaga na hora | R05, R06, INV-002 | `TicketPurchaseService` | INSERT `pending` na transação da compra; ocupação conta `pending` | transacional | `PurchaseIT`; XFV-001 S-7.12 |
| Preço histórico | R03, R12, INV-008 | `TicketPurchaseService`, `JdbcDashboardMetrics` | `price_cents` copiado do evento **sob o lock**; receita soma `tickets.price_cents` | transacional + consulta | `DashboardHttpIT`; XFV-001 S-7.14, S-7.33c |
| Só `confirmed` libera entrada | R10, INV-009 | `CheckInRules`, `TicketLifecycle.markCheckedIn` | precedência + `UPDATE ... where status='confirmed'` | transacional | `CheckInRulesTest` (90 combinações), `CheckInServiceIT` |
| Uso único | R10, INV-010 | `TicketLifecycle.markCheckedIn` | `... and not checked_in` (lock da linha do ingresso no UPDATE) | transacional | `CheckInConcurrencyIT`; XFV-001 S-7.19 |
| Evento cancelado: sem compra, sem entrada | R11, INV-004..006 | compra, check-in | status lido **sob o lock** do evento (`FOR UPDATE`/`FOR SHARE`) | transacional | `CancellationConcurrencyIT`; XFV-001 S-7.30, S-7.32 |
| Resposta tardia não reativa | R11, INV-007 | `PaymentResultProcessor` | UPDATE condicional `where status='pending'` | transacional | `PaymentAsyncIT`, `CancellationHttpIT`; XFV-001 §15 |
| Estornado não é receita | R12, INV-012 | `JdbcDashboardMetrics` | `sum(price_cents) filter (where status='confirmed')` | consulta | `DashboardMetricsIT` |
| Organizador só opera o próprio evento | R13, INV-011 | `EventLocks.lockOwned*`, repositórios, dashboard | `organizer_id = ator` no `WHERE`; alheio = 404 sem dados | consulta/transacional | `*HttpIT` de cada módulo; XFV-001 §16 |
| Participante só vê os próprios ingressos | R09, R13, INV-014 | `ParticipantTicketController`, `TicketQueries` | filtro por `participant_id` da sessão | consulta | `PurchaseIT` (ingresso alheio → 404 `ticket_not_found`); XFV-001 §16 |

"Transacional" = sustentado por lock/UPDATE condicional dentro de uma transação. "Estrutural" = só há um caminho de código (verificado por ArchUnit). Nenhuma garantia acima depende apenas de teste: os testes confirmam o mecanismo.

## 10. Garantia de R07 sob concorrência

**Recurso compartilhado:** a linha `events(id)` do evento. Não há contador: a ocupação é `count(*)` de `tickets` com `pending`/`confirmed` daquele evento.

**Transação responsável (T-01, `TicketPurchaseService.purchase`, `READ COMMITTED`, `REQUIRES_NEW`):**

1. Fora da transação: valida cartão (16 dígitos) e, no canal de parceiro, o e-mail. Inválido → 422, nada é criado.
2. `SELECT … FROM events WHERE id = ? FOR UPDATE` via `EventLocks.lockForUpdate` (com `SET LOCAL lock_timeout = '5s'`).
3. Sob o lock: se o evento não existe ou não está `published` → `event_not_available` (404).
4. `occupied = count(pending + confirmed)` (`OccupancyQuery`). Se `occupied >= capacity` → `sold_out` (409).
5. `INSERT` do ingresso `pending` com o `price_cents` lido sob o lock (a vaga é ocupada **aqui**) e `INSERT` do `payment_jobs` (outbox) na mesma transação.
6. Commit; só então o 202 é devolvido.

**Por que duas compras não ficam com a mesma última vaga.** O passo 2 é exclusivo: a segunda compra do mesmo evento bloqueia no `FOR UPDATE` até a primeira fazer commit ou rollback. Em `READ COMMITTED` cada comando usa um snapshot novo, então a contagem do passo 4 da segunda compra é executada **depois** do commit da primeira e já enxerga o ingresso inserido. Verificar a vaga e ocupá-la é, portanto, atômico em relação a qualquer outra operação que trave a mesma linha. Eventos diferentes não se bloqueiam. Não há lock em memória: a garantia vale com mais de uma instância da API sobre o mesmo banco.

| Interação | Como fica coordenada |
|---|---|
| Vitrine × API | mesmo `PurchaseService`, mesmo lock, mesma contagem |
| Recusa do gateway | o worker trava o evento em `FOR SHARE` antes do `UPDATE ... 'declined'`; a vaga liberada é vista pela próxima compra que obtiver o lock |
| Alteração de lotação | `EventManagementService.update` usa `lockOwnedForUpdate` e conta ocupadas sob o lock; reduzir abaixo das ocupadas → 409 `capacity_below_occupied` |
| Cancelamento | `lockOwnedForUpdate`; compra que obtém o lock depois do commit lê `cancelled` → 404 |
| Conflito (lock timeout 5 s) | erro técnico, nunca vira `sold_out`: vitrine 503, API 500 `internal_error` |

**Isolamento:** `READ COMMITTED` fixado no Hikari (`transaction-isolation`) e em cada `TransactionTemplate`. **Limitação:** é uma garantia por serialização no banco; nenhuma quantidade de rodadas prova ausência universal de corrida, mas o protocolo não depende de temporização.

**Evidências.** [ADR-004](../adrs/ADR-004-concurrency-control.md), [concurrency.md](concurrency.md) (argumentação do Passo 02), implementação em `tickets/application/TicketPurchaseService.java` e `events/persistence/JdbcEventLocks.java`; testes `PurchaseConcurrencyIT` (30 × 5 em eventos novos, vitrine, corrida com lotação/preço) e `PartnerApiConcurrencyIT` (forma oficial em duas rodadas e vitrine × API) no GATE-16; relatórios [EVAL-F03-001](../features/F03-purchases/evaluations/EVAL-F03-001-20261129.md), [EVAL-F04-002](../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md); validação integrada [XFV-001 §13](../validation/cross-feature/evaluation-001.md#13-resultados-de-concorrência).

**Resultados observados nas rodadas oficiais** (XFV-001, `main` @ `a8c3c0f`, comando literal do brief com `xargs -P 30`): E4 e E5 com **5 × 202 e 25 × 409**; mais 5 rodadas complementares com o mesmo resultado; painel com Confirmados 5 e Vagas 0 em 4,11 s (E4) e 4,37 s (E5). Fonte versionada: [results/S-7.28.json](../validation/cross-feature/evaluation-001/results/S-7.28.json) (verificações com instante, esperado e observado). Os arquivos `logs/conc-E4.txt` e `conc-E5.txt` citados pela XFV-001 **não foram versionados** (o `.gitignore` exclui `logs/`; achado E-01 do [relatório de consolidação](../validation/documentation-consolidation.md)). O Passo 19 **não** reexecutou essas rodadas.

## 11. Fronteiras transacionais

Todas as transações de escrita usam `READ COMMITTED`. Pontos de efetivação = commit.

| Operação | Fronteira (código) | Recursos protegidos e ordem de lock | Garantia |
|---|---|---|---|
| Compra (vitrine/API) | `TicketPurchaseService` (`TransactionTemplate`, `REQUIRES_NEW`; recusa chamada dentro de outra transação) | `events` `FOR UPDATE` → INSERT `tickets` → INSERT `payment_jobs` | reserva consistente; ingresso e job juntos ou nada |
| Aprovação / recusa | `PaymentWorker.processNext` (uma transação por job) | `payment_jobs` `FOR UPDATE SKIP LOCKED` → `events` `FOR SHARE` → UPDATE `tickets where status='pending'` → UPDATE job `done` | transição válida; tardia ignorada |
| Edição do evento | `EventManagementService.update` (`@Transactional`) | `events` `FOR UPDATE` (dono no `WHERE`) → contagem → UPDATE condicional | capacidade ≥ ocupadas; preço novo só para compras futuras |
| Publicação | `EventManagementService.publish` (`@Transactional`) | `events` `FOR UPDATE` (dono) → UPDATE `where status='draft'` | rascunho → publicado uma vez |
| Check-in | `TransactionalCheckInService` (`REQUIRES_NEW`) | `events` `FOR SHARE` (dono) → leitura do ingresso → UPDATE `where status='confirmed' and not checked_in` | uso único; 2º concorrente espera o lock da linha do ingresso e afeta 0 linhas |
| Cancelamento | `TransactionalEventCancellationService` (`REQUIRES_NEW`) | `events` `FOR UPDATE` (dono) → UPDATE `events where status='published'` → UPDATE em lote de `tickets` | irreversível; pendentes e confirmados transicionam no mesmo commit |
| Painel | `DashboardService` (`TransactionTemplate` `readOnly`) | nenhum lock; um único `SELECT` agregado | snapshot de um comando |

**Compatibilidade dos locks.** `FOR UPDATE` (compra, edição, publicação, cancelamento) é incompatível com `FOR SHARE` (worker, check-in) e consigo mesmo; dois `FOR SHARE` convivem. Logo: compras, edições e cancelamento do mesmo evento são serializados; worker e check-in rodam em paralelo entre si, mas nunca intercalam com cancelamento, compra ou edição. **Ordem de aquisição:** evento antes de ingresso em todas as operações; o worker trava antes a linha do seu job, que nenhuma outra transação trava (a compra só insere jobs novos), o que não cria ciclo. O painel não trava e não é travado (MVCC).

## 12. Fluxo de compra e gateway simulado

1. **Recebimento.** Vitrine: `POST /api/me/events/{id}/purchases` (`{"cardNumber"}`, sessão de participante + CSRF). API: `POST /api/partner/events/{id}/purchases` (`{"buyerEmail","cardNumber"}`, `X-Api-Key`). Ambos chamam `PurchaseService.purchase`.
2. **Decisão do gateway simulado.** Antes da transação, `SimulatedCardPolicy.evaluate` classifica o cartão pelo final (`SimulatedGatewayRules`) e sorteia o atraso na faixa configurada. Nada de rede: o "gateway" é uma regra local.
3. **Ingresso `pending` e reserva** na T-01 (§10).
4. **Início do trabalho de pagamento.** Na mesma T-01, `JobPaymentScheduler` grava `payment_jobs` com `card_last4`, `simulated_outcome` e `due_at = now() + atraso`.
5. **Resposta.** Depois do commit: 202 com `status: "pending"`, em milissegundos (19–53 ms observados na XFV-001), sem esperar o gateway.
6. **Aplicação do resultado.** `PaymentWorker` (`@Scheduled`, `poll-interval` 500 ms no modo padrão, até 20 jobs por ciclo) pega o job vencido (`due_at <= clock_timestamp()`, `FOR UPDATE SKIP LOCKED`) e aplica em transação própria.
7. **Aprovação** → `pending → confirmed`. **Recusa** → `pending → declined`, liberando a vaga.
8. **Respostas tardias** → `ignored_not_pending` (§8.2).
9. **Falhas técnicas** → rollback, `attempts + 1`, nova tentativa no ciclo seguinte (log de erro após 10 tentativas). Jobs não processados sobrevivem a reinício (estão no banco).

| Final do cartão | Resultado | Atraso do brief | Faixa configurada no modo padrão |
|---|---|---|---|
| `0001` | aprovado | 2–5 s | 2–4 s (`fast-range: 2s..4s`) |
| `0002` | recusado | 2–5 s | 2–4 s |
| `0003` | aprovado | 30–40 s | 30–40 s (`slow-range: 30s..40s`) |
| `0004` | recusado | 30–40 s | 30–40 s |
| outros (16 dígitos) | recusado | 2–5 s | 2–4 s |
| fora de 16 dígitos | 422 `invalid_request`, nenhum ingresso | — | — |

A faixa rápida de 2–4 s é um subconjunto da faixa do brief, escolhida para que o `0001` fique confirmado em até 5 s mesmo com o intervalo de polling de 500 ms (decisão 3 do [HO-F03-001](../features/F03-purchases/handoffs/HO-F03-001-implementation.md), BRF-02). Observado na XFV-001: `0001` 3,69 s, `0002` 3,19 s, `0003` 39,36 s, `0004` 37,85 s.

**Modo padrão × modo de testes.** O modo padrão (`./scripts/up.sh`, perfis `default,seed`) usa sempre os tempos acima: o `docker-compose.yml` não repassa variáveis de atraso ao container. O perfil `test` (`application-test.yml`, só gates e testes automatizados) reduz para 100–300 ms e 1–2 s, e o poll para 100 ms. O GATE-17 mede os tempos oficiais no ambiente efêmero do modo padrão. **O avaliador nunca deve usar o perfil `test`** para reproduzir o fluxo oficial. O único modo de gateway é `simulated`: nenhuma chave de pagamento existe e nenhum recurso financeiro é movimentado.

## 13. Cancelamento e respostas tardias (F06)

Mecanismo implementado: **uma transação** (não há processamento posterior). Ponto lógico do cancelamento = commit de `TransactionalEventCancellationService`.

| Aspecto | Implementação |
|---|---|
| Autorização | sessão de organizador; `lockOwnedForUpdate` com dono no `WHERE` (alheio/inexistente → 404 sem dados); participante → 403; chave de parceiro não autentica a rota |
| Elegibilidade | só `published`; `draft` ou já `cancelled` → 409 `not_cancellable` (repetir não regrava nada) |
| Irreversibilidade | nenhuma rota sai de `cancelled`; `PUT`/`publish` → 409 `event_cancelled` |
| Bloqueio de compra e check-in | status lido sob lock pelas outras operações (§11) |
| Pendentes → `cancelled`, confirmados → `refunded` | `cancelAllForEvent`: um UPDATE em lote com `CASE`; `declined`/`cancelled`/`refunded` intocados |
| Prazo de 10 s | a transição é síncrona no mesmo commit; observado 3–30 ms (XFV-001 §15) |
| Tarefas tardias | jobs continuam no banco; quando vencem, encontram o ingresso fora de `pending` → `ignored_not_pending` |
| Falha | rollback total: evento continua publicado; lock timeout → 503 |

```mermaid
sequenceDiagram
    autonumber
    participant PA as Parceiro (API)
    participant API as api (PurchaseService)
    participant DB as PostgreSQL
    participant WK as PaymentWorker
    participant OA as Organizador A
    PA->>API: POST purchases (cartão ...0003, lento)
    API->>DB: T-01: lock evento, INSERT T5 pending + job due_at=+30..40 s
    API-->>PA: 202 pending (T5)
    PA->>API: POST purchases (cartão ...0001, rápido)
    API->>DB: T-01: lock evento, INSERT T6 pending + job due_at=+2..4 s
    API-->>PA: 202 pending (T6)
    WK->>DB: job T6 vence: SKIP LOCKED, evento FOR SHARE, UPDATE T6 where pending → confirmed
    OA->>API: POST /cancel (antes de 30 s da compra de T5)
    API->>DB: lock evento FOR UPDATE, events → cancelled, UPDATE lote: T5 → cancelled, T6 → refunded
    API-->>OA: 200 {pendingCancelled:1, confirmedRefunded:1}
    Note over DB: estados terminais gravados no mesmo commit
    WK->>DB: job T5 vence (30–40 s): evento FOR SHARE, UPDATE T5 where pending → 0 linhas
    WK->>DB: job T5 → done, result_note = ignored_not_pending
    Note over DB: T5 continua cancelled, T6 continua refunded
```

Este é o cenário dos passos 12–14 do fluxo do avaliador; o E2E `tests/e2e/specs/f06-cancellation.spec.ts` o reproduz com os tempos oficiais. Limitações: cancelamento de rascunho não é permitido (decisão OPEN-P-06); não há "descancelamento".

## 14. Check-in (F05)

| Aspecto | Implementação |
|---|---|
| Onde | seção "Check-in" da página de gestão `/organizer/events/:eventId` (R04) |
| Rota | `POST /api/organizer/events/{eventId}/check-ins` `{"code"}` → 200 `{"outcome","message"}` |
| Autorização | sessão de organizador; `lockOwnedForShare` (dono no `WHERE`): alheio → 404 antes de olhar o código; participante 403; sem sessão 401 |
| Consulta | código normalizado (maiúsculas, sem espaços nas pontas; > 32 caracteres ou vazio → 422) e buscado em `tickets.code` |
| Precedência R10 | `CheckInRules.decide`, a primeira verdadeira vence (tabela abaixo) |
| Efeito | só `checked_in = true`, `checked_in_at = now()`; status continua `confirmed` |
| Duplicidade | UPDATE condicional `and not checked_in`; o segundo concorrente afeta 0 linhas, relê e devolve "Ingresso já utilizado" |
| API | `GET /api/partner/tickets/{id}` devolve o mesmo `checkedIn`; ingressos dos dois canais seguem o mesmo fluxo |
| Cancelamento | `FOR SHARE` × `FOR UPDATE`: check-in e cancelamento nunca intercalam; depois do cancelamento a resposta é "Evento cancelado" |
| Painel | Check-ins = `confirmed` com `checked_in`; estornado com check-in histórico não conta |

| Prioridade | Condição | Mensagem literal |
|---|---|---|
| 1 | código inexistente ou de outro evento | Ingresso inválido para este evento |
| 2 | evento cancelado | Evento cancelado |
| 3 | ingresso não `confirmed` | Ingresso não confirmado |
| 4 | já passou pelo check-in | Ingresso já utilizado |
| 5 | nenhuma anterior | Entrada liberada |

Comportamento visual em evento cancelado: a página mostra **"Evento cancelado" no lugar do campo** (alternativa permitida pelo brief); a rota continua aplicando a lista completa.

## 15. Painel de indicadores (F07)

Fonte de verdade: `tickets` e `events`. Mecanismo: **uma instrução SQL** (`JdbcDashboardMetrics.find`) com agregados `FILTER`, `events LEFT JOIN tickets`, filtrada por `e.id` e `e.organizer_id`, dentro de transação `readOnly` em `READ COMMITTED` ([ADR-010](../adrs/ADR-010-dashboard-consistency.md)). Não existe cache, projeção, tabela de agregados nem contador persistido.

| Indicador | Definição implementada |
|---|---|
| Confirmados | `count` de `confirmed` (inclusive com check-in) |
| Pendentes | `count` de `pending` |
| Check-ins | `count` de `confirmed and checked_in` |
| Vagas disponíveis | `0` se evento `cancelled`; senão `greatest(capacity − (pending + confirmed), 0)` |
| Receita | `coalesce(sum(price_cents) filter (confirmed), 0)` em centavos inteiros; exibida `R$ 350,00` |
| Estornados | `count` de `refunded` |

Canais: vitrine e API estão na mesma tabela, então o painel conta os dois sem caminho especial. Precisão monetária: `bigint` em centavos, sem ponto flutuante. Preço histórico: soma `tickets.price_cents`, nunca `events.price_cents`. Consistência: um comando = um snapshot, os seis números nunca misturam antes/depois de uma escrita. Atualização: ao recarregar a página ou pelo botão "Atualizar indicadores" (sem tempo real, como o brief permite); a seção relê quando o status muda pela própria página. O `greatest(…, 0)` só difere da fórmula literal de R05 num estado de sobrevenda que o protocolo impede (observação O-1 da EVAL-F07-001 e da XFV-001); se ocorresse, o serviço registra `dashboard.occupancy_exceeds_capacity` (ERROR).

## 16. Segurança

| Tema | Implementação | Evidência |
|---|---|---|
| Cadastro de participante | `POST /api/auth/register` (nome, e-mail, senha 8–72 bytes); papel sempre `participant` (campo `role` ignorado) | `AuthFlowIT`, `RoleMatrixIT`; XFV-001 §16 |
| Organizadores | só pela seed; não há rota de cadastro de organizador | `IdentitySeedContributor` |
| Autenticação web | sessão de servidor (`JSESSIONID` `HttpOnly`, `SameSite=Lax`, 30 min), trocada no login/cadastro, invalidada no logout; sessões em memória do `api` | `application.yml`, HO-F01-001 |
| CSRF | `csrf.spa()`: cookie `XSRF-TOKEN` + cabeçalho `X-XSRF-TOKEN` em métodos de escrita | `SecurityConfiguration` |
| Senhas | BCrypt (`{bcrypt}$2a$10$…`); nunca em logs | `GATE-14`, `MaskingLogCustomizer` |
| API Key | cadeia própria para `/api/partner/**`, sem sessão (`STATELESS`, sem troca de id de sessão: `sessionFixation(none)`, [CHG-010](../changes/CHG-010-partner-chain-session.md)), sem CSRF; um cookie de sessão de pessoa enviado junto não autentica a rota nem é alterado; `PartnerKeyFilter` compara SHA-256 da chave com `partner_credentials` ativos; ausente/inválida/inativa → 401 `{"error":"unauthorized"}` | `PartnerApiContractIT`, `PartnerChainSessionIT`, CT-F04-006 |
| Autorização por perfil | `/api/organizer/**` → ORGANIZER; `/api/me/**` → PARTICIPANT; `/api/partner/**` → PARTNER; 401 sem credencial, 403 papel errado | `SecurityConfiguration`, `SecurityPrefixIT` |
| Autorização por propriedade | dono no `WHERE` de toda operação de organizador; alheio = 404 `not_found` sem dados; participante filtrado pelo id da sessão | `*HttpIT`; XFV-001 §16 |
| Proteção no backend | as regras valem nas rotas (a UI só reflete); `CurrentActor` vem da sessão, nunca do corpo | `bodyCannotChooseTheActor` (F05) |
| Dados sensíveis | só `card_last4` gravado; máscara de cartão/senha em logs; GATE-14 procura segredos e dados sensíveis | `SensitiveDataMasker`, GATE-14 |

**Matriz de acesso (implementada = esperada pelo brief):**

| Recurso | Visitante | Participante | Organizador dono | Organizador alheio | Parceiro (chave) |
|---|---|---|---|---|---|
| Vitrine `/api/public/events[/{id}]` | ✅ | ✅ | ✅ | ✅ | — |
| Compra web `/api/me/events/{id}/purchases` | 401 | ✅ | 403 | 403 | 401 |
| Meus ingressos `/api/me/tickets` | 401 | ✅ (só os próprios) | 403 | 403 | 401 |
| Gestão `/api/organizer/events/**` (editar, publicar, cancelar, check-in, painel) | 401 | 403 | ✅ | 404 sem dados | 401 |
| `/api/partner/**` | 401 | 401 | 401 | 401 | ✅ |

**Credenciais.** As senhas e a chave da seed (`catraca-local-123`, `catraca-local-partner-key-2026`) e a senha do banco (`catraca-dev-only`) são **valores locais de demonstração**, documentados de propósito no README; não dão acesso a nenhum serviço real. Nenhum segredo real é versionado (GATE-14). Limitações conhecidas: sem rate limiting, sem teste de força bruta/XSS, cookie sem `Secure` (ambiente HTTP local), token CSRF não é trocado no login (HO-F01-001).

## 17. Contrato da API de parceiros

Base: `$API = http://localhost:8080` (porta de `CATRACA_HTTP_PORT`). Todas as rotas exigem `X-Api-Key`. IDs são UUIDs em texto. Contrato fixo do brief, implementado em `partnerapi/web/PartnerApiController.java` e `PartnerDtos.java`; spec: [F04 §20](../features/F04-partner-api/spec.md#20-contratos-http). Não há OpenAPI no repositório.

| Rota | Sucesso | Erros (ordem) |
|---|---|---|
| `GET /api/partner/events` | 200, array na raiz `[{id, name, startsAt, priceCents, availableSeats}]`; `published`, inclusive esgotados (`availableSeats: 0`); `startsAt` ISO-8601 em UTC (`…Z`) | 401 |
| `POST /api/partner/events/{eventId}/purchases` `{"buyerEmail","cardNumber"}` | 202 `{ticketId, code, status:"pending"}` | 401 → 422 `invalid_request` (corpo, e-mail, cartão) → 404 `event_not_available` (inexistente, rascunho, cancelado, id malformado) → 409 `sold_out` |
| `GET /api/partner/tickets/{ticketId}` | 200 `{ticketId, code, eventId, status, checkedIn}` de qualquer canal | 401, 404 `ticket_not_found` |

Tipos: `priceCents`, `availableSeats` inteiros; `checkedIn` booleano; `status` ∈ `pending|confirmed|declined|cancelled|refunded`. Corpo de erro sempre `{"error":"<código>"}`; erro técnico 500 `{"error":"internal_error"}`. Compras pela API gravam `buyer_email`, não se ligam a conta de participante e contam na lotação, no painel, no check-in e no cancelamento como as da vitrine. Exemplos `curl`: [README §9](../../README.md#9-api-de-parceiros).

## 18. Provides e Consumes: interfaces reais

| Capacidade (PRD §21.1) | Provedor | Consumidor(es) | Interface real | Evidência |
|---|---|---|---|---|
| CAP-FND-001..003 Locks e ocupação | FND (`events`, `tickets`) | F02, F03, F05, F06 | `EventLocks` (`lockForUpdate`, `lockForShare`, `lockOwnedForUpdate`, `lockOwnedForShare`), `OccupancyQuery` (spi, impl. `TicketOccupancyQuery`) | GATE-05; XFV-001 §8 |
| CAP-FND transições de ingresso | FND (`tickets`) | F03, F05, F06, payments | `TicketLifecycle` (`createPending`, `confirm`, `decline`, `markCheckedIn`, `cancelAllForEvent`) | ArchUnit "única escrita em tickets" |
| CAP-FND cancelamento do evento | FND (`events`) | F06 | `EventCancellation.markCancelled` | ArchUnit |
| CAP-F01-001/002 Ator e papel | F01 | F02, F03, F05, F06, F07 | `CurrentActor`, `Actor`, `Role`; `SecurityConfiguration` por prefixo | `SecurityPrefixIT` |
| CAP-F01-003 Autenticação de parceiro | F01 | F04 | `PartnerAuthenticator` (impl. `HashedPartnerAuthenticator`) + `PartnerKeyFilter` | `PartnerApiContractIT` |
| CAP-F01-004 Seed | F01 | todas, avaliador | `SeedContributor` (`IdentitySeedContributor`) | `SeedCommandIT` |
| CAP-F02-001 Eventos à venda | F02 | F03, F04 | `EventQueries` (`PublicEventView` com `availableSeats`) | XAC-F02-F04-001 |
| CAP-F02-003/005 Evento do dono e página de gestão | F02 | F05, F06, F07 | `EventQueries`, registro de seções `managementSections.ts` | E2E F05–F07 |
| CAP-F03-001 Compra única | F03 | F04 | `PurchaseService.purchase(PurchaseCommand)` | `PartnerApiConcurrencyIT` |
| CAP-F03-002/003 Ingressos e consultas | F03 | F04, F05, F06, F07 | `TicketQueries`, `TicketView` | XFV-001 §7 |
| CAP-F03-004 Pagamento assíncrono | F03 (`payments`) | F06 (respostas tardias) | `PaymentScheduler`, `CardPolicy` (spi em `tickets.api.spi`), `PaymentWorker` | `PaymentAsyncIT` |

Diferenças em relação ao planejado: (a) `payments` **não** expõe pacote `api`: as portas ficam em `tickets.api.spi` e `payments` as implementa (inversão prevista no ADR-009, consolidada na F03); (b) as seções de página de gestão de F05, F06 e F07 são registradas em `App.tsx`, não no agregador `featureRoutes.ts` previsto nos planos (motivo nos handoffs HO-F05-001/HO-F06-001/HO-F07-001: o teste da F02 compara a lista exata de seções do agregador); (c) `dashboard` lê `events`/`tickets` por SQL somente leitura (exceção prevista no ADR-009/010). Nenhuma dependência funcional entre F04–F07 foi encontrada no código; nenhum acoplamento indevido (GATE-05).

## 19. Estratégia de testes

| Categoria | Localização | Ferramenta | Comando | Finalidade |
|---|---|---|---|---|
| Unitários backend | `backend/src/test/**/*Test.java` (23 classes) | JUnit Jupiter 6, AssertJ | GATE-04 | regras puras (precedência R10, transições, gateway, dinheiro) |
| Arquitetura | `backend/src/test/**/architecture/` (20 arquivos, 35 regras) | ArchUnit | GATE-05 | fronteiras de módulo, única escrita, SQL só em `persistence` |
| Integração | `backend/src/test/**/*IT.java` (32 classes) | Spring Boot Test + PostgreSQL real (`db-test`) | GATE-06 | serviços, HTTP, esquema, seed, contrato literal da API |
| Concorrência e assíncrono | `*ConcurrencyIT` (5) e `PaymentAsyncIT` | idem | GATE-16 | R07 (30 × 5), vitrine × API, cancelamento × compras/check-ins/pagamentos, painel sob carga, tardias |
| Contrato HTTP | `PartnerApiContractIT`, `*HttpIT` | idem | GATE-06 | campos, status e precedência dos erros |
| Temporais (tempos oficiais) | `tests/async/official-timings.mjs` | Node | GATE-17 | finais 0001–0004, outro final, cinco 0001 simultâneos no modo padrão |
| Frontend | `frontend/src/**/*.test.tsx` (11 arquivos) | Vitest + Testing Library | GATE-09 | telas, rótulos, mensagens literais |
| E2E | `tests/e2e/specs/*.spec.ts` | Playwright (container) | GATE-13 | jornadas F01–F07 no ambiente efêmero (F06/F07 com tempos oficiais) |
| Infraestrutura | `tests/infrastructure/{smoke,lifecycle,isolation}.sh` | Bash | GATE-11 (smoke); `npm run test:infra` | subida, saúde, isolamento de worktrees |
| Utilitário de carga | `tests/concurrency/http-burst.mjs` | Node | GATE-12 | autoteste do disparador de rajadas |
| Governança | `tests/governance/*.test.mjs` | `node --test` | GATE-15 | validador de estado, CLI, imutabilidade, paralelismo |
| Concorrência oficial (procedimento) | `scripts/eval/official-concurrency.sh` | Bash + curl | `npm run eval:concurrency` (ambiente no ar) | forma literal do passo 15 do brief em duas rodadas; **não** está nos gates |

Contagens da última execução completa registrada (XFV-001, `a8c3c0f`): 277 unitários, 248 integração, 35 ArchUnit, 35 concorrência/assíncrono, 99 frontend, 29 E2E, 19 smoke, 10 temporais; 0 falhas, 0 ignorados. Distinções: **testes automatizados** (acima) ≠ **procedimentos manuais** dos contratos ([shared-test-procedures.md](../features/shared-test-procedures.md)) ≠ **avaliações independentes** (`EVAL-*`) ≠ **validação integrada** (XFV-001) ≠ **fluxo oficial do avaliador** (homologação: [EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md), reprovada na `main` @ `8022823`).

## 20. Quality gates

Comando oficial: `./scripts/gates.sh` (perfil `full`). Cria infraestrutura efêmera por execução, roda os 17 gates na ordem abaixo, remove tudo o que criou e grava evidências em `artifacts/quality-gates/<execução>/` (cópia em `reports/latest/`).

| Gate | Finalidade | Ferramenta | Perfil | Condição de falha |
|---|---|---|---|---|
| GATE-01 | configuração, Compose, scripts (sintaxe, modo, LF) | bash, docker compose config | full, fast | arquivo inválido ou `.env` exigido |
| GATE-02 | análise estática dos scripts | ShellCheck | full, fast | qualquer aviso |
| GATE-03 | build backend | `javac -Xlint:all -Werror` (Maven) | full, fast | erro ou aviso de compilação |
| GATE-04 | unitários backend | JUnit | full, fast | teste falho |
| GATE-05 | arquitetura | ArchUnit | full, fast | regra violada |
| GATE-06 | integração | JUnit + PostgreSQL `db-test` | full | teste falho |
| GATE-07 | type check | `tsc` | full, fast | erro de tipo |
| GATE-08 | lint | oxlint | full, fast | erro de lint |
| GATE-09 | testes frontend | Vitest | full, fast | teste falho |
| GATE-10 | build frontend | Vite | full, fast | erro de build |
| GATE-11 | ambiente efêmero + smoke | Compose + `smoke.sh` | full | serviço não pronto ou verificação falha |
| GATE-12 | autoteste do utilitário de concorrência | Node | full | resultado divergente |
| GATE-13 | E2E | Playwright | full | jornada falha |
| GATE-14 | higiene | varredura de segredos e logs | full, fast | segredo versionado, cartão/senha em log |
| GATE-15 | governança | `node --test`, `validate-state.mjs`, `check-report-immutability.mjs` | full, fast | estado inválido ou relatório alterado |
| GATE-16 | concorrência e assíncrono | JUnit + PostgreSQL | full | teste falho |
| GATE-17 | tempos oficiais do gateway | Node contra ambiente efêmero padrão | full | tempo fora da faixa |

Saída: 0 aprovado, 1 falha, 2 uso, 3 impedimento, 130 interrompido. Grupos: `--only=G1..G7`. `--profile fast` não substitui o full. CI: [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml) roda o mesmo comando em PR para `main`, push e manualmente. Os testes automatizados rodam de fato pelo comando oficial (GATE-04/05/06/09/13/16). O resumo impresso pelo `gates.sh` ainda lista como `PLANNED` itens que já têm suíte (texto informativo da linha 135; registrado como H-P19-01 no [relatório de consolidação](../validation/documentation-consolidation.md)).

## 21. Desenvolvimento paralelo

| Item | Valor |
|---|---|
| Wave W7 (comprovada) | F04 ∥ F05 reexecutadas com trabalho real ([CHG-012](../changes/CHG-012-parallel-wave-w7.md)): base `wave-7-start` = `ce01cfc`; branches `feature/F04-eval-env` (`../catraca-w7-f04`) e `feature/F05-checkin-feedback` (`../catraca-w7-f05`); PRs [#46](https://github.com/igorblopes/desafio-catraca/pull/46) (merge `b5cc61b`) e [#47](https://github.com/igorblopes/desafio-catraca/pull/47) (merge `9eccdff`); EVAL-F04-003 e EVAL-F05-003 APROVADAS. Resultado: **comprovado**, `first(F04)` 21:45:52Z < `last(F05)` 22:37:56Z e `first(F05)` 21:45:54Z < `last(F04)` 22:28:50Z (2026-12-08). Evidência: [parallel-wave-07-prs.json](../development/evidence/parallel-wave-07-prs.json), [parallel-wave-07.md](../development/parallel-wave-07.md), [wave-07-evaluation-001](../development/evaluations/wave-07-evaluation-001.md). BLK-006 resolvido |
| Wave | W4: F04 (API de parceiros) ∥ F05 (check-in) |
| Baseline planejada | tag `wave-3-done` = `a55a473` (merge do PR #13, F03) |
| Base real de cada branch | F04: fast-forward até `b354484` (só documentos e estado) antes do 1º commit `7a2ff75`; F05: fast-forward até `452ce15`, que **já contém a F04 integrada** (merge `1149585`), antes do 1º commit `0f88384` (`git log -1 --format=%P 0f88384`). Detalhes: [parallel-wave-04-integration.md](../development/parallel-wave-04-integration.md) §2 e §5 |
| Branches / worktrees | `feature/F04-partner-api` (`../catraca-f04`), `feature/F05-check-in` (`../catraca-f05`); `CATRACA_ENV`/porta próprios |
| Isolamento | worktree, sessão de agente, ambiente Compose e avaliação próprios; contratos compartilhados só aditivos |
| PRs | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) (F04, merge `1149585`), [#21](https://github.com/igorblopes/desafio-catraca/pull/21) (F05, merge `3a3efe6`) |
| Ordem de integração | F04 (PR #18), depois F05 (PR #21). Sem conflito porque a F05 já partiu de um commit com a F04 integrada: a execução da W4 foi sequencial |
| Relatórios | EVAL-F04-001/002, EVAL-F05-001/002, EVAL-HML-001 (IC-W4), [parallel-wave-04-integration.md](../development/parallel-wave-04-integration.md) |
| Prova exigida pelo brief | primeiro commit de cada PR anterior ao último commit do outro, pela lista de commits dos PRs no GitHub |
| Resultado | **não comprovado**: `first(F05)` = 2026-11-29T23:58:23Z é posterior a `last(F04)` = 22:19:25Z. Evidência: [parallel-wave-04-prs.json](../development/evidence/parallel-wave-04-prs.json) (`check-parallelism.mjs --github`), [EVAL-HML-001](../features/HML-homologation/evaluations/EVAL-HML-001-20261130.md) (CT-HML-005/006 FAIL). Impedimento crítico **BLK-006** (resolvido em 2026-12-08 pela W7, linha acima). Até a W7, nenhuma outra wave foi executada em paralelo (W5 e W6 foram sequenciais: último commit da F06 15:48Z, primeiro da F07 16:58Z em 2026-11-30) |

O histórico linear da `main` não é usado como prova. A auditoria formal do Passo 20 ([AUDIT-001](../audit/audit-001.md) §22, NC-A01) confirmou o resultado: paralelismo não comprovado, não corrigível retroativamente; o mantenedor decidiu registrar a não conformidade, sem nova wave ([CHG-009](../changes/CHG-009-parallel-wave-w7.md) §9). Pela W4 o critério não foi atendido; ele passou a ser atendido pela W7 ([CHG-012](../changes/CHG-012-parallel-wave-w7.md)), sem alterar o registro da W4.

## 22. Avaliação independente

Processo adotado, comprovado pelos artefatos de cada feature:

1. O implementador trabalha na branch/worktree da feature com spec, plano e contrato, roda os gates e registra o **commit candidato** e o handoff de implementação (`handoffs/HO-<F>-001-implementation.md`), com pedido em `evaluations/requests/`.
2. O estado vai a `AWAITING_EVALUATION` com `--candidate <sha>` (`state.mjs`).
3. Um avaliador em **sessão nova** (outra thread/sessão de Claude Code, contexto vazio) executa o contrato no commit exato, numa worktree destacada, e produz evidências próprias em `evaluations/evidence/EVAL-<F>-NNN/`.
4. O relatório **novo** `EVAL-<F>-NNN-<data>.md` registra data, commit avaliado, ferramenta, modelo, sessão, `independentContext`, veredito por item com evidência.
5. Reprovação → `CHANGES_REQUIRED` → correção → novo candidato → **novo** relatório (ex.: F04 e F05 têm `-001` e `-002`).
6. O estado aponta o relatório mais recente e o commit avaliado; a integração é por PR com merge commit.
7. Relatórios e evidências commitados são imutáveis: GATE-15 (`check-report-immutability.mjs`) verifica todo o histórico (1.320 arquivos protegidos íntegros em `9158041`, verificado no Passo 19).
8. A validação integrada (XFV-001) complementa os relatórios individuais na `main` com as sete features.

**Limite da evidência de independência.** O isolamento é registrado pelos próprios relatórios (campos `evaluatorSession`, `agentTool`, `independentContext`) e pela separação de branches/commits; o repositório não contém um registro externo das sessões. A [AUDIT-001](../audit/audit-001.md) §15 não encontrou contraindício de autoavaliação, mas a separação só é verificável objetivamente em 3 das 8 entregas, porque o ID da sessão do implementador não foi registrado nas demais (NC-A05).

**Integração da F07.** A F07 não teve PR próprio da branch `feature/F07-dashboard` (`d5a9744`): os commits da feature, do início `436f10d` ao candidato `cf98056`, entraram na `main` pelo [PR #31](https://github.com/igorblopes/desafio-catraca/pull/31), cuja branch `docs/f07-eval-001` (`019a0a1`) era a branch da feature acrescida do relatório EVAL-F07-001 (merge `a8c3c0f`). `git diff --name-only cf98056 019a0a1` lista só `docs/features/F07-dashboard/{evaluations,handoffs}/**` e `project-state.json`. Ver o [handoff da F07](../features/F07-dashboard/handoff.md).

## 23. Limitações e dívida técnica

| Item | Categoria | Impacto | Justificativa | Ação futura |
|---|---|---|---|---|
| Paralelismo da W4 não comprovado (BLK-006) | **Não conformidade obrigatória** (critério "Paralelismo e entrega" do brief) | a entrega não atende o critério enquanto aberto | F05 começou depois da integração da F04 | reprovado na AUDIT-001 (NC-A01); não conformidade registrada e aceita pelo mantenedor em [CHG-009](../changes/CHG-009-parallel-wave-w7.md) §9; nenhuma nova wave |
| Checkpoints IC-W4 (`FAILED`, EVAL-HML-001) e HML (`FAILED`, EVAL-HML-002); FND `AWAITING_EVALUATION`; `validate-state --final` falha | Pendência de governança obrigatória | entrega final bloqueada | IC-W4 reprovado por BLK-006; HML reprovada em `8022823` (gates com saída 1, paralelismo, FND sem avaliação do código integrado) | avaliação da FND, reavaliação do harness e nova homologação ([hardening-report §16](../homologation/hardening-report.md#16-reavaliações-necessárias)) |
| Proteção da `main` (BLK-003) | Pendência operacional | governança depende de convenção | configuração do GitHub é do mantenedor | Settings → Rules |
| XAC não citam R03/R05/R06/R08 na coluna Regras (L-1) | Rastreabilidade (documental) | nenhum no comportamento; brief atendido pelos AC individuais | — | [CHG-008](../changes/CHG-008-xac-rule-citations.md) (proposto) |
| Vagas do painel com `greatest(…, 0)` (O-1) | Trade-off consciente (ADR-010) | só difere em estado impossível | mesma regra da vitrine e da API | opcional, via CHG |
| Faixa rápida 2–4 s (brief 2–5 s) | Complementação técnica | nenhum (subconjunto) | garantir o 0001 em ≤ 5 s com polling de 500 ms | — |
| Sessões em memória do `api` | Trade-off | reinício encerra sessões (contas permanecem) | simplicidade do MVP local | sessão em banco se houver várias instâncias |
| Sem rate limiting, `Secure` cookie, rotação de CSRF no login | Melhoria opcional | baixo no ambiente local | fora do brief | endurecimento antes de qualquer deploy (fora de escopo) |
| Resumo do `gates.sh` lista suítes existentes como `PLANNED` (H-P19-01) | Defeito do harness (texto) | confunde a leitura do resumo | arquivo da FND não atualizado pelas features | correção pelo integrador (fora desta etapa) |
| `GET /api/auth/me` sem sessão devolve `unauthorized` em vez de `unauthenticated` da spec | Divergência registrada (HO-F01-001) | nenhum no brief (só exige 401) | corpo da `SecurityConfiguration` da FND | CHG se o mantenedor quiser alinhar a spec |
| Fluxo oficial do avaliador a partir de clone limpo | Executado e **reprovado** em [EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md) (passos 1–16 PASS, 17 e 18 FAIL) | homologação pendente | GATE-01 corrigido no Passo 23.1 (modo do `repro.sh`) | nova homologação em clone limpo depois das reavaliações |

Fora de escopo aprovado (brief): deploy, gateway real, e-mail/notificações, app mobile e design, cadastro de organizador, mais de um ingresso por compra, mapa de assentos, cancelamento/transferência pelo participante, tempo real, fuso horário.

## 24. Reconciliação planejado × implementado

Classes: 1 evolução compatível · 2 complementação técnica · 3 mudança aprovada · 4 desvio não aprovado · 5 defeito · 6 documentação desatualizada · 7 não verificável.

| Aspecto | Planejado (Passo 02 / ADR) | Implementado | Divergência | Classe | Evidência |
|---|---|---|---|---|---|
| Estilo | monólito modular, hexagonal leve (ADR-001) | idem, 8 módulos + `shared` | — | — | §3, GATE-05 |
| Stack | Java 21/25 + Boot, versões a verificar (PEND-STACK-01) | Java 21, Boot 4.1.3, PG 17.12, React 19.3.1, Vite 8.4.0, TS 7.0.2, Playwright 1.65.1 | versões fixadas no Passo 05 | 1 | §4 |
| Módulos | `payments` com API própria | portas em `tickets.api.spi`, `payments` só implementa | inversão de dependência | 1 | §18 |
| Persistência | 5 tabelas, ocupação derivada (ADR-003); migrations por faixa de feature | 5 tabelas numa migration da FND; nenhuma migration de feature | esquema completo antecipado (CHG-002) | 1 | §7 |
| Autenticação | sessão + CSRF, API Key (ADR-008) | idem; login/logout em `AuthController` (não `formLogin`) | detalhe de implementação | 2 | HO-F01-001 |
| Autorização | dono no `WHERE`, 404 alheio | idem | — | — | §16 |
| Compra / concorrência | lock pessimista na linha do evento, `READ COMMITTED` (ADR-004) | idem, `lock_timeout` 5 s | — | — | §10 |
| Pagamentos assíncronos | `payment_jobs` + `@Scheduled` + `SKIP LOCKED` (ADR-005) | idem; resultado decidido na compra e guardado no job | — | — | §12 |
| Gateway: faixa rápida | 2–5 s (brief) | 2–4 s | subconjunto | 2 | §12 |
| Estados | `TicketLifecycle` + UPDATE condicional (ADR-006) | idem | — | — | §8 |
| Cancelamento | uma transação (ADR-007) | idem | — | — | §13 |
| Check-in | precedência R10, UPDATE condicional | idem; normalização do código (extra não contratual, O-3) | — | 2 | §14 |
| Indicadores | uma consulta (ADR-010) | idem | — | — | §15 |
| Seções da página de gestão | registro no agregador `featureRoutes.ts` | F05–F07 em `App.tsx` | desvio de plano por restrição de teste da F02 | 2 | HO-F05-001 |
| Infraestrutura | Compose, projeto por worktree, gates efêmeros (ADR-012) | idem | — | — | §5.4 |
| Testes | PG real, ArchUnit, Playwright, G1–G7 (ADR-011) | idem + GATE-16/17 | gates adicionados (concorrência, tempos oficiais) | 1 | §20 |
| Paralelismo | W4 em paralelo comprovado pelos PRs (PRD §24) | W4 sequencial na prática | critério do brief não atendido | **4** (BLK-006 aberto; NC registrada em [CHG-009](../changes/CHG-009-parallel-wave-w7.md)) | §21 |
| Documento principal | `architecture.md` 0.1.0 "sem brief", ADRs `Proposed` | brief presente, ADRs `Accepted` | cabeçalho e avisos defasados | 6 | corrigido no Passo 19 com nota |

Nenhum defeito de produto foi encontrado nesta reconciliação; nenhuma decisão histórica foi reescrita.
