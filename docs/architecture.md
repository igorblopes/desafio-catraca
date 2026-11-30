# Catraca — Arquitetura técnica (Passo 02)

> Ponto de entrada de toda a documentação arquitetural do Catraca: estilo, stack, módulos, dados, concorrência, pagamentos assíncronos, estados, cancelamento, check-in, painel, segurança, contratos, frontend, testes, observabilidade, infraestrutura e desenvolvimento por agentes. Os detalhes moram nos documentos de [architecture/](architecture/) e as decisões nos [ADRs](adrs/README.md); este arquivo resume e aponta para eles.

> **Legenda de cores:** 🟦 Entrada (UI, HTTP) · 🟩 Domínio e serviços · 🟧 Processamento assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

> [!IMPORTANT]
> **Situação em 2026-11-30 (Passo 19).** Este documento registra a arquitetura **planejada** no Passo 02 e é mantido como histórico. O brief existe desde 2026-11-29 ([docs/brief.md](brief.md), reconciliado pelo [CHG-002](changes/CHG-002-brief-reconciliation.md)) e os ADR-001..012 estão `Accepted` ([CHG-001](changes/CHG-001-accept-adrs.md)): os avisos "sem o brief", "PENDENTE" e "`Proposed`" abaixo descrevem a situação de 2026-11-28. A arquitetura **implementada**, verificada no código da `main` com F01–F07 integradas, está em **[architecture/as-built.md](architecture/as-built.md)**, que também reconcilia planejado × implementado ([§24](architecture/as-built.md#24-reconciliação-planejado--implementado)).

> [!WARNING]
> **(Histórico, 2026-11-28) Arquitetura produzida sem o brief original.** O brief *"Catraca: do brief ao produto em modo agente"* não existe no repositório (verificado em 2026-11-28: `docs/` contém apenas `requirements.md`). Esta versão se baseia em [requirements.md](requirements.md) v0.1.0-parcial e no **texto da instrução do Passo 02** (doravante **[P02]**), que cita conteúdos do brief (R07, R10–R13, gateway, rotas e erros da API de parceiros, fluxo de concorrência). Tudo o que depende do texto literal do brief está marcado como **PENDENTE** e nada foi inventado. Ver [§4.3](#43-divergências-e-complementos-em-relação-ao-passo-01).

---

## 1. Identificação e versionamento

| Campo | Valor |
|---|---|
| Projeto | Catraca |
| Documento | `docs/architecture.md` (+ `docs/architecture/*`, `docs/adrs/*`) |
| Etapa | Passo 02 — Definição da arquitetura e decisões técnicas |
| Versão | 0.1.0 |
| Data | 2026-11-28 |
| Autor | Agente arquiteto (Claude), a pedido de Igor |
| Status | **PARCIALMENTE CONCLUÍDO** — todos os ADRs `Proposed`; pendências do brief |
| Entradas | [requirements.md](requirements.md) v0.1.0-parcial; texto do Passo 02 [P02] |
| Próxima revisão | Quando o brief for adicionado (sugestão: `docs/brief.md`) e após revisão humana dos ADRs |

| Versão | Data | Mudança |
|---|---|---|
| 0.1.0 | 2026-11-28 | Primeira versão completa da estrutura; contrato da API e mensagens literais pendentes |
| 0.1.1 | 2026-11-30 | Passo 19: nota de situação e link para a arquitetura implementada ([as-built.md](architecture/as-built.md)); conteúdo do Passo 02 preservado sem reescrita |

### 1.1 Mapa da documentação

| Documento | Para quê | Quando ler |
|---|---|---|
| **[architecture/as-built.md](architecture/as-built.md)** (Passo 19) | **Arquitetura implementada e verificada**: stack real, C4, implantação, persistência, R07, gateway, cancelamento, segurança, API, testes, reconciliação | **Primeiro**, para saber o que existe |
| [architecture/diagrams.md](architecture/diagrams.md) | C4 níveis 1–3 e grafo de módulos | Primeiro contato |
| [architecture/data-model.md](architecture/data-model.md) | Modelo lógico, ER, persistido × calculado | Ao escrever migrations |
| [architecture/concurrency.md](architecture/concurrency.md) | Protocolo de locks, interleavings, R07 | Ao mexer em compra, lotação, check-in, cancelamento |
| [architecture/transaction-boundaries.md](architecture/transaction-boundaries.md) | O que é atômico em cada operação | Ao implementar qualquer escrita |
| [architecture/async-processing.md](architecture/async-processing.md) | Gateway simulado, worker, cancelamento | Ao mexer em pagamentos ou cancelamento |
| [architecture/security.md](architecture/security.md) | Autenticação, autorização, threat model | Ao criar rotas |
| [architecture/integration-contracts.md](architecture/integration-contracts.md) | Contratos internos e limites da API de parceiros | Ao integrar módulos |
| [architecture/testing-strategy.md](architecture/testing-strategy.md) | Níveis de teste, matriz risco × teste, gates | Ao planejar specs e avaliação |
| [architecture/architecture-review.md](architecture/architecture-review.md) | 12 cenários críticos e lacunas | Revisão humana |
| [adrs/README.md](adrs/README.md) | Índice das decisões | Sempre que uma decisão for questionada |

---

## 2. Resumo executivo

O Catraca será um **monólito modular** em **Java + Spring Boot** com **PostgreSQL**, um **SPA React + TypeScript** servido por **Nginx** na mesma origem, e tudo executado por **Docker Compose**. A integridade vem de três mecanismos simples aplicados de forma uniforme:

1. **A linha do evento é o ponto de serialização** (`SELECT ... FOR UPDATE`/`FOR SHARE`, isolamento `READ COMMITTED`): compras, alterações de lotação/preço, cancelamento, resultados de pagamento e check-in seguem um único protocolo de locks. Isso garante R07 (5 × 202 e 25 × 409 no fluxo oficial).
2. **Transições de ingresso condicionais e centralizadas** (`UPDATE ... WHERE status = esperado` num único componente): respostas tardias e duplicadas do gateway não reativam ingressos; check-in libera a entrada uma vez só.
3. **Indicadores derivados de uma única fonte** (os ingressos), calculados por uma consulta: receita só soma `confirmed` pelo preço histórico.

Pagamentos são assíncronos via **fila persistida no banco** (`payment_jobs`, gravada na mesma transação da compra) e processados por um worker no próprio backend. O cancelamento transiciona evento e ingressos **numa única transação**. Complexidade estimada: **baixa a média**; nenhum broker, microserviço, CQRS ou Event Sourcing.

---

## 3. Objetivos arquiteturais

| Objetivo | Como a arquitetura responde |
|---|---|
| Preservar invariantes de negócio | Protocolo de locks + transições condicionais + `CHECK` no banco |
| Clareza de responsabilidades | 8 módulos com API pública explícita ([§10](#10-organização-dos-módulos)) |
| Baixo acoplamento | Grafo acíclico verificado por ArchUnit |
| Consistência transacional | Um banco, transações ACID curtas |
| Desenvolvimento paralelo | Fundação compartilhada + contratos estáveis + projetos Compose isolados |
| Testabilidade | Gateway configurável, banco real em container, `Clock` injetável |
| Rastreabilidade | IDs ASR/ADR/INV/R nos documentos e nos testes |
| Simplicidade operacional | 3 containers (+ 3 só para testes) |
| Compreensão por agentes independentes | Documentos com fonte de verdade única e regras explícitas |

---

## 4. Restrições

### 4.1 Restrições indicadas ([P02])

- Ambiente do avaliador: **Linux ou macOS, Docker, Git e Node.js LTS**. Outros runtimes só dentro de containers; o avaliador não instala Java, Maven nem PostgreSQL.
- Esforço de referência: **8 a 12 horas**.
- Contrato da API de parceiros **fixo** ([§20](#20-contratos-de-integração)).
- Status literais dos ingressos: `pending`, `confirmed`, `declined`, `cancelled`, `refunded`.
- Nenhuma transação aberta aguardando o gateway.
- Sem microserviços, brokers, Kubernetes, CQRS ou Event Sourcing sem necessidade demonstrada.

### 4.2 Restrições desta etapa

Não implementar código, migrations executáveis, Docker Compose, autenticação, PRD ou specs (cumprido: só documentos foram criados).

### 4.3 Divergências e complementos em relação ao Passo 01

O [P02] traz informações atribuídas ao brief que o `requirements.md` marcava como PENDENTE ou Em aberto. **O `requirements.md` não foi alterado** (é artefato de entrada); as diferenças ficam registradas aqui para a revisão v1.0 dele.

| Tema | requirements.md (P01) | [P02] | Tratamento nesta arquitetura |
|---|---|---|---|
| Transições no cancelamento | OPEN-008 | `pending→cancelled`, `confirmed→refunded` | Adotado |
| Cancelar rascunho | OPEN-011 | "permitido para eventos publicados" | Só `published` pode ser cancelado; rascunho: **pendente de confirmação** |
| Gateway | Finais e intervalos PENDENTE | Tabela 0001–0004 + outros | Adotado |
| Cartão inválido | OPEN-013 | Rejeitado antes de criar o ingresso | Adotado (422, nenhum ingresso) |
| API de parceiros | Tudo PENDENTE | 3 rotas, 202, 401/422/404/409 com precedência, 404 `ticket_not_found` | Adotado; campos/cabeçalhos seguem PENDENTES |
| Visibilidade de ingressos pelo parceiro | OPEN-005 | Qualquer canal | Adotado |
| Fluxo oficial de concorrência | PENDENTE | 2 rodadas, lotação 5, 30 compras, 5 × 202 / 25 × 409 | Adotado |
| Precedência do check-in (R10) | PENDENTE | 5 níveis; mensagem alternativa "Evento cancelado" | Adotado; demais mensagens literais PENDENTES |
| Indicadores (R12) | RF-028 PENDENTE | 6 indicadores definidos | Adotado |
| Cadastro | OPEN-001/002 | "Cadastro de participantes", "Autenticação de organizadores", logout | Participante se cadastra; organizador vem da seed (**suposição**) |
| Estados do evento | Rascunho/Publicado/Cancelado | `draft/published/cancelled` como proposta interna | Adotado |
| Ambiente e esforço | PENDENTE | Linux/macOS, Docker, Git, Node LTS; 8–12 h | Adotado |

---

## 5. Direcionadores arquiteturais

| ID | Nome | Origem | Impacto | Risco de decisão inadequada | Validação |
|---|---|---|---|---|---|
| ASR-001 | Proibição de venda acima da lotação | R07 [P02]; INV-001, RNF-006 | Ponto de serialização por evento; ocupação derivada | Overbooking (falha histórica F1) | CONC-01/02 |
| ASR-002 | Compras simultâneas por canais diferentes | INV-013, RF-021 | Serviço de compra único | Regras divergentes por canal | CONC-03 |
| ASR-003 | Reserva imediata de vagas | INV-002, [P02] 7.9 | Ingresso `pending` criado na transação da compra | Vaga não reservada durante o pagamento | Integração T-01 |
| ASR-004 | Resposta assíncrona do gateway | RF-018, [P02] 7.9 | Fila persistida + worker | Transação presa; perda de pagamentos | ASYNC-01..03, 05 |
| ASR-005 | Cancelamento irreversível | R11 [P02]; INV-004..006 | Transação única; estado terminal | Venda/check-in em evento cancelado (F2) | Integração, E2E |
| ASR-006 | Proteção contra respostas tardias | R11; INV-007 | UPDATE condicional + lock compartilhado | Reativação de ingresso; receita errada | ASYNC-04, CONC-06 |
| ASR-007 | Preservação do preço histórico | INV-008 | Preço copiado sob lock | Receita recalculada | Integração |
| ASR-008 | Check-in com utilização única | R10 [P02]; INV-009, 010 | UPDATE condicional; precedência | Entrada dupla | CONC-05 |
| ASR-009 | Isolamento entre organizadores | R13 [P02]; INV-011, 014 | Dono no `WHERE`; 404 | IDOR/BOLA | AUTHZ-01..03 |
| ASR-010 | Consistência dos indicadores | R12 [P02]; INV-012 | Consulta única sobre `tickets` | Estornos como receita (F3) | Cenário R$ 350 |
| ASR-011 | Contrato fixo da API de parceiros | [P02] 7.15; RF-020 | DTOs e mapeador de erros próprios | Quebra do contrato | Testes de contrato literais |
| ASR-012 | Ambiente reproduzível | RE-009..011 | Compose, seed idempotente, comandos únicos | Avaliador não consegue subir | G6 |
| ASR-013 | Desenvolvimento paralelo por agentes | RE-013..016 | Módulos, portas, fundação, projetos Compose isolados | Conflitos de merge, ciclos | ArchUnit; histórico git |
| ASR-014 | Avaliação independente | RE-017, RE-018 | Gates reproduzíveis em containers | Avaliação dependente do implementador | Execução pelo avaliador |

---

## 6. Estilo arquitetural escolhido

**Monólito modular** com arquitetura hexagonal **leve** dentro de cada módulo (`web` → `application`/`domain` → `persistence`; portas só onde quebram ciclos ou isolam o gateway). Microserviços rejeitados por quebrarem a atomicidade de que os invariantes dependem. Decisão: [ADR-001](adrs/ADR-001-architecture-style.md).

## 7. Stack tecnológica

| Componente | Escolha |
|---|---|
| Backend | Java 21 LTS (ou 25 LTS) + Spring Boot (linha estável corrente) |
| Persistência | Spring JDBC (`JdbcClient`) com SQL explícito |
| Banco | PostgreSQL 17.x |
| Migrações | Flyway |
| Autenticação | Spring Security (sessão + CSRF; API Key para parceiros) |
| Assíncrono | `@Scheduled` + tabela `payment_jobs` (`SKIP LOCKED`) |
| Frontend | React + TypeScript + Vite + React Router; `fetch` |
| Servidor web | Nginx (estático + proxy `/api`) |
| Testes | JUnit 5, AssertJ, ArchUnit, Spring Boot Test + PostgreSQL do Compose, Playwright |
| Infra | Docker Compose v2; comandos via scripts `npm` |
| CI | GitHub Actions com os mesmos comandos |

Versões **não verificadas** nesta sessão: pendência PEND-STACK-01 da inicialização. Justificativas e alternativas: [ADR-002](adrs/ADR-002-technology-stack.md).

## 8. Visão geral do sistema

```mermaid
flowchart LR
    U["Navegador"]:::entrada --> N["Nginx + SPA React"]:::entrada
    P["Parceiro"]:::ext --> N
    N -->|"/api"| A["Backend Spring Boot<br/>8 módulos"]:::proc
    A --> D[("PostgreSQL")]:::dados
    W["Worker de pagamentos<br/>mesmo processo"]:::msg --> D
    A -.-> G["Gateway simulado<br/>adaptador interno"]:::ext

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

Fluxo principal: o organizador cria e publica o evento → participante (vitrine) ou parceiro (API) compra → o ingresso nasce `pending` e ocupa a vaga → o worker aplica o resultado simulado (`confirmed`/`declined`) → o organizador faz check-in e acompanha o painel → se o evento for cancelado, os ingressos viram `cancelled`/`refunded` no mesmo commit.

## 9. Diagramas arquiteturais

Fonte de verdade: [architecture/diagrams.md](architecture/diagrams.md) — C4 nível 1 (contexto), nível 2 (containers, com a distinção container C4 × container Docker), nível 3 (componentes do backend) e grafo de dependências entre módulos. Diagramas de sequência estão junto de cada assunto: [concurrency.md](architecture/concurrency.md), [async-processing.md](architecture/async-processing.md).

---

## 10. Organização dos módulos

Pacote raiz proposto: `br.com.catraca` (nome a confirmar na inicialização). Estrutura de cada módulo:

```text
<modulo>/
├── api/            # contratos públicos: interfaces e records (único pacote visível a outros módulos)
│   └── spi/        # portas que o módulo declara para outros implementarem (quando houver)
├── application/    # serviços de aplicação (transações)
├── domain/         # regras puras: transições, validações, Money
├── persistence/    # SQL (JdbcClient) das tabelas do próprio módulo
└── web/            # controllers e DTOs HTTP
```

| Módulo | Responsabilidade | Entidades (escrita) | Operações expostas (`api`) | Consome | Pode depender de | Proibido depender de | Transições de estado | Fronteiras transacionais |
|---|---|---|---|---|---|---|---|---|
| ⬜ `shared` | `Money`, ids, `Clock`, modelo de erro, utilitários de transação | — | tipos | — | nada | qualquer módulo | — | — |
| 🟩 `identity` | Cadastro de participante, login/logout, papéis, autenticação de parceiro | `users`, `partner_credentials` | `CurrentActor`, `PartnerAuthenticator` | — | `shared` | todos os de negócio | — | T-15 |
| 🟩 `events` | Gestão de eventos (CRUD, publicação, lotação, preço), vitrine, lock do evento | `events` | `EventQueries`, `EventLocks`, `EventCancellation` (só para `cancellation`); declara `spi.OccupancyQuery` | ocupação via porta | `identity`, `shared` | `tickets`, `payments`, `cancellation`, `checkin`, `dashboard`, `partnerapi` | `draft→published`; `published→cancelled` só via `EventCancellation` | T-08, T-09, T-14 |
| 🟩 `tickets` | Compra (ambos os canais), ingressos, ciclo de vida, ocupação | `tickets` | `PurchaseService`, `TicketQueries`, `TicketLifecycle`; implementa `OccupancyQuery`; declara `spi.CardPolicy`, `spi.PaymentScheduler` | `EventLocks`, portas de pagamento | `events`, `identity`, `shared` | `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` | **todas** as transições de ingresso e o check-in | T-01..T-04 |
| 🟧 `payments` | Gateway simulado, agendamento, worker, aplicação do resultado | `payment_jobs` | implementa `CardPolicy`, `PaymentScheduler`; `PaymentResultProcessor` | `TicketLifecycle`, `EventLocks` | `tickets`, `events`, `shared` | `partnerapi`, `checkin`, `cancellation`, `dashboard` | dispara `pending→confirmed/declined` via `TicketLifecycle` | T-05, T-06 |
| 🟦 `partnerapi` | Adaptador HTTP do contrato fixo `/api/partner/*` | — | — (só HTTP) | `PartnerAuthenticator`, `EventQueries`, `PurchaseService`, `TicketQueries` | `identity`, `events`, `tickets`, `shared` | persistência de qualquer módulo; `payments` | nenhuma diretamente | usa T-01 |
| 🟩 `checkin` | Validação de entrada com precedência R10 | — | `CheckInService` | `EventLocks`, `TicketQueries`, `TicketLifecycle.markCheckedIn` | `events`, `tickets`, `identity`, `shared` | `payments`, `cancellation`, `dashboard` | dispara `checked_in=true` | T-10 |
| 🟩 `cancellation` | Cancelamento de evento e transição em lote | — | `EventCancellationService` | `EventLocks`, `EventCancellation`, `TicketLifecycle.cancelAllForEvent` | `events`, `tickets`, `identity`, `shared` | `payments`, `checkin`, `dashboard` | dispara `published→cancelled` e o lote de ingressos | T-11..T-13 |
| 🟩 `dashboard` | Indicadores R12 | — (somente leitura) | `DashboardQuery` | leitura SQL de `events` e `tickets` | `events` (dono), `identity`, `shared` | escrita em qualquer tabela | nenhuma | leitura `READ ONLY` |

**Colaboração sem acesso a dados internos:** módulos só chamam o pacote `api` dos outros; a única escrita em `tickets` passa por `TicketLifecycle`; a única escrita em `events.status='cancelled'` passa por `EventCancellation`. Detalhes de cada contrato: [integration-contracts.md](architecture/integration-contracts.md).

**Gestão de eventos antes da compra:** `events` declara a porta `OccupancyQuery`; `tickets` a implementa com um `count` sobre a tabela `tickets`, entregue na **fundação compartilhada**. F02 funciona antes de F03 (contagem 0 ou ingressos de fixture) — [integration-contracts.md §3](architecture/integration-contracts.md#3-fronteira-events--tickets-gestão-antes-da-compra).

**Viabilidade das features preliminares:** F01–F07 mapeiam 1:1 para `identity`, `events`, `tickets`+`payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard`. F03 concentra dois módulos (compra e pagamento), o que é coerente porque a compra só faz sentido com o agendamento do pagamento. A formalização das features e waves é do PRD.

---

## 11. Modelo de dados

Cinco tabelas: `users`, `events`, `tickets`, `payment_jobs`, `partner_credentials`. Ocupação, vagas disponíveis, receita e check-ins são **calculados** a partir de `tickets`; o preço histórico é gravado no ingresso; `status` e `checked_in` são independentes; dinheiro em centavos (`bigint`). Fonte de verdade: [data-model.md](architecture/data-model.md); decisão: [ADR-003](adrs/ADR-003-data-persistence.md).

## 12. Fronteiras transacionais

As 13 operações exigidas (mais criação/edição de evento e cadastro) estão em [transaction-boundaries.md](architecture/transaction-boundaries.md). Regra central: **nenhuma transação espera o gateway**; compra = lock + contagem + ingresso + job num commit; cancelamento = evento + todos os ingressos num commit.

## 13. Controle de concorrência

Lock pessimista na linha do evento (`FOR UPDATE` para mudanças de ocupação/estado, `FOR SHARE` para resultado de pagamento e check-in), ocupação derivada contada **após** o lock, `READ COMMITTED` obrigatório, ordem `events → tickets`, `lock_timeout` 5 s, esgotado como resultado de negócio (409, nunca 500). Fonte de verdade: [concurrency.md](architecture/concurrency.md); decisão: [ADR-004](adrs/ADR-004-concurrency-control.md).

## 14. Processamento assíncrono

`SimulatedGateway` decide resultado e atraso antes da transação; a compra grava ingresso `pending` + `payment_job` (`due_at`) no mesmo commit (sem dual write); `PaymentWorker` (`@Scheduled`, 500 ms) processa jobs vencidos com `SKIP LOCKED`, aplicando o resultado com UPDATE condicional. Atrasos oficiais por padrão; reduzidos só no perfil `test`. Fonte de verdade: [async-processing.md](architecture/async-processing.md); decisão: [ADR-005](adrs/ADR-005-async-payments.md).

---

## 15. Máquinas de estados

### 15.1 Evento (representação interna proposta)

```mermaid
stateDiagram-v2
    [*] --> draft: criar
    draft --> published: publicar
    published --> cancelled: cancelar
    cancelled --> [*]
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class draft,published proc
    class cancelled risco
```

| De | Operação | Para | Responsável | Pré-condições | Efeitos |
|---|---|---|---|---|---|
| — | criar | `draft` | `events` | organizador; dados válidos; `starts_at` futuro | — |
| `draft` | publicar | `published` | `events` | dono | aparece na vitrine e em `GET /api/partner/events` |
| `published` | cancelar | `cancelled` | `cancellation` via `EventCancellation` | dono | vagas = 0; ingressos transicionados no mesmo commit |
| `draft` | editar | `draft` | `events` | dono | — |
| `published` | editar / lotação / preço | `published` | `events` | dono; lotação ≥ ocupadas | — |

**Proibidas:** qualquer saída de `cancelled` (editar, publicar, alterar lotação/preço); `published → draft`; `draft → cancelled` (**pendente de confirmação no brief**). **Terminal:** `cancelled`.

### 15.2 Ingresso (valores literais)

```mermaid
stateDiagram-v2
    [*] --> pending: compra aceita
    pending --> confirmed: pagamento aprovado
    pending --> declined: pagamento recusado
    pending --> cancelled: evento cancelado
    confirmed --> refunded: evento cancelado
    declined --> [*]
    cancelled --> [*]
    refunded --> [*]
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class pending msg
    class confirmed proc
    class declined,cancelled,refunded risco
```

### 15.3 Matriz de transições

Linhas = estado atual; colunas = gatilho. ✅ = transição (destino); — = sem efeito (0 linhas, registrado como ignorado); ❌ = proibido.

| Estado \ Gatilho | Aprovação | Recusa | Cancelamento do evento | Check-in |
|---|---|---|---|---|
| `pending` | ✅ `confirmed` | ✅ `declined` | ✅ `cancelled` | ❌ "não confirmado" |
| `confirmed` | — (duplicado) | — | ✅ `refunded` | ✅ `checked_in=true`, status inalterado (uma vez) |
| `declined` | — | — | — (não ocupa vaga, fica `declined`) | ❌ |
| `cancelled` | — (**tardia**) | — (tardia) | — | ❌ "Evento cancelado" (precedência 2) |
| `refunded` | — (tardia) | — | — | ❌ "Evento cancelado" |

| Aspecto | Regra |
|---|---|
| Terminais | `declined`, `cancelled`, `refunded` |
| Responsável | `tickets.TicketLifecycle` é a **única** escrita; gatilhos vêm de `tickets` (criação), `payments` (aprovação/recusa), `cancellation` (lote), `checkin` (check-in) |
| Atomicidade | `UPDATE ... SET status = destino WHERE id = ? AND status = origem`, sob lock do evento (S ou X) |
| Duplicados | 0 linhas afetadas → no-op registrado (`ignored_not_pending`) |
| Tardias | Idem; nunca reativam |
| Check-in | Atributo separado; não altera status (INV-015) |
| Centralização | `TicketTransitions` (tabela) + `TicketLifecycle` (SQL); ArchUnit impede escrita fora dele |

Decisão: [ADR-006](adrs/ADR-006-state-machine.md).

## 16. Cancelamento e estornos

Transação única: lock X no evento → `published → cancelled` → `UPDATE` em lote (`pending→cancelled`, `confirmed→refunded`) → commit. **O evento é considerado cancelado no commit**; a partir dele, vitrine, API, compra, edição, republicação e check-in o veem cancelado, e o painel já reflete os estornos (sem janela intermediária, muito abaixo do limite de 10 s). Respostas tardias encontram o ingresso fora de `pending` e são ignoradas. Cenários concorrentes e sequência: [async-processing.md §5](architecture/async-processing.md#5-cancelamento-de-evento); decisão: [ADR-007](adrs/ADR-007-event-cancellation.md).

## 17. Check-in

**Entrada:** `eventId` (da página de gestão) + código do ingresso. **Autorização:** organizador dono do evento (`lockOwnedForShare(eventId, actorId)`; outro dono → 404, antes da precedência).

**Precedência R10** (texto [P02]; mensagens literais do brief **PENDENTES**, exceto "Evento cancelado"):

| Ordem | Condição | Resultado |
|---|---|---|
| 1 | Código inexistente **ou** ingresso de outro evento | Ingresso inválido para este evento |
| 2 | Evento `cancelled` | Evento cancelado |
| 3 | Status ≠ `confirmed` | Ingresso não confirmado |
| 4 | `checked_in = true` | Ingresso já utilizado |
| 5 | Caso contrário | Entrada liberada |

```text
checkIn(eventId, code, actor):
    BEGIN
        ev = EventLocks.lockOwnedForShare(eventId, actor.id)    # 404 se não for dono
        t  = TicketQueries.findByCode(code)                       # consulta pelo código global
        se t ausente ou t.eventId != eventId   -> INVALID_FOR_EVENT
        se ev.status == 'cancelled'            -> EVENT_CANCELLED
        se t.status != 'confirmed'             -> NOT_CONFIRMED
        se t.checkedIn                         -> ALREADY_USED
        n = TicketLifecycle.markCheckedIn(t.id)   # UPDATE ... WHERE status='confirmed' AND NOT checked_in
        se n == 0: reler t e reaplicar a precedência (corrida com outro check-in)
        senão -> ENTRY_ALLOWED
    COMMIT
```

- **Alternativa autorizada** [P02]: ao exibir um ingresso de evento cancelado, o campo de check-in pode ser substituído pela mensagem "Evento cancelado". A UI de gestão usará essa alternativa; o backend continua aplicando a precedência.
- **Ingressos vendidos pela API** são ingressos comuns (mesma tabela, mesmo código global): nenhum tratamento especial.
- **Cancelamento:** o lock S espera o cancelamento em curso; depois a regra 2 se aplica.
- **Duas tentativas simultâneas:** só uma afeta a linha ([concurrency.md §8](architecture/concurrency.md#8-check-in-concorrente)).

## 18. Painel e indicadores

Uma consulta SQL única por evento, `READ ONLY`, com agregados `FILTER` sobre `tickets`, filtrada por `organizer_id`. Fontes de verdade: `tickets.status`, `tickets.checked_in`, `tickets.price_cents`, `events.capacity`, `events.status`.

| Indicador (R12) | Cálculo | Garante |
|---|---|---|
| Confirmados | `count(status='confirmed')` | ambos os canais |
| Pendentes | `count(status='pending')` | — |
| Check-ins | `count(status='confirmed' AND checked_in)` | estornados não contam como check-in ativo |
| Vagas disponíveis | `0` se cancelado; senão `capacity − (pending + confirmed)` | coerente com a regra de compra |
| Receita | `sum(price_cents) WHERE status='confirmed'` | preço histórico; sem recusados nem estornados |
| Estornados | `count(status='refunded')` | — |

Cenário obrigatório: 2 × R$ 100,00 + 1 × R$ 150,00 confirmados → receita **R$ 350,00** (`35000` centavos); após o cancelamento → receita R$ 0,00 e estornados = 3. Decisão e alternativas: [ADR-010](adrs/ADR-010-dashboard-consistency.md).

## 19. Segurança

Sessão Spring Security com cookie `HttpOnly` e CSRF para pessoas; API Key (cabeçalho PENDENTE) para parceiros; autorização no backend em duas camadas (papel por rota + dono no `WHERE`); recurso alheio → 404; BCrypt; sem CORS (mesma origem). Matriz de autorização e threat model: [security.md](architecture/security.md); decisão: [ADR-008](adrs/ADR-008-security.md).

## 20. Contratos de integração

Contratos internos por módulo (`api`), portas para inverter dependências e `PurchaseService` único para vitrine e API. Contrato externo fixo:

| Método | Rota |
|---|---|
| GET | `/api/partner/events` |
| POST | `/api/partner/events/{eventId}/purchases` |
| GET | `/api/partner/tickets/{ticketId}` |

Precedência da compra: 401 `unauthorized` → 422 `invalid_request` → 404 `event_not_available` → 409 `sold_out`; ingresso inexistente: 404 `ticket_not_found`. Campos, tipos, cabeçalhos e formato de erro: **PENDENTES (brief)**. Fonte de verdade: [integration-contracts.md](architecture/integration-contracts.md); decisão: [ADR-009](adrs/ADR-009-module-integration.md).

---

## 21. Arquitetura do frontend

SPA React + TypeScript (Vite), roteamento no cliente com React Router, comunicação por `fetch` com cookies (`credentials: 'same-origin'`) e cabeçalho CSRF. **Sem** biblioteca de estado global, sem WebSocket/SSE: o brief permite recarregar a página para ver mudanças de status.

| Área | Rota (proposta) | Acesso | Observações |
|---|---|---|---|
| Vitrine | `/` | todos | Eventos publicados com vagas disponíveis |
| Detalhe do evento / compra | `/events/:eventId` | todos (compra: participante) | Formulário de cartão; após compra mostra `pending` |
| Login | `/login` | visitante | — |
| Cadastro de participante | `/register` | visitante | — |
| Meus ingressos | `/me/tickets` | participante | Evento, **rótulo** do status (pendente, confirmado, recusado, cancelado, estornado) e código de cada ingresso (R09); recarregar atualiza |
| Área do organizador: lista | `/organizer/events` | organizador | Só os próprios |
| Criar | `/organizer/events/new` | organizador | A edição acontece na página de gestão |
| Página de gestão (URL própria) | `/organizer/events/:eventId` | organizador dono | **Uma só página** (R04, R10, R12): editar, publicar, cancelar, campo de check-in com a mensagem da precedência e painel com os seis indicadores. Em evento cancelado: sem edição, e "Evento cancelado" no lugar do campo de check-in |

| Tema | Decisão |
|---|---|
| Organização | Por feature: `src/features/{auth,storefront,tickets,organizer-events,checkin,dashboard}`; `src/shared/{api,ui,routing}` |
| Sessão | `GET /api/auth/me` na carga; contexto React simples com o ator |
| Proteção de páginas | `RequireRole` redireciona no cliente **e** o backend nega (a proteção real é a do backend) |
| Erros | Cliente HTTP único traduz `{error, message}` em mensagens; 401 → login; 404 em gestão → "não encontrado" |
| Status de ingresso | A interface exibe o **rótulo** em português (pendente, confirmado, recusado, cancelado, estornado); a API, o valor (`pending`, `confirmed`, `declined`, `cancelled`, `refunded`). Não inventa status |
| Componentes | Poucos componentes de UI próprios; sem biblioteca visual pesada |
| Testabilidade | `data-testid` estáveis nos elementos usados pelo Playwright |

## 22. Estratégia de testes

Unitários (domínio, estados, precedência, dinheiro), integração com PostgreSQL real, concorrência (fluxo oficial 30 × 5 em duas rodadas), assíncrono (aprovação, recusa, lento, cancelamento, tardia, duplicidade), E2E Playwright e ArchUnit; gates G1–G7 iguais local e CI. Fonte de verdade: [testing-strategy.md](architecture/testing-strategy.md); decisão: [ADR-011](adrs/ADR-011-testing-strategy.md).

## 23. Observabilidade

Logs estruturados JSON no stdout (suporte nativo de logging estruturado do Spring Boot; formato ECS ou Logstash), lidos por `docker compose logs`. Sem plataforma de observabilidade.

| Campo comum | Origem |
|---|---|
| `requestId` | Cabeçalho `X-Request-Id` ou gerado por filtro; colocado no MDC e devolvido na resposta |
| `actorType`, `actorId` / `partnerId` | Autenticação |
| `eventId`, `ticketId` | Quando aplicável |

| Evento de log | Nível | Campos |
|---|---|---|
| `purchase.accepted` | INFO | eventId, ticketId, channel, priceCents |
| `purchase.rejected` | INFO | eventId, channel, reason (`sold_out`, `event_not_available`, `invalid_request`) |
| `ticket.transition` | INFO | ticketId, from, to, trigger |
| `payment.result_applied` / `payment.late_response_ignored` | INFO | ticketId, outcome, delayMs, lateness |
| `payment.error` | WARN/ERROR | ticketId, attempts |
| `event.cancelled` | INFO | eventId, cancelledPending, refundedConfirmed, durationMs |
| `checkin.result` | INFO | eventId, ticketId, result |
| `authz.denied` | WARN | rota, actorId, recurso |
| `tx.lock_timeout`, `tx.deadlock` | WARN/ERROR | operação |

- **Health checks:** `/actuator/health` (inclui banco) para o Compose; nenhum outro endpoint do Actuator exposto.
- **Nunca logar:** senhas, número completo de cartão, chaves de parceiro, IDs de sessão/tokens CSRF, dados pessoais desnecessários (usar ids) — [security.md §8](architecture/security.md#8-dados-sensíveis-e-logs).
- **Evidências para agentes e avaliadores:** os gates salvam relatórios (JUnit XML, Playwright, saída do script de concorrência com contagens 202/409) e um recorte dos logs JSON filtrado por `requestId`/`eventId` do cenário.

## 24. Infraestrutura local

Composição conceitual (não implementada nesta etapa). Decisão: [ADR-012](adrs/ADR-012-local-infrastructure.md).

| Serviço | Imagem / build | Porta | Volume | Health check | Depende de | Perfil |
|---|---|---|---|---|---|---|
| ⬜ `db` | `postgres:17` | não publicada | `db-data` (nomeado, prefixado pelo projeto) | `pg_isready` | — | padrão |
| 🟩 `api` | build multi-stage (Maven → JRE) | não publicada | — | `/actuator/health` | `db` saudável | padrão |
| 🟦 `web` | build multi-stage (Node/Vite → Nginx) | `${CATRACA_HTTP_PORT:-8080}:80` | — | `GET /` | `api` saudável | padrão |
| ⬜ `db-test` | `postgres:17` com `tmpfs` | não publicada | nenhum | `pg_isready` | — | `test` |
| ⬜ `backend-tests` | imagem Maven + código | — | cache Maven (volume compartilhado opcional) | — | `db-test` | `test` |
| ⬜ `e2e` | imagem oficial do Playwright | — | relatórios em `./reports` | — | `web` | `test` |

| Variável | Padrão (desenvolvimento) | Uso |
|---|---|---|
| `CATRACA_HTTP_PORT` | `8080` | Porta publicada do `web` |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | valores de desenvolvimento em `.env.example` | Banco local; **sem credenciais reais** |
| `SPRING_PROFILES_ACTIVE` | `default,seed` | `test` ativa atrasos reduzidos |
| `CATRACA_GATEWAY_FAST_RANGE` / `CATRACA_GATEWAY_SLOW_RANGE` | `2s..4s` / `30s..40s` | Gateway simulado |
| `CATRACA_PAYMENTS_POLL_INTERVAL` | `500ms` | Worker |
| `CATRACA_SEED_PARTNER_KEY` | chave de desenvolvimento documentada | Seed do parceiro |

- **Migrações:** Flyway na subida do `api`.
- **Seed:** idempotente (`INSERT ... ON CONFLICT DO NOTHING` por chaves naturais: e-mail, nome do parceiro, título+organizador dos eventos de exemplo), executada na subida e por comando. Conteúdo: organizadores, participante(s), parceiro e eventos de exemplo (lista exata conforme o brief: PENDENTE).
- **Rede:** a rede padrão do projeto Compose (isolada por projeto).

**Comandos planejados** (nomes finais dependem do brief, OPEN-014):

| Comando | Ação |
|---|---|
| `npm run up` | `docker compose -p catraca-<worktree> up --build -d --wait` |
| `npm run down` | `docker compose -p catraca-<worktree> down --remove-orphans` (com `-v` em `npm run down:clean`) |
| `npm run gates` | Sobe projeto efêmero `catraca-gates-<worktree>` com perfil `test`, roda G1–G7 e finaliza com `down -v` |
| `npm run seed` | Executa a seed novamente no `api` em execução |
| `npm run logs` | `docker compose logs -f api` |

**Isolamento entre worktrees:** nome de projeto derivado da pasta (prefixa containers, volumes e rede); sem `container_name`; única porta publicada configurável por `.env` local (não versionado); gates sem portas publicadas e com banco em `tmpfs`; dados de teste criados por teste (evento novo). Dois worktrees podem rodar gates ao mesmo tempo.

## 25. Desenvolvimento paralelo por agentes

| Tema | Regra proposta |
|---|---|
| Fronteiras | Um módulo por feature; o agente só edita o próprio pacote (backend) e a própria pasta `src/features/<x>` (frontend) |
| Contratos compartilhados | Fundação entrega: schema base (`users`, `events`, `tickets`, `payment_jobs`, `partner_credentials`), enums de status, `EventLocks`, `OccupancyQuery` + implementação, `TicketLifecycle` com todas as transições, `TicketQueries`, `Money`, modelo de erro, convenções de rota e de segurança, cliente HTTP do frontend |
| Superfícies de integração | Somente os pacotes `api` e as portas `spi` |
| Organização do código | [§10](#10-organização-dos-módulos) |
| Arquivos compartilhados | `SecurityConfig` fechado na fundação com regras por **prefixo** de rota (`/api/organizer/**`, `/api/me/**`, `/api/partner/**`, `/api/public/**`), para que features não o editem; seed por `SeedContributor` de cada módulo; rotas do frontend registradas por arquivo da feature, com uma linha de import no agregador |
| Migrations | Versões por faixa de feature: `V<feature>_<seq>__<descricao>.sql` (ex.: `V4_001__partner_buyer_fields.sql`); fundação usa `V1_0NN` e F01 `V1_1NN`. Ambientes de teste são sempre recriados; `out-of-order` habilitado só no perfil de desenvolvimento |
| Mudança em contrato compartilhado | Só aditiva durante uma wave; mudança incompatível exige ADR novo + atualização de todos os consumidores no mesmo PR, feita fora da wave paralela |
| Prevenção de duplicação | `PurchaseService` e `TicketLifecycle` são únicos; ArchUnit proíbe `partnerapi`/`checkin`/`cancellation` de acessar persistência |
| Isolamento implementação × avaliação | Avaliador em sessão e worktree próprios, a partir do commit integrado, rodando os mesmos gates; relatórios em arquivos novos (nunca sobrescritos) |

**Wave paralela F04 (API de parceiros) × F05 (check-in):**

| Necessário antes | Por quê |
|---|---|
| Fundação | `TicketLifecycle.markCheckedIn`, `TicketQueries`, `EventLocks` |
| F01 | Autenticação de organizador (F05) e de parceiro (F04) |
| F02 | Eventos publicados e posse do evento |
| F03 | `PurchaseService` para F04; ingressos `confirmed` reais para F05 (até lá F05 usa fixtures SQL) |

As duas não compartilham arquivos além da fundação: F04 toca `partnerapi`; F05 toca `checkin` e registra a sua seção na página de gestão. **Critério cross-feature** "ingresso comprado pela API faz check-in" (INT-07) só pode ser verificado **após o merge das duas**; não deve ser marcado como aprovado antes disso. Outros critérios que só fecham com features futuras: redução de lotação com compras reais (F02 × F03), cancelamento × pagamentos (F06 × F03), painel × cancelamento (F07 × F06).

## 26. Decisões arquiteturais

| ADR | Decisão | Status |
|---|---|---|
| [ADR-001](adrs/ADR-001-architecture-style.md) | Monólito modular | Accepted |
| [ADR-002](adrs/ADR-002-technology-stack.md) | Stack | Accepted |
| [ADR-003](adrs/ADR-003-data-persistence.md) | Persistência e modelagem | Accepted |
| [ADR-004](adrs/ADR-004-concurrency-control.md) | Concorrência e reserva de vagas | Accepted |
| [ADR-005](adrs/ADR-005-async-payments.md) | Pagamentos assíncronos | Accepted |
| [ADR-006](adrs/ADR-006-state-machine.md) | Máquinas de estados | Accepted |
| [ADR-007](adrs/ADR-007-event-cancellation.md) | Cancelamento e estornos | Accepted |
| [ADR-008](adrs/ADR-008-security.md) | Autenticação e autorização | Accepted |
| [ADR-009](adrs/ADR-009-module-integration.md) | Integração entre módulos | Accepted |
| [ADR-010](adrs/ADR-010-dashboard-consistency.md) | Consistência do painel | Accepted |
| [ADR-011](adrs/ADR-011-testing-strategy.md) | Testes e quality gates | Accepted |
| [ADR-012](adrs/ADR-012-local-infrastructure.md) | Infraestrutura local e isolamento | Accepted |

Todas `Accepted` desde 2026-11-29 ([CHG-001](changes/CHG-001-accept-adrs.md)). Menções a `Proposed` em outras partes deste documento são do momento em que foi escrito.

## 27. Riscos e limitações

### 27.1 Riscos

| ID | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| ARISK-01 | 🟥 Brief divergir do [P02]/requirements (contrato, mensagens, regras) | Alta | Alto | Revisão obrigatória desta arquitetura quando o brief chegar |
| ARISK-02 | 🟥 Operação implementada fora do protocolo de locks | Média | Alto | `EventLocks`/`TicketLifecycle` únicos, ArchUnit, CONC-* |
| ARISK-03 | Isolamento alterado para `REPEATABLE READ` | Baixa | Alto | Isolamento explícito + CONC-07 |
| ARISK-04 | Fundação compartilhada atrasar e bloquear a wave paralela | Média | Médio | PRD trata a fundação como wave 0 pequena |
| ARISK-05 | Versões incompatíveis na inicialização | Média | Médio | PEND-STACK-01 |
| ARISK-06 | Esforço acima de 12 h | Média | Médio | Prioridade no PRD; frontend mínimo |
| ARISK-07 | Testes de concorrência intermitentes | Média | Médio | Barreira de largada, repetição, banco real |
| ARISK-08 | Sem rate limiting na API de parceiros | Baixa | Baixo | Fora do MVP; registrado |
| ARISK-09 | Sessão em memória impede múltiplas instâncias | Baixa | Baixo | MVP com 1 instância; revisão no ADR-008 |

### 27.2 Limitações desta execução

- **Brief indisponível** (impedimento principal).
- **Pesquisa externa não realizada nesta sessão:** as referências citadas vêm de conhecimento prévio da documentação oficial e não foram acessadas em tempo real; versões de tecnologias não foram verificadas.
- **Mermaid:** validação conforme o relatório de execução.

### 27.3 Decisões em aberto

| ID | Questão | Proposta atual | Depende de |
|---|---|---|---|
| OPEN-A01 | Organizadores têm cadastro próprio? | Não; criados pela seed | Brief |
| OPEN-A02 | Recurso alheio: 404 ou 403? | 404 | Brief (OPEN-010) |
| OPEN-A03 | Rascunho pode ser cancelado/excluído? | Não | Brief (OPEN-011) |
| OPEN-A04 | Regra de validade do cartão | Isolada em `CardPolicy` | Brief |
| OPEN-A05 | Campos, cabeçalho e formato de erro da API de parceiros | DTOs próprios a definir | Brief |
| OPEN-A06 | Mensagens literais do check-in (R10), exceto "Evento cancelado" | Constantes num único arquivo | Brief |
| OPEN-A07 | `ticketId` e código de check-in são o mesmo valor? | Colunas separadas (`id`, `code`) | Brief |
| OPEN-A08 | Uma compra = um ingresso? | Sim | Brief (OPEN-007) |
| OPEN-A09 | Prazo máximo para observar confirmação de pagamento | Polling 500 ms | Brief |
| OPEN-A10 | `eventId` malformado na compra da API: 404 ou 422? | 404 | Brief |
| OPEN-A11 | Nomes dos comandos e gates exigidos | `npm run up/down/gates/seed` | Brief (OPEN-014) |
| OPEN-A12 | Visitante pode comprar sem conta? | Não | Brief (OPEN-001) |
| OPEN-A13 | Ingresso com check-in feito é estornado no cancelamento? | Sim (`refunded`, mantém `checked_in`) | Brief (OPEN-012) |
| OPEN-A14 | Fuso horário de exibição | Navegador | Brief |
| PEND-STACK-01 | Versões e compatibilidade da stack | Linhas pretendidas no ADR-002 | Inicialização |

## 28. Matriz de rastreabilidade

### 28.1 Regras R01–R13

| Regra | Requisito | Invariante | Direcionador | Decisão/ADR | Componente | Validação |
|---|---|---|---|---|---|---|
| R01 | **Texto PENDENTE (brief)** | — | — | — | — | Não rastreável sem o brief |
| R02 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R03 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R04 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R05 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R06 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R07 | Lotação nunca ultrapassada por `pending`+`confirmed` [P02] | INV-001, 002, 003, 013 | ASR-001, 002, 003 | ADR-004, ADR-003 | `PurchaseService`, `EventLocks`, `OccupancyQuery` | CONC-01..04, 07 |
| R08 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R09 | **Texto PENDENTE** | — | — | — | — | Não rastreável |
| R10 | Precedência do check-in [P02] | INV-009, 010, 015 | ASR-008 | ADR-004, ADR-006 | `CheckInService`, `TicketLifecycle` | Unit precedência, CONC-05, E2E |
| R11 | Cancelamento irreversível e transição em ≤ 10 s [P02] | INV-004..007, T01 | ASR-005, 006 | ADR-007, ADR-005, ADR-006 | `EventCancellationService` | Integração, ASYNC-04, CONC-06 |
| R12 | Indicadores do painel [P02] | INV-008, 012 | ASR-007, 010 | ADR-010, ADR-003 | `DashboardQuery` | Cenário R$ 350 |
| R13 | Autorização no backend e isolamento [P02] | INV-011, 014 | ASR-009 | ADR-008 | `CurrentActor`, `findOwned` | AUTHZ-01..03 |

> [!CAUTION]
> R01–R06, R08 e R09 **não estão representadas** porque seu texto não está disponível. Os invariantes do Passo 01 que não aparecem acima ainda estão protegidos (tabela 28.2), mas a associação a essas regras só pode ser feita com o brief.

### 28.2 Invariantes × mecanismo

| Invariante | Mecanismo | ADR |
|---|---|---|
| INV-001, 002, 003 | Lock X + `count` derivado | 004, 003 |
| INV-004, 005, 006 | Estado `cancelled` terminal sob lock X; vitrine/API filtram `published` | 007, 006 |
| INV-007 | UPDATE condicional + lock S no worker | 005, 006 |
| INV-008 | Preço copiado sob lock X; nunca atualizado | 003, 004 |
| INV-009, 010, 015 | Precedência + UPDATE condicional de `checked_in` | 006 |
| INV-011, 014 | Dono no `WHERE` | 008 |
| INV-012 | Receita só de `confirmed` | 010 |
| INV-013 | `PurchaseService` único | 009 |
| INV-T01 | Transação única de cancelamento | 007 |

### 28.3 Requisitos de engenharia e entrega

| Requisito | Impacto arquitetural | Decisão | Evidência futura |
|---|---|---|---|
| RE-001 Repositório público | — | — | URL |
| RE-002..RE-007 PRD, Provides/Consumes, grafo, waves, cross-feature, spec/plano/contrato | Módulos e contratos mapeáveis em Provides/Consumes | ADR-009, §25 | PRD (Passo 03) |
| RE-008 Harness mínimo | Gates G1–G7 | ADR-011 | Conteúdo mínimo **PENDENTE (brief)** |
| RE-009 Docker | Compose com 3 serviços | ADR-012 | G6 |
| RE-010 Comandos | Scripts `npm` | ADR-012 | Execução (nomes PENDENTES) |
| RE-011 Seed idempotente | `ON CONFLICT DO NOTHING` | §24 | Seed 2× |
| RE-012 AGENTS.md | Regras de §25 viram conteúdo | §25 | Arquivo (conteúdo exigido PENDENTE) |
| RE-013..RE-016 Paralelismo, branches, PRs, histórico | Worktrees + projetos Compose isolados + fronteiras | ADR-009, ADR-012 | `git log` |
| RE-017, RE-018 Avaliação independente, relatórios imutáveis | Gates reproduzíveis; relatórios em arquivos novos | ADR-011 | Relatórios |
| RE-019 Arquivo de estado | — | — | Definido no PRD/harness |
| RE-020 README | Comandos de §24 | — | README |
| RE-021 Homologação | G6 + G5 na `main` | ADR-011 | Registro |
| RE-022 Entrega na `main` | — | — | `main` |

### 28.4 Verificação de lacunas

| Verificação | Resultado |
|---|---|
| Requisitos sem suporte arquitetural | R01–R06, R08, R09 (texto ausente); RE-019 (formato do arquivo de estado) |
| Invariantes sem mecanismo | Nenhum |
| Decisões sem justificativa | Nenhuma (todas em ADR com alternativas) |
| Decisões sem validação | Nenhuma |
| Dependências circulares | Nenhuma no grafo proposto (3 ciclos potenciais resolvidos por portas) |
| Riscos sem mitigação | ARISK-08 (aceito para o MVP) |
| Contratos sem responsável | Nenhum interno; contrato externo com campos PENDENTES |
| Impedimentos ao paralelismo | Fundação compartilhada precisa existir antes; `SecurityConfig`/seed tratados por convenção |

## 29. Revisão arquitetural

Os 12 cenários exigidos (30 × 5 vagas, vitrine × API, redução de lotação, preço, recusa, cancelamento com pagamento pendente, aprovação tardia, check-in duplo, IDOR, painel sob concorrência, branches paralelas, clone limpo) estão analisados em [architecture-review.md](architecture/architecture-review.md), com componentes, sequência, fronteiras, regras, pontos de falha, ADRs e testes. **A arquitetura não está comprovada empiricamente**; a comprovação ocorrerá na implementação e na avaliação.

---

## 30. Handoff para a próxima etapa

> Destinado ao agente do **Passo 03 — PRD e grafo de dependências**. Autossuficiente: não depende do histórico desta sessão.

> [!WARNING]
> Antes de escrever o PRD, verificar se o brief foi adicionado (`docs/brief.md` ou similar). Se foi, revisar primeiro o `requirements.md` (v1.0) e as pendências de [§27.3](#273-decisões-em-aberto).

| Tema | Conteúdo |
|---|---|
| Arquitetura | Monólito modular Spring Boot + PostgreSQL + SPA React/Nginx, tudo em Docker Compose ([§2](#2-resumo-executivo)) |
| Stack | [§7](#7-stack-tecnológica), versões a verificar (PEND-STACK-01) |
| Módulos | `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` + `shared` ([§10](#10-organização-dos-módulos)) |
| Fronteiras de integração | Pacotes `api`/`spi`; grafo em [diagrams.md §4](architecture/diagrams.md#4-grafo-de-dependências-entre-módulos) |
| Contratos compartilhados | `EventLocks`, `OccupancyQuery`, `PurchaseService`, `TicketQueries`, `TicketLifecycle`, `CardPolicy`, `PaymentScheduler`, `CurrentActor`, `PartnerAuthenticator` ([integration-contracts.md](architecture/integration-contracts.md)) |
| Dependências entre capacidades | Fundação → F01 → F02 → F03 → {F04, F05, F06} → F07 (sugestão; o grafo formal é do PRD). F06 e F07 dependem de F03 para critérios reais |
| Invariantes críticos | INV-001, 007, 008, 009, 010, 011, 012, 013, T01 |
| Decisões obrigatórias para implementação | Protocolo de locks P1–P9; `READ COMMITTED` explícito; escrita de `tickets` só por `TicketLifecycle`; job de pagamento na mesma transação da compra; cancelamento em transação única; painel por consulta única; dono no `WHERE`; nenhum `double` para dinheiro; atrasos oficiais por padrão |
| Restrições aos agentes | Editar só o próprio módulo/feature; não alterar contrato da API; não alterar contratos compartilhados sem ADR; migrations na faixa da feature; nunca logar dados sensíveis |
| Riscos | [§27.1](#271-riscos) |
| ADRs relevantes | ADR-004, 005, 006, 007 (núcleo de integridade); ADR-009 (paralelismo); ADR-012 (ambiente) |
| Critérios cross-feature | Vitrine × API na mesma lotação (F03 × F04); ingresso da API faz check-in (F04 × F05); cancelamento × pagamento pendente (F06 × F03); check-in após cancelamento (F06 × F05); painel após estorno e preço histórico (F07 × F06 × F02); redução de lotação com compras reais (F02 × F03) |
| Condições para a wave paralela F04/F05 | Fundação + F01 + F02 + F03 integrados na `main`; contratos da fundação congelados; gates verdes |
| Validação futura | Gates G1–G7; fluxo oficial de concorrência em duas rodadas; cenário R$ 350 |
| Decisões em aberto | [§27.3](#273-decisões-em-aberto) |
| Artefatos a consultar | Este arquivo; [requirements.md](requirements.md); [ADRs](adrs/README.md); [integration-contracts.md](architecture/integration-contracts.md); [testing-strategy.md](architecture/testing-strategy.md); o brief, quando existir |
