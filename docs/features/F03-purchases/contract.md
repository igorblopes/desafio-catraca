# F03 — Compra de ingressos e pagamentos · Contrato de avaliação

> Verifica o núcleo de compra, o gateway simulado (inclusive no **tempo oficial**), "Meus ingressos", o isolamento entre participantes e a integração real com F01 e F02 (redução de lotação, preço histórico, esgotado). O fluxo HTTP oficial de concorrência é do contrato de F04; cancelamento e respostas tardias, do contrato de F06. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F03 / W3 |
| Versão do contrato | 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§16](../../PRD.md#16-f03--compra-de-ingressos-e-pagamentos), [§25.3](../../PRD.md#253-f03), [§26.2](../../PRD.md#262-identidade--ingressos-dep-002-dep-004), [§26.3](../../PRD.md#263-eventos--compras-dep-003-val-001) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F03-001..020; XAC-F01-F03-001, 002; XAC-F02-F03-001..007; AC-ENG-007. Regras: R03, R05, R06, R08, R09, R07, R11, R13 |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01, F02 `Concluída` |
| Ambiente | PROC-ENV no **modo padrão** (tempos oficiais). Itens marcados `[tempo oficial]` não podem ser executados no perfil `test` |
| Sessões | `orgA.jar`, `part.jar` (P1, seed), `part2.jar` (P2, cadastrado na avaliação), `anon.jar` |
| Eventos | Criados com [PROC-EVENT](../shared-test-procedures.md#4-proc-event--evento-de-teste-publicado), um por item |
| Cartões | `4000000000000001` (0001), `4000000000000002` (0002), `4000000000000003` (0003), `4000000000000004` (0004), `4000000000000099` (outro final) |
| Tempo | [PROC-TIME](../shared-test-procedures.md#7-proc-time--medição-temporal-gateway-e-cancelamento) |
| Padrões dos itens | Dependências = esta tabela; Pré-condições = PROC-ENV e sessões; Limpeza = nenhuma (evento novo por item); Veredito = _reservado ao avaliador_ |

Compra pela vitrine nos procedimentos: `call part.jar POST /api/me/events/$EV/purchases '{"cardNumber":"<cartão>"}'`.

## 12. Itens verificáveis

#### CT-F03-001 — Compra válida, estado pendente e ocupação imediata
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-001, XAC-F02-F03-002 · **Regras:** R07 · **Momento:** W3
- **Dados:** evento lotação 5; cartão 0003 (para que o status ainda esteja pendente durante as leituras).
- **Procedimento:** comprar; em seguida `GET /api/public/events/$EV`; `select status, participant_id, channel from tickets where event_id=$EV`.
- **Resultado esperado:** 202 com `status="pending"`, `ticketId`, `code`; `availableSeats=4` já na leitura seguinte; ingresso do participante P1, canal `storefront`.
- **Reprovação:** vaga não ocupada enquanto `pending`; outro status.
- **Evidências:** respostas; SQL.

#### CT-F03-002 — Resposta independente do gateway `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-002 · **Momento:** W3
- **Procedimento:** 3 compras com 0003 medindo `t_resp − t_req`; durante a espera, `select count(*) from pg_stat_activity where state like 'idle in transaction%'` a cada segundo por 10 s.
- **Resultado esperado:** todas as respostas < 1,0 s com `pending`; nenhuma sessão `idle in transaction` persistente (> 1 s) ligada à aplicação.
- **Evidências:** tempos; amostras SQL.

#### CT-F03-003 — Unicidade do código
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-003 · **Momento:** W3
- **Procedimento:** evento lotação 50; 50 compras (0002, para não exigir espera); `select count(distinct code), count(*) from tickets where event_id=$EV`; `\d tickets` mostra `UNIQUE(code)`.
- **Resultado esperado:** 50 e 50; restrição presente; códigos alfanuméricos maiúsculos.
- **Evidências:** SQL.

#### CT-F03-004 — Um ingresso por operação
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-004 · **Momento:** W3
- **Procedimento:** comprar com corpo `{"cardNumber":"...","quantity":3}`; contar ingressos; E2E: formulário não tem campo de quantidade.
- **Resultado esperado:** 1 ingresso (campo extra ignorado); nenhuma opção de quantidade na tela.
- **Evidências:** SQL; screenshot.

#### CT-F03-005 — Cartão inválido rejeitado antes da criação do ingresso
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-005 · **Regras:** R06 · **Momento:** W3
- **Dados:** `400000000000001` (15), `40000000000000011` (17), `4000-0000-0000-0001`, `4000 0000 0000 0001`, `400000000000000A`, `""`, ausente.
- **Procedimento:** comprar com cada um; contar `tickets` e `payment_jobs` do evento; ler `availableSeats`.
- **Resultado esperado:** 422 `invalid_request` em todos; 0 ingressos; 0 jobs; vagas inalteradas.
- **Evidências:** tabela entrada → status; SQL.

#### CT-F03-006 — Aprovação, final 0001 `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-006 · **Momento:** W3
- **Procedimento:** 3 compras com 0001; PROC-TIME (polling de `GET /api/me/tickets/{id}`); SQL de `created_at`, `due_at`, `status_changed_at`.
- **Resultado esperado:** para cada ingresso: `due_at − created_at` ∈ [2,0; 4,0] s; `status_changed_at − due_at` ∈ [0; 1,0] s; `pending` em toda observação antes de 2,0 s; `confirmed` observado até **5,0 s** (exigência do brief).
- **Evidências:** tabela temporal; SQL.

#### CT-F03-007 — Recusa, final 0002, e liberação de vaga `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-007, XAC-F02-F03-006 · **Regras:** R07 · **Momento:** W3
- **Dados:** evento lotação 1.
- **Procedimento:** comprar com 0002; P2 tenta comprar imediatamente (esperado 409); aguardar a recusa (PROC-TIME); ler `availableSeats`; P2 compra de novo.
- **Resultado esperado:** primeira compra 202; tentativa imediata de P2 409 `sold_out`; `declined` entre 2,0 e 5,0 s depois da compra; vitrine volta a 1 vaga; nova compra de P2 202.
- **Evidências:** respostas; tabela temporal.

#### CT-F03-008 — Pagamento lento aprovado, final 0003 `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-008 · **Momento:** W3
- **Procedimento:** 2 compras com 0003; polling a cada 250 ms por até 45 s.
- **Resultado esperado:** `pending` em toda observação antes de 30,0 s; `due_at − created_at` ∈ [30; 40] s; `confirmed` observado até 41,0 s.
- **Evidências:** tabela temporal.

#### CT-F03-009 — Pagamento lento recusado, final 0004 `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-009 · **Momento:** W3
- **Procedimento:** como CT-F03-008 com 0004; ler `availableSeats` antes e depois.
- **Resultado esperado:** `declined` com `due_at − created_at` ∈ [30; 40] s; vaga ocupada durante a espera e liberada depois.
- **Evidências:** tabela temporal; vagas.

#### CT-F03-010 — Outros finais `[tempo oficial]`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-010 · **Momento:** W3
- **Procedimento:** compras com `...0099` e `...0005`.
- **Resultado esperado:** `due_at − created_at` ∈ [2,0; 4,0] s; `declined` observado até 5,0 s.
- **Evidências:** tabela temporal.

#### CT-F03-011 — Tempos oficiais por padrão
- **Tipo:** documental + assíncrono · **Obrigatório** · **Critérios:** AC-F03-011, AC-ENG-007 · **Momento:** W3 (reexecutado em CT-HML-014)
- **Procedimento:** inspecionar `docker-compose.yml` e `application*.yml`: padrão sem perfil `test`; faixas `2s..4s` e `30s..40s` no perfil padrão; redução só em `application-test.yml`; CT-F03-006 e CT-F03-008 executados neste ambiente; relatório de ASYNC-07 do gate.
- **Resultado esperado:** configuração efetiva oficial; reduzida só no perfil `test`; ASYNC-07 verde.
- **Reprovação:** perfil `test` ativo no `up`; faixa reduzida no padrão.
- **Evidências:** trechos de configuração; saída de `env`; relatório.

#### CT-F03-012 — Rejeição quando não há vagas
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-012, XAC-F02-F03-003 · **Regras:** R07 · **Momento:** W3
- **Dados:** evento lotação 2.
- **Procedimento:** duas compras reais (0001); terceira compra; contar ingressos; visitante abre `/`.
- **Resultado esperado:** terceira → 409 `sold_out`; 2 ingressos; vitrine mostra "Ingressos esgotados" e `availableSeats=0`.
- **Evidências:** respostas; SQL; screenshot.

#### CT-F03-013 — Evento indisponível
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-013, XAC-F02-F03-001 · **Regras:** R11 · **Momento:** W3
- **Procedimento:** comprar em: rascunho criado por F02; uuid inexistente; `abc`; evento publicado marcado `cancelled` por fixture.
- **Resultado esperado:** 404 `event_not_available` nos quatro; nenhum ingresso. (Com cancelamento real: CT-F06-011.)
- **Evidências:** respostas; SQL; SQL da fixture.

#### CT-F03-014 — Preservação do preço histórico
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F03-014, XAC-F02-F03-005 · **Regras:** R12 (consumo futuro) · **Momento:** W3
- **Procedimento:** evento a 10000; compra A (0001); organizador muda o preço para 15000 (rota de F02); compra B (0001); `select price_cents from tickets where event_id=$EV order by created_at`; `GET /api/me/tickets`.
- **Resultado esperado:** A = 10000, B = 15000, inclusive depois da alteração; "Meus ingressos" mostra os mesmos valores.
- **Evidências:** respostas; SQL.

#### CT-F03-015 — Consulta dos próprios ingressos
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F03-015 · **Momento:** W3
- **Procedimento:** E2E: P1 compra com 0001 pela tela; em "Meus ingressos" vê "pendente"; recarrega a página até 5 s depois da compra.
- **Resultado esperado:** cada linha mostra o nome do evento, o código do ingresso (igual ao devolvido na compra) e o rótulo (`data-testid="ticket-status"`): "pendente" e, em até 5 s, "confirmado". A tela não mostra o valor da API (`pending`, `confirmed`).
- **Evidências:** screenshots antes e depois; relatório Playwright.

#### CT-F03-016 — Participante vê só os próprios ingressos
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F03-016, XAC-F01-F03-001 · **Regras:** R13 · **Momento:** W3
- **Procedimento:** P1 e P2 compram; P1 `GET /api/me/tickets`; P1 `GET /api/me/tickets/<ticketId de P2>`; organizador A `GET /api/me/tickets`; E2E: P1 abre `/me/tickets`.
- **Resultado esperado:** lista de P1 só com os seus; detalhe de P2 → 404 `ticket_not_found`; organizador → 403.
- **Evidências:** respostas; screenshot.

#### CT-F03-017 — Resultado aplicado só a `pending`
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-F03-017 · **Regras:** R11 · **Momento:** W3 (versão integrada com cancelamento: CT-F06-011, 012)
- **Procedimento:** 1. Compra 0001 até `confirmed`; reagendar o job por SQL (`update payment_jobs set state='scheduled', due_at=now() where ticket_id=:t`); aguardar 2 s. 2. Compra 0003; marcar o ingresso `cancelled` por fixture; aguardar o vencimento (≤ 41 s).
- **Resultado esperado:** 1: status continua `confirmed`; job `done` com `ignored_not_pending`. 2: status continua `cancelled`; job `ignored_not_pending`.
- **Evidências:** SQL antes e depois; logs `payment.late_response_ignored`.

#### CT-F03-018 — Garantia de concorrência do núcleo
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** AC-F03-018, XAC-FND-F03-001 · **Regras:** R07 · **Momento:** W3
- **Procedimento:** 1. Relatório do gate G4 para TS-F03-009 (N=20). 2. Pela vitrine: evento lotação 5; 30 compras simultâneas com 30 participantes cadastrados na avaliação (script `xargs -P 30` com um cookie jar por participante).
- **Resultado esperado:** G4: 20 repetições com exatamente 5 aceitas e 25 esgotadas; vitrine: 5 × 202 e 25 × 409 `sold_out`; 5 ingressos no banco.
- **Evidências:** relatório G4; contagem de códigos; SQL.

#### CT-F03-019 — Visitante não compra e ator vem da sessão
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F03-019 (Sup), XAC-F01-F03-002 · **Regras:** R13 · **Momento:** W3
- **Procedimento:** `anon.jar` compra; P1 compra enviando `{"cardNumber":"...","participantId":"<id de P2>"}`; E2E: visitante clica em comprar.
- **Resultado esperado:** visitante 401 e UI leva ao login; ingresso da segunda compra tem `participant_id` = P1.
- **Evidências:** respostas; SQL; screenshot.

#### CT-F03-020 — Pagamento sobrevive a reinício (Comp)
- **Tipo:** assíncrono · **Comp** · **Critérios:** AC-F03-020 · **Momento:** W3
- **Procedimento:** compra 0003; `docker compose -p $PROJECT restart api` em até 5 s; aguardar até 45 s.
- **Resultado esperado:** ingresso `confirmed` uma única vez; job `done`; nenhum ingresso preso em `pending`.
- **Evidências:** SQL; logs.

#### CT-F03-021 — Redução de lotação com compras reais
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F02-F03-004 · **Regras:** R07 · **Momento:** W3 (VAL-001)
- **Procedimento:** lotação 5; 2 compras 0003 (ficam `pending`) e 1 compra 0001 (aguardar `confirmed`); organizador reduz para 2; depois para 3.
- **Resultado esperado:** 2 → 409 `capacity_below_occupied`; 3 → 200; vitrine mostra 0 vagas.
- **Evidências:** respostas; SQL.

#### CT-F03-022 — Alteração de lotação concorrente com compras
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** XAC-F02-F03-007 · **Regras:** R07 · **Momento:** W3
- **Procedimento:** lotação 10; disparar 20 compras simultâneas (participantes distintos) e, no meio, `PUT` reduzindo a lotação para 5; amostrar `select capacity, (select count(*) from tickets where event_id=e.id and status in ('pending','confirmed')) from events e where id=$EV` a cada 100 ms durante o teste; repetir 5 vezes em eventos novos. Complementar: relatório CONC-04 do G4.
- **Resultado esperado:** em nenhuma amostra ocupadas > lotação; ao final, ocupadas ≤ lotação final; respostas só 202, 409 `sold_out` ou 409 `capacity_below_occupied`.
- **Evidências:** amostras; contagens; relatório G4.

## 13. Evidências obrigatórias

Respostas HTTP, tabelas temporais com os sete instantes, SQL, screenshots, `reports/` (G4 e ASYNC-07), logs filtrados por `eventId`.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F03-001 | R07 | CT-F03-001 | HTTP + SQL | W3 |
| AC-F03-002 | — | CT-F03-002 | tempos | W3 |
| AC-F03-003 | — | CT-F03-003 | SQL | W3 |
| AC-F03-004 | — | CT-F03-004 | SQL + E2E | W3 |
| AC-F03-005 | R06 (gateway: 16 dígitos) | CT-F03-005 | HTTP + SQL | W3 |
| AC-F03-006 | — | CT-F03-006 | temporal | W3 |
| AC-F03-007 | R07 | CT-F03-007 | temporal | W3 |
| AC-F03-008 | — | CT-F03-008 | temporal | W3 |
| AC-F03-009 | R07 | CT-F03-009 | temporal | W3 |
| AC-F03-010 | — | CT-F03-010 | temporal | W3 |
| AC-F03-011 | — | CT-F03-011 | configuração | W3, HML |
| AC-F03-012 | R07 | CT-F03-012 | HTTP | W3 |
| AC-F03-013 | R11 | CT-F03-013 | HTTP | W3 |
| AC-F03-014 | R12 | CT-F03-014 | SQL | W3 |
| AC-F03-015 | R13 | CT-F03-015 | E2E | W3 |
| AC-F03-016 | R13 | CT-F03-016 | HTTP | W3 |
| AC-F03-017 | R11 | CT-F03-017 | SQL + log | W3 |
| AC-F03-018 | R07 | CT-F03-018 | G4 + HTTP | W3 |
| AC-F03-019 | R13 | CT-F03-019 | HTTP + E2E | W3 |
| AC-F03-020 | — | CT-F03-020 (Comp) | SQL | W3 |
| AC-ENG-007 | — | CT-F03-011 | configuração | W3, HML |

## 15. Mapeamento dos critérios cross-feature

| Critério | Item | Momento |
|---|---|---|
| XAC-F01-F03-001 | CT-F03-016 | W3 |
| XAC-F01-F03-002 | CT-F03-019 | W3 |
| XAC-F02-F03-001 | CT-F03-013 | W3 |
| XAC-F02-F03-002 | CT-F03-001 | W3 |
| XAC-F02-F03-003 | CT-F03-012 | W3 |
| XAC-F02-F03-004 | CT-F03-021 | W3 |
| XAC-F02-F03-005 | CT-F03-014 | W3 |
| XAC-F02-F03-006 | CT-F03-007 | W3 |
| XAC-F02-F03-007 | CT-F03-022 | W3 |

Critérios integrados de pagamento × cancelamento → contrato F06 (W5). Concorrência HTTP oficial → contrato F04 (W4).

**Fundação (BRF-06):** XAC-FND-F03-001 → CT-F03-018 (W3).

## 16. Estratégia de avaliação

Comportamento por HTTP e SQL; tempo pelo PROC-TIME no modo padrão; concorrência por disparo real. Testes do implementador entram como evidência adicional só quando reexecutados pelo avaliador.

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Item `[tempo oficial]` executado no perfil `test` = BLOCKED (não PASS). Aprovação: CT-F03-001..022 em PASS.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Reavaliação completa (o núcleo afeta todos os itens).
