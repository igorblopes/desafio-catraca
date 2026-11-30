# Catraca — Diagramas arquiteturais (C4)

> Diagramas C4 (níveis 1, 2 e 3) e grafo de dependências entre módulos do backend. É a **fonte de verdade visual** da arquitetura; as decisões que os justificam estão nos [ADRs](../adrs/README.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§5), com C4 e implantação conferidos no código.

> **Legenda de cores:** 🟦 Entrada (UI, HTTP) · 🟩 Domínio e serviços · 🟧 Processamento assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

> [!NOTE]
> Os diagramas usam `flowchart` com `subgraph` no lugar da sintaxe `C4Context` do Mermaid, porque esta renderiza de forma instável no GitHub. A semântica (pessoa, sistema, container, componente) segue o C4 Model.

---

## 1. Nível 1 — System Context

O diagrama mostra quem usa o Catraca e qual é a única dependência externa: o gateway de pagamento **simulado**.

```mermaid
flowchart TB
    VIS["Visitante<br/>pessoa não autenticada"]:::entrada
    PAR["Participante<br/>compra e possui ingressos"]:::entrada
    ORG["Organizador<br/>gerencia eventos, check-in e painel"]:::entrada
    PTN["Parceiro<br/>sistema externo que vende ingressos"]:::ext

    CAT["Catraca<br/>venda de ingressos para pequenos eventos"]:::proc

    GW["Gateway de pagamento simulado<br/>aprova ou recusa pelo final do cartão"]:::ext

    VIS -->|"navega na vitrine (HTTPS)"| CAT
    PAR -->|"cadastra-se, compra, vê seus ingressos (HTTPS)"| CAT
    ORG -->|"cria, publica, cancela, faz check-in, vê painel (HTTPS)"| CAT
    PTN -->|"API de parceiros JSON + chave (HTTPS)"| CAT
    CAT -->|"solicita autorização; resultado chega depois"| GW

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

**Pontos de atenção**

- O **gateway simulado** é desenhado como externo porque é uma fronteira de responsabilidade (decide o resultado do pagamento). Fisicamente ele roda **dentro** do backend como adaptador ([ADR-005](../adrs/ADR-005-async-payments.md)); se o brief fornecer um simulador pronto (OPEN-004), só o adaptador muda.
- O **Parceiro** é um sistema, não uma pessoa: autentica-se por chave, sem sessão ([ADR-008](../adrs/ADR-008-security.md)).

---

## 2. Nível 2 — Containers

> [!IMPORTANT]
> **Container C4 ≠ container Docker.** No C4, "container" é uma unidade executável ou de armazenamento (aplicação web, API, banco). A tabela após o diagrama mostra como cada container C4 vira (ou não) um container Docker.

```mermaid
flowchart LR
    U["Navegador<br/>Visitante, Participante, Organizador"]:::entrada
    P["Sistema do Parceiro"]:::ext

    subgraph CAT["Catraca"]
        WEB["Aplicação Web SPA<br/>React + TypeScript<br/>servida por Nginx"]:::entrada
        API["Backend API<br/>Java + Spring Boot<br/>monólito modular"]:::proc
        WRK["Worker de pagamentos<br/>agendador no mesmo processo do backend"]:::msg
        GWA["Adaptador do gateway simulado<br/>no mesmo processo"]:::ext
        DB[("PostgreSQL<br/>dados transacionais + fila payment_jobs")]:::dados
    end

    U -->|"HTTPS: páginas e /api/* (mesma origem)"| WEB
    WEB -->|"HTTP JSON + cookie de sessão (proxy reverso /api)"| API
    P -->|"HTTPS JSON /api/partner/* + chave"| WEB
    API -->|"JDBC: transações curtas"| DB
    WRK -->|"JDBC: FOR UPDATE SKIP LOCKED"| DB
    API -->|"valida cartão e obtém decisão simulada"| GWA
    WRK -->|"aplica resultado vencido"| API

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

| Container C4 | Tecnologia | Responsabilidade | Protocolo | Container Docker |
|---|---|---|---|---|
| 🟦 Aplicação Web | React + TypeScript (build estático) | Páginas públicas, autenticação, vitrine, área do participante e do organizador | HTTPS → Nginx | `web` (Nginx serve o build e faz proxy de `/api`) |
| 🟩 Backend API | Java + Spring Boot | Regras de negócio, autenticação, autorização, API de parceiros | HTTP/JSON | `api` |
| 🟧 Worker de pagamentos | `@Scheduled` no mesmo processo do backend | Processa `payment_jobs` vencidos | JDBC | **o mesmo** container `api` (não é container Docker separado) |
| 🟨 Adaptador do gateway simulado | Classe Java no módulo `payments` | Valida cartão e decide resultado e atraso | chamada em processo | **o mesmo** container `api` |
| 🟪 PostgreSQL | PostgreSQL | Fonte única de verdade; também guarda a fila de pagamentos | TCP 5432 | `db` (e `db-test` só nos gates) |

**Por que o parceiro passa pelo Nginx:** mantém uma única porta publicada e uma única origem. O contrato de rotas `/api/partner/*` não muda ([integration-contracts.md](integration-contracts.md#5-contrato-externo-obrigatório-api-de-parceiros)).

---

## 3. Nível 3 — Componentes do backend

O backend é um monólito com oito módulos de negócio e um núcleo compartilhado. Cada módulo tem três camadas leves: **adaptadores HTTP** (`web`), **serviços de aplicação + regras de domínio** (`application`/`domain`) e **persistência** (`persistence`). A API pública de cada módulo fica no pacote `api` ([ADR-009](../adrs/ADR-009-module-integration.md)).

```mermaid
flowchart TB
    subgraph HTTP["Adaptadores HTTP"]
        H1["identity.web<br/>login, logout, cadastro"]:::entrada
        H2["events.web<br/>organizador + vitrine"]:::entrada
        H3["tickets.web<br/>compra na vitrine, meus ingressos"]:::entrada
        H4["partnerapi.web<br/>/api/partner/*"]:::entrada
        H5["checkin.web"]:::entrada
        H6["cancellation.web"]:::entrada
        H7["dashboard.web"]:::entrada
    end

    subgraph APP["Serviços de aplicação e domínio"]
        S1["identity<br/>CurrentActor, PartnerAuthenticator"]:::proc
        S2["events<br/>EventService, EventLocks"]:::proc
        S3["tickets<br/>PurchaseService, TicketLifecycle"]:::proc
        S5["checkin<br/>CheckInService"]:::proc
        S6["cancellation<br/>EventCancellationService"]:::proc
        S7["dashboard<br/>DashboardQuery"]:::proc
    end

    subgraph ASYNC["Pagamentos"]
        W["payments<br/>PaymentWorker + PaymentResultProcessor"]:::msg
        G["payments<br/>SimulatedGateway"]:::ext
    end

    DB[("PostgreSQL")]:::dados

    H1 --> S1
    H2 --> S2
    H3 --> S3
    H4 --> S3
    H4 --> S2
    H5 --> S5
    H6 --> S6
    H7 --> S7
    S3 --> S2
    S3 -.->|"porta CardPolicy e PaymentScheduler"| G
    S5 --> S2
    S5 --> S3
    S6 --> S2
    S6 --> S3
    W --> S3
    W --> S2
    S2 --> DB
    S3 --> DB
    W --> DB
    S7 -->|"leitura agregada somente leitura"| DB

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

**Pontos de atenção**

- A seta tracejada `tickets → payments` é **inversão de dependência**: `tickets` declara as portas `CardPolicy` e `PaymentScheduler`, e `payments` as implementa. Em código, `payments` depende de `tickets`, nunca o contrário. Isso elimina o ciclo `tickets ↔ payments`.
- `identity` é usado por todos os adaptadores HTTP (omitido das setas para não poluir).
- `dashboard` é o **único** módulo autorizado a ler tabelas de outros módulos, e só com SQL de leitura ([ADR-010](../adrs/ADR-010-dashboard-consistency.md)).

---

## 4. Grafo de dependências entre módulos

Este é o grafo **permitido**. Qualquer seta fora dele é violação e deve ser barrada pelos testes de arquitetura ([testing-strategy.md](testing-strategy.md#7-testes-de-arquitetura)).

```mermaid
flowchart BT
    SH["shared<br/>Money, erros, ids, relógio"]:::infra
    ID["identity"]:::proc
    EV["events"]:::proc
    TK["tickets"]:::proc
    PY["payments"]:::msg
    PA["partnerapi"]:::entrada
    CI["checkin"]:::proc
    CA["cancellation"]:::proc
    DA["dashboard"]:::proc

    ID --> SH
    EV --> ID
    TK --> EV
    PY --> TK
    PY --> EV
    PA --> TK
    PA --> EV
    CI --> TK
    CI --> EV
    CA --> TK
    CA --> EV
    DA --> EV

    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
```

Leitura: a seta `A --> B` significa "A depende de B". O grafo é acíclico; `events` e `tickets` formam a base sobre a qual as demais capacidades se apoiam. Detalhes de cada módulo: [architecture.md §10](../architecture.md#10-organização-dos-módulos).

| Dependência que parece natural | Por que é proibida | Como é resolvida |
|---|---|---|
| `events → tickets` (para checar ocupação ao reduzir lotação) | Criaria ciclo com `tickets → events` | Porta `OccupancyQuery` declarada em `events`, implementada em `tickets` |
| `tickets → payments` (para agendar pagamento) | Ciclo com `payments → tickets` | Portas `CardPolicy` e `PaymentScheduler` declaradas em `tickets`, implementadas em `payments` |
| `events → cancellation` (cancelar a partir do módulo de eventos) | Ciclo e mistura de responsabilidades | `cancellation` orquestra `events` e `tickets` |
| `partnerapi → persistence` de qualquer módulo | Duplicaria regras da vitrine | `partnerapi` só chama `PurchaseService` e consultas públicas |
