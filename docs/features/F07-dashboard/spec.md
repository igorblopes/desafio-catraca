# F07 — Painel de gestão e indicadores · Spec

> F07 mostra ao organizador seis indicadores do evento, calculados por **uma única consulta somente leitura** sobre os ingressos reais, com o preço histórico de cada um. Não tem tabela própria nem fórmula paralela: o número de vagas é o mesmo da vitrine e da API, e estornos nunca contam como receita.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F07 / W6 |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §20, §25.7, §26.9](../../PRD.md#20-f07--painel-de-gestão-e-indicadores); [architecture.md §18](../../architecture.md#18-painel-e-indicadores); C-14; ADR-010 (**Proposed**); [P04] 7.28 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Indicadores coerentes com as vendas e com os ingressos reais, para os dois canais, antes e depois de check-ins e cancelamentos.

## 3. Contexto de negócio

Falha F3: estornos contados como receita. Painel com fonte de verdade própria diverge da vitrine; por isso F07 só lê.

## 4. Escopo

| Indicador | Definição ([P04]) | Cálculo |
|---|---|---|
| Confirmados | Ingressos `confirmed` | `count(*) FILTER (WHERE status='confirmed')` |
| Pendentes | Ingressos `pending` | `count(*) FILTER (WHERE status='pending')` |
| Check-ins | Ingressos `confirmed` com `checkedIn` verdadeiro | `count(*) FILTER (WHERE status='confirmed' AND checked_in)` |
| Vagas disponíveis | Lotação menos pendentes e confirmados; zero se cancelado | `CASE WHEN e.status='cancelled' THEN 0 ELSE e.capacity − (pending+confirmed) END` |
| Receita | Soma do preço histórico dos `confirmed` | `coalesce(sum(price_cents) FILTER (WHERE status='confirmed'),0)` |
| Estornados | Ingressos `refunded` | `count(*) FILTER (WHERE status='refunded')` |

Consolidação de vitrine e API; preço histórico; recusados e estornados fora da receita; estornados fora de Confirmados e de Check-ins; consistência com a ocupação; isolamento por organizador; painel exibido como seção da página de gestão `/organizer/events/:eventId` (R12).

## 5. Fora de escopo

Tabela de agregados; tempo real; gráficos; exportação; indicadores por canal.

## 6. Atores

Organizador dono.

## 7. Requisitos associados

RF-027, RF-028; RNF-005.

## 8. Regras de negócio

| Regra | Texto | Uso |
|---|---|---|
| R12 | [P02][P03][P04] definições acima | Central |
| R03, R04, R05 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R13 | [P02] | Só o dono |

## 9. Invariantes

INV-008, INV-012; coerência com INV-001..004.

## 10. Referências arquiteturais

C-14 `DashboardQuery`; ADR-010 (consulta única, `READ ONLY`) **Proposed**; exceção somente leitura de acesso a `events` e `tickets` ([integration-contracts.md §1](../../architecture/integration-contracts.md#1-princípios-dos-contratos-internos)).

## 11. Dependências

DEP-013 (F01), DEP-014 (F02: CAP-F02-003, 005), DEP-015 (F03: CAP-F03-003, 005). Validação: VAL-006 (F04), VAL-007 (F05), VAL-008 (F06).

## 12. Provides

| Campo | CAP-F07-001 Indicadores do evento |
|---|---|
| Responsabilidade | Seis indicadores por evento |
| Consumidores | Organizador |
| Interface | `dashboard.api.DashboardQuery.metrics(eventId, organizerId)`; `GET /api/organizer/events/{id}/dashboard` |
| Entrada / Saída | `eventId`, ator / `EventMetrics{confirmed, pending, checkIns, availableSeats, revenueCents, refunded}` |
| Pré-condições | ator ORGANIZER |
| Pós-condições | nenhuma escrita |
| Erros | alheio/inexistente → 404 `not_found` |
| Invariantes | INV-012; vagas iguais às da vitrine e da API |
| Transação | uma instrução SQL, `READ ONLY` |
| Aceite | AC-F07-001..016 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-F01-001, 002 | F01 | Dono | `CurrentActor` | — | XAC-F01-F07-001 |
| CAP-F02-003, 005 | F02 | Evento próprio; seção na gestão | `organizer_id` no `WHERE`; `registerManagementSection` | — | XAC-F02-F07-001 |
| CAP-F03-003, 005 | F03 | Ocupação e preço histórico | colunas `status`, `price_cents` | sem dados reais | XAC-F03-F07-001..003, XAC-M-003 |
| CAP-F05-002 (validação) | F05 | `checked_in` | coluna | indicador sempre 0 | XAC-F05-F07-001 |
| CAP-F06-001, 002 (validação) | F06 | status do evento e estornos | colunas | — | XAC-F06-F07-001, XAC-M-004 |

## 14. Comportamentos esperados

| ID | Sequência | Resultado | Erros | Critérios |
|---|---|---|---|---|
| B-F07-01 Indicadores | uma consulta: `events e LEFT JOIN tickets t ... WHERE e.id=? AND e.organizer_id=? GROUP BY e.id` | 200 `EventMetrics` | 404 | AC-F07-002..012, 015 |
| B-F07-02 Seção | Seção na página de gestão `/organizer/events/:eventId` com os seis rótulos exatos; receita formatada `R$ 350,00` | página | 404 → "não encontrado" | AC-F07-001, 011, 016 |

## 15. Fluxos principais

Página de gestão → seção "Painel" com os seis indicadores; recarregar a página para atualizar.

## 16. Fluxos alternativos

Evento cancelado → Vagas 0, Receita só de `confirmed` (0 após o cancelamento), Estornados = ex-confirmados.

## 17. Cenários de exceção

Compras concorrentes: a consulta única vê um snapshot consistente; nunca vagas < 0.

## 18. Modelo de dados relevante

Somente leitura de `events` (`capacity`, `status`, `organizer_id`) e `tickets` (`status`, `checked_in`, `price_cents`). Nenhuma escrita, nenhuma tabela nova, nenhuma migration (faixa `V7_*` não usada).

## 19. Interfaces de integração

```text
dashboard.api
  record EventMetrics(int confirmed, int pending, int checkIns, int availableSeats, long revenueCents, int refunded)
  interface DashboardQuery { Optional<EventMetrics> metrics(UUID eventId, UUID organizerId); }
```

## 20. Contratos HTTP

| Método e rota | Sucesso | Erros |
|---|---|---|
| `GET /api/organizer/events/{eventId}/dashboard` | 200 `{"confirmed":3,"pending":0,"checkIns":0,"availableSeats":0,"revenueCents":35000,"refunded":0}` | 401, 403, 404 `not_found` |

Seção do painel: rótulos exatos "Confirmados", "Pendentes", "Check-ins", "Vagas disponíveis", "Receita", "Estornados"; `data-testid`: `metric-confirmed`, `metric-pending`, `metric-checkins`, `metric-available`, `metric-revenue`, `metric-refunded`.

## 21. Fronteiras transacionais

Leitura `READ ONLY` numa instrução.

## 22. Controle de concorrência

Sem lock: snapshot por instrução em `READ COMMITTED` basta para não ver estado parcial de uma transação ([ADR-010](../../adrs/ADR-010-dashboard-consistency.md)).

## 23. Segurança

Dono no `WHERE`; alheio 404; participante 403; visitante 401. Sem dados pessoais na resposta.

## 24. Observabilidade

`dashboard.viewed` com `eventId` (DEBUG); `authz.denied`.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F07-001 | Fórmulas | AC-F07-002..009, 012 | fixture com todos os status | valores exatos | IT |
| TS-F07-002 | R$ 350,00 | AC-F07-010, 011 | fixture 10000+10000+15000 | 35000 e "R$ 350,00" | IT, UT |
| TS-F07-003 | Somente leitura | AC-F07-014 | ArchUnit + inspeção | sem escrita | ARCH |
| TS-F07-004 | Consistência | AC-F07-015 | compras concorrentes e leituras | invariantes | CONC |
| TS-F07-005 | Cenários reais | XAC-F03-F07-*, F05/F06-F07 | fluxo completo | valores do contrato | IT, E2E |

## 26. Critérios de aceite individuais

AC-F07-001..016.

## 27. Critérios cross-feature

Todos com responsável **F07**, momento W6: XAC-F01-F07-001, XAC-F02-F07-001, XAC-F03-F07-001..003, XAC-F05-F07-001, XAC-F06-F07-001, XAC-M-003, XAC-M-004, XAC-M-008.

## 28. Restrições de implementação

Nenhuma escrita; nenhuma tabela de agregados; nenhuma fórmula de vagas diferente da de F02/F03; receita sempre de `tickets.price_cents`, nunca de `events.price_cents`.

## 29. Riscos e decisões em aberto

Fonte de verdade paralela (PRISK-04) mitigada por CT-F07-015; formatação monetária brasileira (Sup: `R$ 350,00`).

## 30. Entregáveis esperados

`dashboard/{application,web}`, seção do painel na página de gestão, testes TS-F07-*, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `cf98056` |
| Relatório mais recente | [EVAL-F07-001-20261130.md](evaluations/EVAL-F07-001-20261130.md) |
| Integração | PR [#31](https://github.com/igorblopes/desafio-catraca/pull/31), merge `a8c3c0f` |
| Handoff de implementação | [HO-F07-001-implementation.md](handoffs/HO-F07-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- Vagas disponíveis com `greatest(lotação − ocupadas, 0)`, como no SQL do ADR-010 e na regra da vitrine/API; difere da fórmula literal só em estado de sobrevenda (O-1).
- Seção do painel em todos os status do evento; botão "Atualizar indicadores" como complemento ao recarregar.
