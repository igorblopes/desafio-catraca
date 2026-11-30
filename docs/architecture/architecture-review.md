# Catraca — Revisão crítica da arquitetura

> Análise conceitual dos 12 cenários exigidos no Passo 02, seguida da revisão de cobertura, consistência e viabilidade. **Nada aqui é comprovação empírica**: cada cenário aponta os testes que deverão produzir a evidência durante a implementação e a avaliação. Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md); os cenários aqui listados foram exercitados nos gates e na [validação integrada XFV-001](../validation/cross-feature/evaluation-001.md).

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Cenários

### S1 — Trinta participantes disputam cinco vagas

| Item | Análise |
|---|---|
| Componentes | `tickets.web` / `partnerapi.web` → `PurchaseService` → `EventLocks`, `OccupancyQuery`, `TicketLifecycle`, `PaymentScheduler` → PostgreSQL |
| Sequência | 30 transações pedem `FOR UPDATE` no evento; são atendidas uma a uma; cada uma conta ocupadas **após** o lock; 5 inserem `pending`; 25 veem 5/5 e fazem ROLLBACK |
| Fronteira | T-01 (lock + count + insert ticket + insert job) |
| Regras | R07, INV-001, INV-002 |
| Pontos de falha | Isolamento diferente de `READ COMMITTED`; `lock_timeout` curto demais; pool de conexões (30 requisições, pool padrão 10: as demais esperam conexão, sem erro) |
| Proteção | [ADR-004](../adrs/ADR-004-concurrency-control.md) |
| Testes | CONC-01, CONC-02, CONC-07 |

### S2 — Compra pela vitrine concorre com compra pela API

| Item | Análise |
|---|---|
| Componentes | Dois adaptadores HTTP, **um** `PurchaseService` |
| Sequência | Igual a S1; o canal só muda `channel` e o dono gravados |
| Fronteira | T-01 |
| Regras | INV-013 |
| Pontos de falha | Agente implementar compra da API sem usar `PurchaseService` |
| Proteção | [ADR-009](../adrs/ADR-009-module-integration.md) + ArchUnit (`partnerapi` não acessa persistência) |
| Testes | CONC-03 |

### S3 — Lotação reduzida durante uma compra

| Item | Análise |
|---|---|
| Componentes | `EventService.changeCapacity`, `PurchaseService` |
| Sequência | Ambas `FOR UPDATE`; quem obtém o lock primeiro decide; a outra reavalia com o estado novo (interleavings I2, I3) |
| Fronteira | T-08 × T-01 |
| Regras | R07 (via INV-001) |
| Pontos de falha | `changeCapacity` contar ocupadas **antes** do lock |
| Proteção | Protocolo P2 + `OccupancyQuery` só após `EventLocks` |
| Testes | CONC-04 |

### S4 — Preço alterado durante uma compra

| Item | Análise |
|---|---|
| Sequência | Ambas `FOR UPDATE`; o ingresso grava o preço lido sob lock; alterações futuras não tocam `tickets` (I4, I5) |
| Fronteira | T-09 × T-01 |
| Regras | INV-008, R12 (receita) |
| Pontos de falha | Painel usar `events.price_cents` |
| Proteção | [ADR-003](../adrs/ADR-003-data-persistence.md), [ADR-010](../adrs/ADR-010-dashboard-consistency.md) |
| Testes | integração "preço histórico" |

### S5 — Pagamento recusado após reservar vaga

| Item | Análise |
|---|---|
| Componentes | `PaymentWorker` → `PaymentResultProcessor` → `TicketLifecycle` |
| Sequência | Compra cria `pending` (ocupa vaga) → job vence → `pending → declined` → a vaga deixa de contar |
| Fronteira | T-06 |
| Regras | INV-003 |
| Pontos de falha | Worker parado (vaga presa até retomar; o job sobrevive ao reinício) |
| Proteção | [ADR-005](../adrs/ADR-005-async-payments.md) |
| Testes | ASYNC-02 |

### S6 — Evento cancelado durante pagamento pendente

| Item | Análise |
|---|---|
| Componentes | `EventCancellationService`, `TicketLifecycle`, `PaymentWorker` |
| Sequência | Cancelamento trava o evento (X), marca `cancelled`, transiciona `pending → cancelled` no lote, commit. Job vence depois → 0 linhas |
| Fronteira | T-11 |
| Regras | R11, INV-007, INV-T01 |
| Pontos de falha | Worker sem `FOR SHARE` e sem UPDATE condicional |
| Proteção | [ADR-006](../adrs/ADR-006-state-machine.md), [ADR-007](../adrs/ADR-007-event-cancellation.md) |
| Testes | ASYNC-04, CONC-06 |

### S7 — Gateway aprova um ingresso após o cancelamento

| Item | Análise |
|---|---|
| Sequência | Ver [async-processing.md §4.5](async-processing.md#45-resposta-tardia-após-o-cancelamento-já-concluído-e-corrida-com-o-cancelamento): o UPDATE `WHERE status='pending'` encontra `cancelled` → 0 linhas → `ignored_not_pending` |
| Regras | R11, INV-007, INV-012 |
| Pontos de falha | Implementação "ler status, depois gravar" em duas instruções sem lock |
| Proteção | UPDATE condicional (P8) |
| Testes | ASYNC-04 |

### S8 — Dois operadores usam o mesmo ingresso

| Item | Análise |
|---|---|
| Componentes | `CheckInService`, `TicketLifecycle.markCheckedIn` |
| Sequência | Ambos `FOR SHARE` no evento (compatíveis); o UPDATE condicional do primeiro trava a linha; o segundo reavalia e afeta 0 linhas → "já utilizado" |
| Fronteira | T-10 |
| Regras | R10, INV-010 |
| Pontos de falha | Check-in como "ler `checked_in` → gravar" sem condição |
| Proteção | [concurrency.md §8](concurrency.md#8-check-in-concorrente) |
| Testes | CONC-05 |

### S9 — Organizador tenta acessar o evento de outro

| Item | Análise |
|---|---|
| Sequência | URL de gestão com `eventId` de A → `findOwned(eventId, B)` → vazio → 404 |
| Regras | R13, INV-011 |
| Pontos de falha | Rota nova sem `findOwned` (ex.: painel ou check-in) |
| Proteção | [ADR-008](../adrs/ADR-008-security.md) |
| Testes | AUTHZ-01 (todas as rotas), E2E isolamento |

### S10 — Painel consultado durante operações concorrentes

| Item | Análise |
|---|---|
| Sequência | Uma instrução SQL = um snapshot `READ COMMITTED`: os seis indicadores refletem o mesmo conjunto de commits; não bloqueia nem é bloqueada por locks de linha |
| Regras | R12 |
| Pontos de falha | Painel feito com várias consultas separadas (valores incoerentes entre si) |
| Proteção | [ADR-010](../adrs/ADR-010-dashboard-consistency.md) |
| Testes | integração com cenário R$ 350,00; teste de coerência (`confirmed + pending + available = capacity` quando não cancelado) |

### S11 — Duas features implementadas simultaneamente em branches diferentes

| Item | Análise |
|---|---|
| Componentes | Fundação compartilhada, pacotes por módulo, migrations com prefixo por feature |
| Sequência | Ex.: F04 (API) e F05 (check-in) partem da mesma base com `PurchaseService`, `TicketQueries`, `TicketLifecycle.markCheckedIn` e `EventLocks` estáveis; cada uma toca só seu pacote e suas migrations |
| Pontos de falha | Duas branches editarem o mesmo arquivo compartilhado (ex.: `SecurityConfig`); colisão de versão Flyway |
| Proteção | [architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes): registro de rotas por módulo, faixas de versão de migration, contratos congelados durante a wave |
| Testes | Gates na branch integrada após cada merge |

### S12 — Ambiente iniciado a partir de um clone limpo

| Item | Análise |
|---|---|
| Sequência | `npm run up` → `docker compose up --build -d --wait` → `db` saudável → `api` aplica Flyway e seed → `web` saudável |
| Pontos de falha | Rede sem acesso ao registry; porta 8080 ocupada; build do Maven sem cache (lento) |
| Proteção | [ADR-012](../adrs/ADR-012-local-infrastructure.md) |
| Testes | G6 |

---

## 2. Revisão por critério

| Critério | Avaliação | Observação |
|---|---|---|
| Cobertura dos requisitos | ⚠️ | Todos os RF/INV do Passo 01 e todos os pontos do Passo 02 têm suporte; **R01–R06, R08, R09 não podem ser verificados** sem o brief |
| Preservação dos invariantes | ✅ (argumentado) | INV-001..015 e INV-T01 mapeados a mecanismos ([architecture.md §28](../architecture.md#28-matriz-de-rastreabilidade)) |
| Consistência entre diagramas | ✅ | Mesmos nomes de módulos, componentes e tabelas em todos os arquivos (conferido nesta revisão) |
| Consistência entre ADRs | ✅ | ADR-004/005/006/007 usam o mesmo protocolo P1–P9 |
| Viabilidade | ✅ | 1 processo + 1 banco + Nginx; nenhuma tecnologia exótica |
| Complexidade | ✅ | Sem broker, CQRS, Event Sourcing, Kubernetes |
| Segurança | ⚠️ | Sem rate limiting; cabeçalho da API Key e formato de erros pendentes |
| Testabilidade | ✅ | Gateway configurável, `Clock` injetável, banco real em container |
| Reprodutibilidade | ✅ (planejada) | G6 |
| Paralelismo | ⚠️ | Depende da fundação compartilhada ser entregue antes; `SecurityConfig` e seed são pontos de conflito mitigados |
| Esforço 8–12 h | ⚠️ | A arquitetura é enxuta, mas o volume total (8 módulos + frontend + gates + E2E) é apertado para 12 h; o PRD deve priorizar |

## 3. Lacunas encontradas na revisão

| Lacuna | Impacto | Tratamento |
|---|---|---|
| Brief indisponível | Contrato da API (campos, cabeçalhos), mensagens literais, regra de cartão, R01–R13, 18 passos do avaliador | Pendências explícitas; revisão obrigatória quando o brief chegar |
| Pesquisa externa não realizada nesta sessão | Versões e referências não verificadas | PEND-STACK-01; referências marcadas |
| Limite de tempo para observar confirmação do pagamento | Ajuste do polling | PENDENTE |
| Resposta para recurso alheio (404 × 403) | Testes de autorização | Proposta 404; confirmar |
| Cancelamento de rascunho | Estados de evento | Não permitido nesta proposta; confirmar |
