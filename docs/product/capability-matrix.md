# Catraca — Ficha das capacidades (Provides)

> Complemento da [§21 do PRD](../PRD.md#21-provides-e-consumes): uma ficha por capacidade fornecida, com o comportamento que o provedor garante e o que acontece com os consumidores se ela não estiver disponível. A matriz consolidada e os consumos por feature ficam no PRD; este arquivo só aprofunda. Fontes: [PRD.md](../PRD.md), [integration-contracts.md](../architecture/integration-contracts.md), [architecture.md](../architecture.md).

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature de wave sequencial · 🟦 Feature de wave paralela · 🟥 Pendência

**Regra de disponibilidade:** uma capacidade só está disponível quando a feature provedora está `Concluída` ([PRD §31](../PRD.md#31-definition-of-done)): relatório mais recente aprovado, PR integrado e gates verdes. Antes disso, consumidores só podem usar a **interface** congelada (para compilar e testar isoladamente com fixtures), nunca declarar o comportamento integrado como aprovado.

## ⬜ Fundação (W0)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-FND-001 | Esquema base e status literais | Tabelas `users`, `events`, `tickets` (com `buyer_email`), `payment_jobs`, `partner_credentials` | Status só `pending`, `confirmed`, `declined`, `cancelled`, `refunded`; `checked_in` independente; `code` único | todas | Migrations `V1_*`; features usam faixa própria | data-model.md, ADR-003 | AC-FND-001 | Nenhuma feature começa |
| CAP-FND-002 | Protocolo de lock do evento | `EventLocks`: lock X/S na linha do evento, com ou sem verificação de dono | Exige transação ativa; `READ COMMITTED`; ordem `events → tickets` | F02, F03, F05, F06 | Única forma de travar `events` (ArchUnit) | C-04, ADR-004 | AC-FND-003 | Concorrência sem garantia → R07 e INV-010 em risco |
| CAP-FND-003 | Contagem de ocupação | `OccupancyQuery` declarada em `events`, implementada em `tickets` | `count(pending + confirmed)` dentro da transação do chamador | F02, F03 (e F07 por SQL próprio equivalente) | Chamar após o lock | C-05 | AC-FND-004 | F02 não valida redução de lotação; ciclo F02↔F03 reaparece |
| CAP-FND-004 | Transições de ingresso centralizadas | `TicketLifecycle`: criar `pending`, confirmar, recusar, cancelar em lote, marcar check-in | UPDATE condicional; 0 linhas para transição proibida, duplicada ou tardia | F03, F05, F06 | Única escrita em `tickets` | C-10, ADR-006 | AC-FND-002 | Cada feature escreveria status por conta própria (falha F3 histórica) |
| CAP-FND-005 | Leitura de ingressos | `TicketQueries` por id, código e participante | `TicketView` sem dados internos | F03, F04, F05 | Filtro de dono aplicado pelo adaptador | C-09 | AC-FND-001 | F04/F05 sem como ler ingressos |
| CAP-FND-006 | Harness e convenções | Comandos subir/encerrar/gates/seed, modelo de erro, `SecurityConfig` por prefixo, `Money`, `Clock`, cliente HTTP do frontend, ArchUnit | Mesmos comandos local e CI; projetos Compose isolados por worktree | todas | Features não editam `SecurityConfig` | ADR-009, 011, 012 | AC-FND-005, 006; AC-ENG-001..005 | Sem ambiente reproduzível nem paralelismo isolado |

## 🟩 F01 — Identidade (W1)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-F01-001 | Identidade do usuário autenticado | `CurrentActor` a partir da sessão | Ator nunca vem do corpo; sem sessão → 401 | F02, F03, F05, F06, F07 | — | C-01 | AC-F01-002, 009 | Nenhuma rota privada é possível |
| CAP-F01-002 | Verificação de perfil | Papel por prefixo de rota | Papel errado → 403 (proposta, OPEN-P-03) | F02, F03, F05, F06, F07 | Prefixos `/api/organizer/**`, `/api/me/**` | ADR-008 | AC-F01-006 | Áreas sem proteção |
| CAP-F01-003 | Autenticação de parceiro | `PartnerAuthenticator` com `X-Api-Key` | Ausente/inválida → `unauthorized` antes de qualquer outra validação | F04 | Chave guardada como hash | C-02 | AC-F01-007 | Precedência 401 impossível |
| CAP-F01-004 | Cadastro e sessão de participante | Cadastro, login, logout | Logout invalida a sessão | F03 | Campos de cadastro PENDENTES (OPEN-P-15) | security.md §3 | AC-F01-001..004 | Sem compradores na vitrine |
| CAP-F01-005 | Contas e chave da seed | 2 organizadores, 1 participante, 1 chave de parceiro | Idempotente | F02–F07 (testes), avaliador | Credenciais só de desenvolvimento | architecture.md §24 | AC-F01-005, AC-ENG-005, 006 | Avaliador sem contas para testar |

## 🟩 F02 — Eventos e vitrine (W2)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-F02-001 | Eventos publicados e não cancelados | Listagem e detalhe públicos com vagas disponíveis | Mesmo conjunto para vitrine e API, **inclusive esgotados** (DIV-03) | F03, F04 | Vagas via CAP-FND-003 | C-03 | AC-F02-001, 007, 008 | API sem listagem; vitrine vazia |
| CAP-F02-002 | Condições comerciais do evento | `EventSnapshot` com status, preço vigente, lotação, data | Lido sob lock na compra | F03 | Só via `EventLocks` | C-04 | AC-F02-002, 010, 011 | Nada a vender |
| CAP-F02-003 | Evento do organizador com posse | `findOwned` / `lockOwned*` | Evento de outro dono é indistinguível de inexistente | F05, F06, F07 | Dono no `WHERE` | ADR-008 | AC-F02-013, 014 | IDOR em check-in, cancelamento e painel |
| CAP-F02-004 | Gestão do evento | Criar, editar, publicar, preço, lotação | Validações [P03]; nova lotação ≥ ocupadas; nada sai de `cancelled` | F06 (bloqueios pós-cancelamento são exercidos por aqui) | `published→cancelled` não é desta capacidade | events.application | AC-F02-002..012 | Organizador sem eventos |
| CAP-F02-005 | Página de gestão com URL própria | Página do evento com pontos de extensão | Outras features registram seções (check-in, cancelamento, painel) na própria página, sem editá-la | F05, F06, F07 | Mecanismo de extensão a definir no P04 | architecture.md §21 | AC-F02-009 | Conflito de arquivos (PRISK-07) |

## 🟩 F03 — Compras e pagamentos (W3)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-F03-001 | Compra transacional de ingresso | `PurchaseService` para os dois canais | Um ingresso `pending` + job no mesmo commit; resultados `Accepted`, `InvalidRequest`, `EventNotAvailable`, `SoldOut` | F04 | Corpo validado pelo adaptador; cartão validado antes do ingresso | C-06 | AC-F03-001..005, 012, 013 | F04 teria de criar segunda compra (proibido) |
| CAP-F03-002 | Ingressos emitidos e consultáveis | Ingressos reais com código único; "Meus ingressos" | Consulta por id e código de qualquer canal | F04, F05, F06 | Participante só vê os seus | C-09 | AC-F03-003, 015, 016 | Check-in e API sem ingressos reais |
| CAP-F03-003 | Ocupação real e vagas disponíveis | Vagas refletem compras e recusas reais | `lotação − (pending+confirmed)`; 0 se cancelado | F04, F07 | Mesma fórmula em todo lugar | C-05 | AC-F03-001, 007, 018 | Números divergentes entre canais |
| CAP-F03-004 | Pagamento assíncrono com aplicação condicional | Gateway simulado + worker | Resultado só altera `pending`; tempos oficiais por padrão | F06 | Tempos reduzidos só em perfil de teste | C-07, C-08, C-11 | AC-F03-006..011, 017 | Proteção contra tardias não comprovável |
| CAP-F03-005 | Preço histórico por ingresso | `price_cents` copiado sob lock | Nunca atualizado | F07 | Centavos | data-model.md | AC-F03-014 | Receita errada |

## 🟦 F04 e F05 (W4)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-F04-001 | Contrato HTTP de parceiros | 3 rotas fixas | Campos, status, códigos e precedência literais | Parceiro externo | Sem regra própria | integration-contracts.md §5, [P03] 7.16 | AC-F04-001..016 | Integração externa inexistente |
| CAP-F05-001 | Registro de check-in | `CheckInService` com precedência R10 | Mensagens literais; no máximo uma entrada | Organizador | Lock S do evento | C-12 | AC-F05-001..012 | Sem controle de entrada |
| CAP-F05-002 | Atributo `checkedIn` atualizado | Dado gravado pela FND quando F05 libera a entrada | Muda uma vez, sem alterar `status` | F04 (leitura), F07 | Só via `markCheckedIn` | `tickets.checked_in` | AC-F05-001 | `checkedIn` sempre falso; indicador zerado |

## 🟩 F06 e F07 (W5, W6)

| ID | Nome | Descrição | Comportamento garantido | Consumidores | Restrições | Contrato | Critérios | Se indisponível |
|---|---|---|---|---|---|---|---|---|
| CAP-F06-001 | Cancelamento irreversível de evento | `EventCancellationService` | `published → cancelled`, terminal, no mesmo commit das transições | F03, F04, F05, F07 (leem o estado) | Rascunho PENDENTE (OPEN-P-06) | C-13, ADR-007 | AC-F06-001, 002, 007 | Eventos não podem ser encerrados |
| CAP-F06-002 | Transição em lote dos ingressos | `cancelAllForEvent` | `confirmed→refunded`, `pending→cancelled`, `declined` intacto, ≤ 10 s | F04, F07 (leem o status) | Via CAP-FND-004 | C-10 | AC-F06-003..006 | Receita com estornos (falha F3) |
| CAP-F07-001 | Indicadores do evento | `DashboardQuery` | Seis indicadores por uma leitura única | Organizador | Somente leitura | C-14, ADR-010 | AC-F07-001..016 | Organizador sem visão de vendas |
