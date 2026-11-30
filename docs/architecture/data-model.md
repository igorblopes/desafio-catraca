# Catraca — Modelo lógico de dados

> Transforma o modelo conceitual do [Passo 01](../requirements.md#12-modelo-conceitual-do-domínio) em um modelo lógico para PostgreSQL: entidades, atributos, tipos, chaves, restrições, índices, quem escreve e o ciclo de vida. **Não é schema executável**: as migrations serão escritas nas features. Decisão associada: [ADR-003](../adrs/ADR-003-data-persistence.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§7); o esquema executável é `backend/src/main/resources/db/migration/V1_001__base_schema.sql`.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

> [!WARNING]
> Os **nomes e tipos dos campos expostos no contrato da API de parceiros** dependem do brief, que não está disponível. Os nomes abaixo são **internos** (colunas). O mapeamento coluna → campo JSON do contrato fica **PENDENTE** e não pode alterar o contrato ([integration-contracts.md](integration-contracts.md#5-contrato-externo-obrigatório-api-de-parceiros)).

---

## 1. 🟪 Diagrama entidade-relacionamento

São cinco tabelas. O ER mostra que **o ingresso é o centro**: ele carrega o preço histórico, o canal, o status e o check-in, e é a partir dele que vagas, receita e indicadores são calculados.

```mermaid
erDiagram
    users ||--o{ events : "organiza (organizer_id)"
    users ||--o{ tickets : "possui (participant_id, opcional)"
    partner_credentials ||--o{ tickets : "vendeu (partner_id, opcional)"
    events ||--o{ tickets : "tem"
    tickets ||--|| payment_jobs : "é processado por"

    users {
        uuid id PK
        text email UK
        text password_hash
        text name
        text role "participant | organizer"
        timestamptz created_at
    }
    events {
        uuid id PK
        uuid organizer_id FK
        text name
        text venue
        timestamptz starts_at
        int capacity "maior que zero"
        bigint price_cents "maior que zero"
        text status "draft | published | cancelled"
        timestamptz published_at
        timestamptz cancelled_at
        timestamptz created_at
        timestamptz updated_at
    }
    tickets {
        uuid id PK
        text code UK "código global do ingresso"
        uuid event_id FK
        uuid participant_id FK "nulo em vendas por parceiro"
        uuid partner_id FK "nulo em vendas pela vitrine"
        text channel "storefront | partner"
        bigint price_cents "preço histórico"
        text buyer_email "só canal partner"
        text status "pending | confirmed | declined | cancelled | refunded"
        boolean checked_in
        timestamptz checked_in_at
        timestamptz created_at
        timestamptz status_changed_at
    }
    payment_jobs {
        uuid ticket_id PK
        text card_last4
        text simulated_outcome "approved | declined"
        timestamptz due_at
        text state "scheduled | done"
        int attempts
        timestamptz processed_at
        text result_note
    }
    partner_credentials {
        uuid id PK
        text name
        text key_hash UK
        boolean active
        timestamptz created_at
    }
```

---

## 2. Entidades

### 2.1 🟪 `users`

| Atributo | Tipo | Restrição | Observação |
|---|---|---|---|
| `id` | `uuid` | PK | Gerado pela aplicação |
| `email` | `text` | `UNIQUE` (normalizado em minúsculas) | Login |
| `password_hash` | `text` | `NOT NULL` | Hash com `DelegatingPasswordEncoder` (BCrypt por padrão); nunca a senha ([security.md](security.md#3-autenticação)) |
| `name` | `text` | `NOT NULL` | Dados pessoais mínimos |
| `role` | `text` | `CHECK (role IN ('participant','organizer'))` | Um papel por usuário |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | — |

- **Escrita:** módulo `identity` (cadastro de participante; organizadores via seed — **suposição**, ver OPEN-A01 em [architecture.md](../architecture.md#27-riscos-e-limitações)).
- **Ciclo de vida:** criado e nunca removido no MVP.
- **Índices:** o `UNIQUE` de `email` já basta.

### 2.2 🟪 `events`

| Atributo | Tipo | Restrição | Observação |
|---|---|---|---|
| `id` | `uuid` | PK | Usado na URL própria da página de gestão e em `/api/partner/events/{eventId}` |
| `organizer_id` | `uuid` | FK → `users.id`, `NOT NULL` | **Dono** do evento; base do isolamento (R13) |
| `name`, `venue` | `text` | `NOT NULL` | Campos do evento definidos pela R01 (sem descrição) |
| `starts_at` | `timestamptz` | `NOT NULL` | Instante absoluto em UTC; validação "não pode estar no passado" na aplicação ao criar/editar |
| `capacity` | `integer` | `CHECK (capacity > 0)` | Lotação |
| `price_cents` | `bigint` | `CHECK (price_cents > 0)` | Preço **vigente**, em centavos (R01) |
| `status` | `text` | `CHECK (status IN ('draft','published','cancelled'))` | Valores internos propostos; o brief não define contrato público para eles |
| `published_at`, `cancelled_at` | `timestamptz` | `cancelled_at` não nulo ⇔ `status='cancelled'` (CHECK) | Auditoria |
| `created_at`, `updated_at` | `timestamptz` | — | — |

- **Escrita:** somente `events` (criar, editar, alterar lotação/preço, publicar) e `cancellation` (via operação `EventCancellation` exposta por `events`, que é a única que grava `status='cancelled'`).
- **Ciclo de vida:** `draft → published → cancelled` ([architecture.md §15](../architecture.md#15-máquinas-de-estados)).
- **Índices:** `(organizer_id)` para a lista do organizador; `(status, starts_at)` para vitrine e `GET /api/partner/events`.
- **Ponto de serialização:** a linha do evento é o lock usado por todas as operações que dependem da lotação ou do estado do evento ([concurrency.md](concurrency.md)).

### 2.3 🟪 `tickets`

| Atributo | Tipo | Restrição | Observação |
|---|---|---|---|
| `id` | `uuid` | PK | Usado em `GET /api/partner/tickets/{ticketId}` (o brief deixa o formato livre; texto) |
| `code` | `text` | `UNIQUE` global, `NOT NULL` | Código apresentado no check-in. 8 caracteres base32 (Crockford) aleatórios; `ticketId` e código são valores distintos, como no exemplo do brief. |
| `event_id` | `uuid` | FK → `events.id`, `NOT NULL` | — |
| `participant_id` | `uuid` | FK → `users.id`, **nulo** | Preenchido em compras pela vitrine |
| `partner_id` | `uuid` | FK → `partner_credentials.id`, **nulo** | Preenchido em compras pela API |
| `channel` | `text` | `CHECK (channel IN ('storefront','partner'))` | Canal de venda |
| — | — | `CHECK ((channel='storefront' AND participant_id IS NOT NULL AND partner_id IS NULL) OR (channel='partner' AND partner_id IS NOT NULL))` | Coerência do canal |
| `price_cents` | `bigint` | `NOT NULL`, `CHECK (price_cents > 0)` | **Preço histórico**: copiado de `events.price_cents` dentro da transação de compra, nunca atualizado |
| `buyer_email` | `text` | nulo na vitrine; obrigatório no canal `partner` | E-mail do comprador pela API (DEC-05, criado na FND) |
| `status` | `text` | `CHECK (status IN ('pending','confirmed','declined','cancelled','refunded'))` | Valores literais obrigatórios |
| `checked_in` | `boolean` | `NOT NULL DEFAULT false` | **Independente** do status |
| `checked_in_at` | `timestamptz` | `CHECK (checked_in = (checked_in_at IS NOT NULL))` | — |
| — | — | `CHECK (NOT checked_in OR status IN ('confirmed','refunded','cancelled'))` | Check-in só pode ter ocorrido com `confirmed`; depois o evento pode ser cancelado (OPEN-012) |
| `created_at`, `status_changed_at` | `timestamptz` | — | — |

- **Dados do comprador em vendas por parceiro** (nome, e-mail, documento?): **PENDENTE (contrato do brief)**. Nenhuma coluna foi criada para não inventar campos; quando o contrato for lido, as colunas entram na migration da feature da API.
- **Escrita:** **somente** `tickets.TicketLifecycle` (criar `pending`, confirmar, recusar, cancelar por evento, marcar check-in). Nenhum outro módulo emite `UPDATE tickets` ([ADR-006](../adrs/ADR-006-state-machine.md)).
- **Índices:**
  - `(event_id, status)` — contagem de ocupação dentro do lock e agregados do painel.
  - `(participant_id, created_at DESC)` — "Meus ingressos".
  - `UNIQUE (code)` — check-in.
- **Ciclo de vida:** [architecture.md §15](../architecture.md#15-máquinas-de-estados). Nunca removido.

**Por que não existe tabela `purchases`.** O fluxo oficial conta respostas por compra (30 compras → 5 × 202), o que indica **um ingresso por compra**. Uma tabela separada só duplicaria preço e canal. Se o brief mostrar compra com quantidade > 1 (OPEN-007), a tabela `purchases` é introduzida e `tickets` ganha `purchase_id`; o protocolo de lock não muda.

### 2.4 🟧 `payment_jobs`

| Atributo | Tipo | Restrição | Observação |
|---|---|---|---|
| `ticket_id` | `uuid` | PK e FK → `tickets.id` | Um job por ingresso: **impede duplicidade** de agendamento |
| `card_last4` | `char(4)` | `NOT NULL` | Somente os 4 últimos dígitos (suficiente para o comportamento simulado) |
| `simulated_outcome` | `text` | `CHECK (IN ('approved','declined'))` | Decidido pelo adaptador do gateway no momento da compra |
| `due_at` | `timestamptz` | `NOT NULL` | Instante em que o "gateway responde" (compra + atraso sorteado no intervalo) |
| `state` | `text` | `CHECK (IN ('scheduled','done'))` | — |
| `attempts` | `integer` | `DEFAULT 0` | Incrementado a cada tentativa com erro técnico |
| `processed_at` | `timestamptz` | nulo até `done` | — |
| `result_note` | `text` | — | `applied_confirmed`, `applied_declined`, `ignored_not_pending` (resposta tardia) |

- **Escrita:** inserida por `payments.PaymentScheduler` **na mesma transação da compra** (sem dual write); atualizada só pelo `PaymentWorker`.
- **Índice parcial:** `(due_at) WHERE state = 'scheduled'` — a fila fica pequena mesmo com histórico grande.
- **Número completo do cartão:** **não é persistido**, nem em log ([security.md](security.md#8-dados-sensíveis-e-logs)).

### 2.5 🟨 `partner_credentials`

| Atributo | Tipo | Restrição | Observação |
|---|---|---|---|
| `id` | `uuid` | PK | Identifica o parceiro vendedor no ingresso |
| `name` | `text` | `NOT NULL` | — |
| `key_hash` | `text` | `UNIQUE` | SHA-256 da chave (chave de alta entropia não precisa de hash lento) |
| `active` | `boolean` | `DEFAULT true` | Permite revogar |

- **Justificativa:** o ingresso precisa saber **qual** parceiro vendeu (canal + rastreabilidade) e a chave não deve ficar em texto puro. Alternativa mais simples (chave única em variável de ambiente) é aceitável se o brief disser que há **um** parceiro; ver [ADR-008](../adrs/ADR-008-security.md).
- **Escrita:** seed (desenvolvimento) — não há tela de gestão de parceiros no escopo conhecido.

---

## 3. Persistido × calculado

| Informação | Forma | Fonte de verdade | Motivo |
|---|---|---|---|
| Preço histórico | **Persistido** em `tickets.price_cents` | o próprio ingresso | Invariante INV-008: não pode depender do preço atual |
| Vagas ocupadas | **Calculado**: `count(*) WHERE status IN ('pending','confirmed')` | `tickets` | Sem contador que possa divergir (ver §4) |
| Vagas disponíveis | **Calculado**: `0` se `cancelled`, senão `capacity − ocupadas` | `events` + `tickets` | R12 |
| Receita | **Calculado**: `sum(price_cents) WHERE status='confirmed'` | `tickets` | R12, INV-012 |
| Check-ins | **Calculado**: `count WHERE status='confirmed' AND checked_in` | `tickets` | R12 |
| Status do ingresso | **Persistido** | `tickets.status` | Máquina de estados |
| Resultado do pagamento | **Persistido** (`simulated_outcome`, `due_at`) | `payment_jobs` | Recuperação após reinício |

## 4. Ocupação derivada × contador persistido

| Critério | 🟩 Derivada (`count` sob lock do evento) | 🟥 Contador `events.occupied_seats` |
|---|---|---|
| Fonte de verdade | Uma só: os ingressos | Duas: contador e ingressos |
| Risco de divergência | Nenhum | Toda transição que libera vaga (recusa, cancelamento) precisa decrementar; um caminho esquecido = vaga presa ou overbooking |
| Custo por compra | `count` indexado em `(event_id, status)`; eventos pequenos | `UPDATE` O(1) |
| Concorrência | Exige lock da linha do evento | `UPDATE ... WHERE occupied < capacity` é atômico sem lock explícito |
| Facilidade para agentes | Alta: nenhum invariante extra | Baixa: regra "sempre atualize o contador" espalhada por 4 módulos |

**Decisão:** ocupação **derivada**. O lock da linha do evento já é necessário por outros motivos (alteração de lotação e preço, cancelamento), então o ganho do contador seria só de performance, irrelevante para eventos pequenos. Revisar se eventos passarem de dezenas de milhares de ingressos ([ADR-003](../adrs/ADR-003-data-persistence.md)).

## 5. Decisões de representação

| Tema | Decisão | Motivo |
|---|---|---|
| Dinheiro | `bigint` em centavos; `Money` imutável no domínio; nunca `float`/`double` | Sem erro de arredondamento; soma exata no painel (R$ 350,00 = `35000`) |
| Data do evento | `timestamptz` (UTC); exibição no fuso do navegador. Fuso oficial de exibição: **PENDENTE (brief)** | Comparação "no passado" sem ambiguidade |
| Status × check-in | Colunas separadas | Exigido: check-in não altera status (INV-015) |
| Organizador dono | `events.organizer_id` obrigatório | Toda consulta do organizador filtra por ele |
| Participante opcional | `tickets.participant_id` nulo para canal `partner` | Venda por API não tem conta de participante |
| Canal | `tickets.channel` + `partner_id` | Painel e auditoria por canal |
| Código global | `UNIQUE (code)` | Check-in por código, sem colisão entre eventos |
| Chaves | `uuid` gerado na aplicação | Não expõe volume, evita enumeração (IDOR) |
| Enums | `text` + `CHECK` (não `CREATE TYPE`) | Migrations mais simples de evoluir em paralelo |
