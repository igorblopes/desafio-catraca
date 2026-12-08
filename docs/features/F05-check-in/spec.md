# F05 — Check-in de participantes · Spec

> F05 libera a entrada só a quem tem direito, uma única vez. O organizador dono do evento informa o código do ingresso; o backend aplica a precedência obrigatória e devolve uma de cinco mensagens literais; só "Entrada liberada" marca `checkedIn`, sem nunca alterar o status de negócio do ingresso. Roda em paralelo com F04 (W4) e não depende dela para começar.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F05 / W4 (paralela com F04) |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §18, §25.5, §26.5–26.6](../../PRD.md#18-f05--check-in-de-participantes); [architecture.md §17](../../architecture.md#17-check-in); [concurrency.md §8](../../architecture/concurrency.md#8-check-in-concorrente); C-12; ADR-004, 006 (**Proposed**); [P04] 7.26 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Registrar check-ins atomicamente, com precedência e mensagens literais, para ingressos de qualquer canal.

## 3. Contexto de negócio

Falha F2: check-in permitido em evento cancelado. A precedência coloca "Evento cancelado" antes de qualquer verificação do ingresso (exceto pertencer ao evento).

## 4. Escopo

Consulta pelo código; identificação do evento (pela página de gestão); autorização do organizador dono; validação do pertencimento; verificação de status e de uso anterior; registro atômico; proteção contra check-ins simultâneos; ingressos de qualquer canal; seção de check-in na página de gestão (R10); alternativa autorizada: exibir "Evento cancelado" no lugar do campo de check-in.

## 5. Fora de escopo

Cancelamento (F06); mudança de status do ingresso; check-in por parceiro ou participante; desfazer check-in; leitura de QR code.

## 6. Atores

Organizador dono do evento.

## 7. Requisitos associados

RF-023, RF-024; RNF-008.

## 8. Regras de negócio

| Regra | Texto | Uso |
|---|---|---|
| R10 | [P02][P03][P04] precedência e mensagens | Comportamento central |
| R04 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R13 | [P02] | Só o dono do evento |

**Precedência obrigatória ([P04], mensagens literais):**

| Ordem | Condição | Mensagem | Código interno |
|---|---|---|---|
| 1 | Ingresso inexistente ou de outro evento | Ingresso inválido para este evento | `INVALID_FOR_EVENT` |
| 2 | Evento cancelado | Evento cancelado | `EVENT_CANCELLED` |
| 3 | Ingresso não confirmado | Ingresso não confirmado | `NOT_CONFIRMED` |
| 4 | Ingresso já utilizado | Ingresso já utilizado | `ALREADY_USED` |
| 5 | Ingresso válido | Entrada liberada | `ENTRY_ALLOWED` |

As mensagens ficam num único arquivo de constantes, compartilhado entre backend (resposta) e frontend (exibição vem da resposta, não é recalculada).

## 9. Invariantes

INV-009, INV-010, INV-015.

## 10. Referências arquiteturais

T-10; P3 (`lockOwnedForShare`); C-09 `findByCode`; C-10 `markCheckedIn`; C-12 `CheckInService`; pseudocódigo em [architecture.md §17](../../architecture.md#17-check-in).

## 11. Dependências

DEP-007 (F01), DEP-008 (F02: CAP-F02-003, 005), DEP-009 (F03: CAP-F03-002); FND (CAP-FND-002, 004, 005). **Não depende de F04.** Validação: VAL-002 (F04, IC-W4), VAL-005 (F06, W5), VAL-007 (F07, W6).

## 12. Provides

| Campo | CAP-F05-001 Registro de check-in | CAP-F05-002 `checkedIn` atualizado |
|---|---|---|
| Responsabilidade | Aplicar a precedência e registrar a entrada | Manter o atributo que F04 e F07 leem |
| Consumidores | Organizador | F04 (leitura), F07 (indicador) |
| Interface | `checkin.api.CheckInService.checkIn(eventId, code, actor)`; `POST /api/organizer/events/{id}/check-ins` | `tickets.checked_in` via `TicketQueries` |
| Entrada | `eventId`, `code` | — |
| Saída | `CheckInResult{outcome, message, ticketId?}` | `boolean` |
| Pré-condições | ator ORGANIZER | — |
| Pós-condições | `checked_in=true` só em `ENTRY_ALLOWED`; status inalterado em todos os casos | muda no máximo uma vez |
| Erros | evento alheio ou inexistente → 404 `not_found` (antes da precedência) | — |
| Invariantes | INV-009, 010, 015 | INV-015 |
| Transação | própria (T-10), lock S no evento | — |
| Aceite | AC-F05-001..013 | AC-F05-001 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-F01-001, 002 | F01 | Organizador | `CurrentActor`, prefixo | sem isolamento | XAC-F01-F05-001 |
| CAP-F02-003 | F02 | Evento do ator | `EventLocks.lockOwnedForShare` | — | XAC-F02-F05-001 |
| CAP-F02-005 | F02 | Ponto de entrada | `registerManagementSection` (seção `checkin`) | sem a seção na página | XAC-F02-F05-001 |
| CAP-F03-002 | F03 | Ingresso por código | `TicketQueries.findByCode` | só fixtures até W3 | XAC-F03-F05-001..005 |
| CAP-FND-004 | FND | Marcar entrada | `TicketLifecycle.markCheckedIn` | — | — |

## 14. Comportamentos esperados

| ID | Sequência | Resultado | Erros | Critérios |
|---|---|---|---|---|
| B-F05-01 Check-in | `BEGIN` → `lockOwnedForShare(eventId, ator)` (404 se vazio) → `findByCode(code normalizado: trim + maiúsculas)` → regra 1 → regra 2 (`ev.status`) → regra 3 → regra 4 → `markCheckedIn`; se 0 linhas, reler e reaplicar a precedência → `COMMIT` | 200 `{outcome, message}` | 404 `not_found`; 422 se `code` vazio | AC-F05-001..009, 012 |
| B-F05-02 Seção | Na página de gestão `/organizer/events/:eventId`: campo de código e área de mensagem; se o evento estiver `cancelled`, o campo é **substituído** pela mensagem "Evento cancelado" | mensagem literal da resposta | — | AC-F05-013 |

```mermaid
flowchart TD
    S["código informado"]:::par --> A{"evento do ator?"}:::chk
    A -->|não| N["404 not_found"]:::risk
    A -->|sim| R1{"ingresso existe e é deste evento?"}:::chk
    R1 -->|não| M1["Ingresso inválido para este evento"]:::risk
    R1 -->|sim| R2{"evento cancelado?"}:::chk
    R2 -->|sim| M2["Evento cancelado"]:::risk
    R2 -->|não| R3{"status confirmed?"}:::chk
    R3 -->|não| M3["Ingresso não confirmado"]:::risk
    R3 -->|sim| R4{"já utilizado?"}:::chk
    R4 -->|sim| M4["Ingresso já utilizado"]:::risk
    R4 -->|não| M5["Entrada liberada"]:::seq
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef risk fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

## 15. Fluxos principais

Organizador abre a página de gestão → informa o código na seção de check-in → vê a mensagem na mesma página.

## 16. Fluxos alternativos

Ingresso vendido pela API: mesmo fluxo, sem tratamento especial. Evento cancelado: página mostra "Evento cancelado" no lugar do campo; a rota continua respondendo pela precedência.

## 17. Cenários de exceção

Dois check-ins simultâneos: um `ENTRY_ALLOWED`, o outro reavalia e recebe `ALREADY_USED` ([concurrency.md §8](../../architecture/concurrency.md#8-check-in-concorrente)). Cancelamento em curso: o lock S espera o commit do cancelamento e então aplica a regra 2.

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Modifica | `tickets.checked_in`, `checked_in_at` (só via `markCheckedIn`) |
| Consulta | `events` (sob lock S), `tickets` |
| Proibido | `tickets.status`; qualquer outra coluna; tabelas de outros módulos |
| Migrations | Nenhuma prevista; faixa `V5_*` |

## 19. Interfaces de integração

```text
checkin.api
  enum CheckInOutcome { INVALID_FOR_EVENT, EVENT_CANCELLED, NOT_CONFIRMED, ALREADY_USED, ENTRY_ALLOWED }
  record CheckInResult(CheckInOutcome outcome, String message, UUID ticketId)
  interface CheckInService { Optional<CheckInResult> checkIn(UUID eventId, String code, Actor actor); } // vazio = 404
```

## 20. Contratos HTTP

| Método e rota | Corpo | Sucesso | Erros |
|---|---|---|---|
| `POST /api/organizer/events/{eventId}/check-ins` | `{"code":"K7Q2M9XA"}` | 200 `{"outcome":"ENTRY_ALLOWED","message":"Entrada liberada"}` (as cinco saídas são 200) | 401, 403, 404 `not_found`, 422 `invalid_request` |

Seção na página de gestão `/organizer/events/:eventId`; `data-testid`: `checkin-code-input`, `checkin-submit`, `checkin-message`, `checkin-event-cancelled`.

## 21. Fronteiras transacionais

T-10: lock S + precedência + UPDATE condicional numa transação.

## 22. Controle de concorrência

P3 + `UPDATE ... WHERE status='confirmed' AND NOT checked_in`; releitura quando 0 linhas. Prova: CONC-05.

## 23. Segurança

| Tema | Regra |
|---|---|
| Autorização | Prefixo `/api/organizer/**` + `lockOwnedForShare` (dono no `WHERE`) **antes** da precedência |
| Acesso alheio | 404, sem revelar se o código existe |
| Validação | `code` 1–32 caracteres |
| Logging | `checkin.result` com `eventId`, `ticketId`, `outcome`; nunca dados pessoais |

## 24. Observabilidade

`checkin.result`; `authz.denied`.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F05-001 | Precedência pura | AC-F05-002..008 | tabela com todas as combinações | mensagem da menor ordem | UT |
| TS-F05-002 | Registro | AC-F05-001, 012 | fixtures e ingressos reais (F03) | `checkedIn` só em liberada; status igual | IT |
| TS-F05-003 | Concorrência | AC-F05-009 | 10 simultâneos | 1 liberada | CONC-05 |
| TS-F05-004 | Isolamento | AC-F05-010, 011 | B, participante, visitante | 404/403/401 | IT |
| TS-F05-005 | UI | AC-F05-013 | 5 casos + evento cancelado (fixture) | textos literais | E2E |

## 26. Critérios de aceite individuais

AC-F05-001..013.

## 27. Critérios cross-feature

| Critério | Responsável | Momento |
|---|---|---|
| XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-001..005 | **F05** | W4 |
| XAC-F04-F05-001 | **F05** | IC-W4 |
| XAC-F04-F05-002 | F04 | IC-W4 |
| XAC-F05-F06-001..003, XAC-M-007 | F06 | W5 |
| XAC-F05-F07-001, XAC-M-004 | F07 | W6 |

## 28. Restrições de implementação

Não alterar `status`; não bloquear check-in por outro campo além de `events.status`; não depender de F04; só aditivo em interfaces congeladas; registrar a seção na página de gestão pelo registro de F02 (uma linha no agregador).

## 29. Riscos e decisões em aberto

RISK-005 (janela de cancelamento) resolvido pelo lock S; OPEN-P-07 resolvida pelo brief: a mensagem aparece no lugar do campo, na página de gestão; OPEN-P-12 (ingresso usado e cancelamento: F06).

## 30. Entregáveis esperados

`checkin/{application,web}`, constantes de mensagens, seção de check-in, testes TS-F05-*, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `12a191f` (reavaliado na `main` @ `b00037f`) |
| Relatório mais recente | [EVAL-F05-002-20261130.md](evaluations/EVAL-F05-002-20261130.md) (anterior: EVAL-F05-001) |
| Integração | PR [#21](https://github.com/igorblopes/desafio-catraca/pull/21), merge `3a3efe6` |
| Handoff de implementação | [HO-F05-001-implementation.md](handoffs/HO-F05-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- O código informado é normalizado (maiúsculas, espaços nas pontas); comportamento extra não contratual (O-3 da XFV-001).
- Resposta HTTP só com `outcome` e `message`; 422 (código inválido) antes de 404 (evento alheio).


## Alteração W7 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md), 2026-12-08)

> Seção **acrescentada**; o texto acima não foi alterado. Versão da spec: 0.3.0.

- **AC-F05-014.** Depois de cada resposta da R10 na página de gestão, a tela mostra, junto da mensagem literal (inalterada), o código verificado normalizado como o backend o leu (`trim` + maiúsculas), num elemento próprio (`checkin-checked-code`), e devolve o foco ao campo do código, vazio, para o próximo ingresso. Erros de validação ou técnicos não mostram código. Backend, rota, mensagens e precedência não mudam. Item de contrato: CT-F05-013.
