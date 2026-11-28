# F06 — Cancelamento de eventos e estornos · Contrato de avaliação

> Verifica a irreversibilidade, as transições dos ingressos em até 10 s, a proteção contra respostas tardias do gateway (tempo oficial, observação aos 45 s) e o efeito do cancelamento em todas as features já integradas: vitrine, compra, API de parceiros e check-in. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F06 / W5 |
| Versão do contrato | 0.1.0 |
| PRD | [§19](../../PRD.md#19-f06--cancelamento-de-eventos-e-estornos), [§25.6](../../PRD.md#256-f06), [§26.7](../../PRD.md#267-eventos-compras-e-cancelamento-dep-010012-val-003-val-004), [§26.8](../../PRD.md#268-cancelamento--check-in-val-005) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F06-001..011; XAC-F01-F06-001, XAC-F02-F06-001..004, XAC-F03-F06-001..006, XAC-F04-F06-001, XAC-F05-F06-001..003, XAC-M-002, XAC-M-007. Regras: R02, R05, R08 (texto PENDENTE, associação [P04]), R10, R11, R13 |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01–F05 `Concluída`; IC-W4 executado |
| Ambiente | PROC-ENV no **modo padrão**; itens `[tempo oficial]` não podem usar o perfil `test` |
| Sessões | `orgA.jar`, `orgB.jar`, `part.jar`, `anon.jar`; chave `KEY` |
| Cancelar | `CANCEL() { call orgA.jar POST /api/organizer/events/$1/cancel; }` |
| Tempo | [PROC-TIME](../shared-test-procedures.md#7-proc-time--medição-temporal-gateway-e-cancelamento): limite de 10 s após `t_cancel`; observação aos 45 s da compra lenta |
| Padrões dos itens | Dependências = esta tabela; Pré-condições = PROC-ENV; Limpeza = nenhuma (evento novo por item); Veredito = _reservado ao avaliador_ |

## 12. Itens verificáveis

#### CT-F06-001 — Cancela evento publicado
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F06-001 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** evento publicado sem ingressos; `CANCEL`; `GET /api/organizer/events/$EV`; SQL `status, cancelled_at`.
- **Resultado esperado:** 200 `{"status":"cancelled","pendingCancelled":0,"confirmedRefunded":0}`; `cancelled_at` preenchido.
- **Evidências:** respostas; SQL.

#### CT-F06-002 — Irreversível: edição e republicação bloqueadas
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-002, XAC-F02-F06-001, XAC-F02-F06-002 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** após cancelar: `PUT` mudando nome; `PUT` mudando preço; `PUT` mudando lotação; `POST .../publish`; `CANCEL` de novo; reler.
- **Resultado esperado:** `PUT` e `publish` → 409 `event_cancelled`; novo cancelamento → 409 `not_cancellable`; evento continua `cancelled` com os mesmos dados.
- **Evidências:** respostas; SQL antes e depois.

#### CT-F06-003 — Destino de cada ingresso (fixture)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-003, AC-F06-004, AC-F06-005 · **Regras:** R11 · **Momento:** W5
- **Dados:** evento publicado com 3 `confirmed`, 2 `pending`, 2 `declined` por fixture.
- **Procedimento:** `CANCEL`; `select status, count(*) ... group by status`.
- **Resultado esperado:** resposta com `pendingCancelled=2`, `confirmedRefunded=3`; banco: 3 `refunded`, 2 `cancelled`, 2 `declined`.
- **Evidências:** resposta; SQL.

#### CT-F06-004 — Prazo de 10 s com 100 ingressos (fixture)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-006 · **Regras:** R11 · **Momento:** W5
- **Dados:** 100 ingressos mistos (40 `confirmed`, 40 `pending`, 20 `declined`) por fixture.
- **Procedimento:** `t_cancel` = início do `CANCEL`; polling a cada 250 ms até 10 s de `select count(*) where status in ('pending','confirmed')`.
- **Resultado esperado:** contagem 0 na primeira leitura após a resposta 200 e em todas até 10 s; resposta em < 10 s.
- **Evidências:** tempos; amostras.

#### CT-F06-005 — Sai da vitrine e da listagem
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-007, XAC-F02-F06-003 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** evento visível em `/api/public/events`; `CANCEL`; `GET /api/public/events`; `GET /api/public/events/$EV`; E2E: `/` e `/events/$EV`.
- **Resultado esperado:** ausente da lista; detalhe 404 `not_found`; nenhum botão de compra.
- **Evidências:** respostas; screenshots.

#### CT-F06-006 — Só o dono cancela
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F06-008, XAC-F01-F06-001 · **Regras:** R13 · **Momento:** W5
- **Procedimento:** evento publicado de A; `orgB.jar`, `part.jar` e `anon.jar` chamam `cancel`; reler.
- **Resultado esperado:** B 404 `not_found`; participante 403; visitante 401; evento continua `published`.
- **Evidências:** respostas; SQL.

#### CT-F06-007 — Cancelar rascunho (resultado provisório)
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F06-009 (**PENDENTE**, OPEN-P-06) · **Momento:** W5
- **Procedimento:** criar rascunho; `CANCEL`.
- **Resultado esperado (provisório, proposta do PRD):** 409 `not_cancellable`; continua `draft`. Se o brief disser o contrário, este item muda de versão antes da avaliação.
- **Evidências:** resposta; SQL.

#### CT-F06-008 — Cancelamento após check-in (ingresso usado é estornado)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-010 (Sup, OPEN-P-12) · **Regras:** R10, R11 · **Momento:** W5
- **Procedimento:** compra real 0001; aguardar `confirmed`; check-in "Entrada liberada" (F05); `CANCEL`; SQL.
- **Resultado esperado:** ingresso `refunded` com `checked_in=true` preservado.
- **Evidências:** respostas; SQL.

#### CT-F06-009 — Vagas zero em todas as leituras
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F06-011 · **Regras:** R11 · **Momento:** W5 (painel em CT-F07-011)
- **Procedimento:** evento lotação 5 com 1 compra; `CANCEL`; ler vagas por `GET /api/organizer/events/$EV` (se exibir) e garantir que o evento não aparece com vagas em nenhum canal; `OccupancyQuery` não é usado para cancelado (inspeção da fórmula em `EventQueries`).
- **Resultado esperado:** nenhuma leitura expõe vagas > 0 para o evento cancelado.
- **Evidências:** respostas; trecho da fórmula.

#### CT-F06-010 — Página de gestão de evento cancelado
- **Tipo:** funcional · **Obrigatório** · **Critérios:** XAC-F02-F06-004 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** E2E: cancelar pela página (ação + confirmação); recarregar `/organizer/events/$EV`.
- **Resultado esperado:** `management-status` indica cancelado; nenhuma ação de editar, publicar ou cancelar visível.
- **Evidências:** screenshots antes e depois.

#### CT-F06-011 — Cenário oficial de cancelamento com pagamentos em andamento `[tempo oficial]`
- **Tipo:** assíncrono + integração · **Obrigatório** · **Critérios:** XAC-F03-F06-003, XAC-M-002, XAC-F04-F06-001, XAC-F05-F06-001 (e reforça XAC-F03-F06-001, 002) · **Regras:** R10, R11 · **Momento:** W5 (reexecutado na HML)
- **Procedimento ([P04] 7.27, passos 1–12):**
  1. Evento publicado (lotação 10, `priceCents` 10000).
  2. Compra **pela API** com cartão final **0003** (`T_slow`), registrando `t_req`.
  3. Compra **pela vitrine** com final **0001** (`T_fast`).
  4. Aguardar `T_fast` = `confirmed` (≤ 6 s).
  5. `CANCEL` antes da resposta de `T_slow` (até 25 s após o passo 2); registrar `t_cancel`.
  6. `GET /api/public/events` e `GET /api/partner/events`: evento ausente nos dois.
  7. Nova compra pela vitrine e pela API.
  8. `T_fast` consultado.
  9. `T_slow` consultado (vitrine/SQL e `GET /api/partner/tickets/{id}`).
  10. `PUT` e `publish` do evento.
  11. Check-in com o código de `T_fast`.
  12. Aos **45 s** de `t_req` de `T_slow`: consultar `T_slow` e o job.
- **Resultado esperado:** 6: ausente; 7: vitrine 404 `event_not_available`, API 404 `{"error":"event_not_available"}`, nenhum ingresso novo; 8: `refunded` em ≤ 10 s de `t_cancel`; 9: `cancelled` em ≤ 10 s, e a API devolve `status:"cancelled"`; 10: 409 `event_cancelled`; 11: "Evento cancelado"; 12: `T_slow` continua `cancelled`; `payment_jobs.result_note='ignored_not_pending'`.
- **Reprovação:** qualquer desvio, inclusive `T_slow` virar `confirmed` após o vencimento.
- **Evidências:** tabela temporal (instantes de todos os passos); respostas; SQL final; log `payment.late_response_ignored`.

#### CT-F06-012 — Recusa tardia não altera ingresso cancelado `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** XAC-F03-F06-004 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** compra com final **0004**; `CANCEL` em até 25 s; aguardar até 45 s da compra.
- **Resultado esperado:** ingresso `cancelled` após o cancelamento e continua `cancelled` (não `declined`) aos 45 s; job `ignored_not_pending`.
- **Evidências:** tabela temporal; SQL.

#### CT-F06-013 — Confirmados viram estornados e pendentes viram cancelados (ingressos reais)
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F06-001, XAC-F03-F06-002 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** evento com 3 compras reais 0001 (aguardar `confirmed`) e 2 compras reais 0003 (ainda `pending`); `CANCEL`.
- **Resultado esperado:** resposta `confirmedRefunded=3`, `pendingCancelled=2`; banco: 3 `refunded`, 2 `cancelled`.
- **Evidências:** resposta; SQL.

#### CT-F06-014 — Prazo e `declined` intacto com ingressos reais
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F06-006 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** compras reais `pending` (0003), `confirmed` (0001) e `declined` (0002, aguardar); `CANCEL` medindo; polling até 10 s.
- **Resultado esperado:** nenhum `pending`/`confirmed` em ≤ 10 s; `declined` continua `declined`.
- **Evidências:** tempos; SQL.

#### CT-F06-015 — Cancelamento concorrente com compras
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** XAC-F03-F06-005 · **Regras:** R11 · **Momento:** W5
- **Procedimento:** lotação 50; rajada de 30 compras (15 vitrine, 15 API) e `CANCEL` disparado no meio; registrar a resposta de cada compra; repetir em 3 eventos.
- **Resultado esperado:** toda compra 202 termina `cancelled` (ou `refunded`, se confirmou antes); compras posteriores ao commit → 404 `event_not_available`; nenhum `pending`/`confirmed` ao final; nenhum 5xx.
- **Evidências:** respostas com horário; SQL.

#### CT-F06-016 — Cancelamento × confirmação × check-in concorrentes
- **Tipo:** concorrência · **Comp** · **Critérios:** XAC-M-007 · **Regras:** R10, R11 · **Momento:** W5
- **Procedimento:** evento com 5 `confirmed` reais e 5 compras 0001 recém-feitas (vencendo em 2–5 s); durante a janela de vencimento, disparar `CANCEL` e 5 check-ins simultâneos; relatório CONC-06 (N=20).
- **Resultado esperado:** após o commit, nenhum `pending`/`confirmed`; nenhum `cancelled` volta a `confirmed`; check-ins processados depois do commit respondem "Evento cancelado"; check-ins anteriores "Entrada liberada" e ingresso `refunded` com `checked_in=true`.
- **Evidências:** respostas com horário; SQL; relatório G4.

#### CT-F06-017 — Cancelamento concorrente com alterações no evento (Comp)
- **Tipo:** concorrência · **Comp** · **Critérios:** — (origem [P04] 7.27; INV-006) · **Momento:** W5
- **Procedimento:** disparar simultaneamente `CANCEL` e 5 `PUT` (preço e lotação); repetir 5 vezes.
- **Resultado esperado:** evento termina `cancelled`; `PUT` posteriores ao commit → 409 `event_cancelled`; `PUT` anteriores aplicados antes do cancelamento; nenhum 5xx.
- **Evidências:** respostas com horário; SQL.

#### CT-F06-018 — Precedência R10 em evento cancelado (ingressos reais)
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F05-F06-002 · **Regras:** R10, R11 · **Momento:** W5
- **Procedimento:** evento X com ingresso real `pending` (0003) e ingresso real `confirmed` de outro evento Y do mesmo organizador; cancelar X; check-in em X com o código de Y; check-in em X com o código do ingresso de X.
- **Resultado esperado:** código de Y → "Ingresso inválido para este evento"; código de X → "Evento cancelado".
- **Evidências:** respostas.

#### CT-F06-019 — Alternativa autorizada na tela de check-in
- **Tipo:** funcional · **Obrigatório** · **Critérios:** XAC-F05-F06-003 · **Regras:** R10 · **Momento:** W5
- **Procedimento:** E2E: após cancelar pela página, abrir `/organizer/events/$EV/check-in`.
- **Resultado esperado:** `checkin-code-input` ausente; `checkin-event-cancelled` com o texto "Evento cancelado" (tela: proposta OPEN-P-07).
- **Evidências:** screenshot; relatório Playwright.

## 13. Evidências obrigatórias

Tabelas temporais (PROC-TIME) dos itens `[tempo oficial]`; respostas HTTP; SQL antes e depois; logs `event.cancelled` e `payment.late_response_ignored`; screenshots.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F06-001 | R11 | CT-F06-001 | HTTP + SQL | W5 |
| AC-F06-002 | R11 | CT-F06-002 | HTTP + SQL | W5 |
| AC-F06-003 | R11 | CT-F06-003 | SQL | W5 |
| AC-F06-004 | R11 | CT-F06-003 | SQL | W5 |
| AC-F06-005 | R11 | CT-F06-003 | SQL | W5 |
| AC-F06-006 | R11 | CT-F06-004 | tempos | W5 |
| AC-F06-007 | R11 | CT-F06-005 | HTTP + E2E | W5 |
| AC-F06-008 | R13 | CT-F06-006 | HTTP | W5 |
| AC-F06-009 | PENDENTE | CT-F06-007 | HTTP | W5 |
| AC-F06-010 | R10, R11 | CT-F06-008 | SQL | W5 |
| AC-F06-011 | R11 | CT-F06-009 | HTTP | W5 |

## 15. Mapeamento dos critérios cross-feature

| Critério | Item | Momento |
|---|---|---|
| XAC-F01-F06-001 | CT-F06-006 | W5 |
| XAC-F02-F06-001 | CT-F06-002 | W5 |
| XAC-F02-F06-002 | CT-F06-002 | W5 |
| XAC-F02-F06-003 | CT-F06-005 | W5 |
| XAC-F02-F06-004 | CT-F06-010 | W5 |
| XAC-F03-F06-001 | CT-F06-013 (e CT-F06-011) | W5 |
| XAC-F03-F06-002 | CT-F06-013 (e CT-F06-011) | W5 |
| XAC-F03-F06-003 | CT-F06-011 | W5 |
| XAC-F03-F06-004 | CT-F06-012 | W5 |
| XAC-F03-F06-005 | CT-F06-015 | W5 |
| XAC-F03-F06-006 | CT-F06-014 | W5 |
| XAC-F04-F06-001 | CT-F06-011 | W5 |
| XAC-F05-F06-001 | CT-F06-011 | W5 |
| XAC-F05-F06-002 | CT-F06-018 | W5 |
| XAC-F05-F06-003 | CT-F06-019 | W5 |
| XAC-M-002 | CT-F06-011 | W5 |
| XAC-M-007 | CT-F06-016 (Comp) | W5 |

Indicadores após cancelamento (XAC-F06-F07-001, XAC-M-004) → contrato F07, W6.

## 16. Estratégia de avaliação

Cenário oficial em tempo real (cerca de 1 minuto); concorrência por disparo real; nenhuma fixture nos XAC.

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Itens `[tempo oficial]` no perfil `test` = BLOCKED. CT-F06-007 depende de OPEN-P-06: com o resultado provisório PASS, o relatório registra a pendência. Aprovação: todos os itens obrigatórios (exceto CT-F06-016 e 017, complementares) em PASS.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Reavaliação completa.
