# F07 — Painel de gestão e indicadores · Contrato de avaliação

> Verifica os seis indicadores com dados controlados (fixture) e, principalmente, com as features reais: receita histórica de R$ 350,00, check-in, cancelamento, dois canais e o fluxo oficial de concorrência visto no painel. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F07 / W6 |
| Versão do contrato | 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§20](../../PRD.md#20-f07--painel-de-gestão-e-indicadores), [§25.7](../../PRD.md#257-f07), [§26.9](../../PRD.md#269-painel-dep-013015-val-006008) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F07-001..016; XAC-F01-F07-001, XAC-F02-F07-001, XAC-F03-F07-001..003, XAC-F05-F07-001, XAC-F06-F07-001, XAC-M-003, XAC-M-004, XAC-M-008. Regras: R03, R04, R05, R12, R13 |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01–F06 `Concluída` |
| Ambiente | PROC-ENV, modo padrão |
| Leitura | `DASH() { call orgA.jar GET /api/organizer/events/$1/dashboard; }` e a seção do painel na página `/organizer/events/$1` |
| Notação | Indicadores na ordem Confirmados / Pendentes / Check-ins / Vagas / Receita / Estornados |
| Padrões dos itens | Dependências = esta tabela; Pré-condições = PROC-ENV; Limpeza = nenhuma (evento novo por item); Veredito = _reservado ao avaliador_ |

Cada valor esperado é conferido **na API e na página** (os dois precisam bater).

## 12. Itens verificáveis

#### CT-F07-001 — Seis indicadores na página
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F07-001 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** E2E: abrir a página de gestão `/organizer/events/$EV`; o painel aparece nela, sem navegar para outra URL.
- **Resultado esperado:** rótulos exatos "Confirmados", "Pendentes", "Check-ins", "Vagas disponíveis", "Receita", "Estornados", cada um com valor.
- **Evidências:** screenshot.

#### CT-F07-002 — Fórmulas por status (fixture)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F07-002, 003, 004, 006, 008, 009, 012 · **Regras:** R12 · **Momento:** W6
- **Dados:** (a) lotação 10; ingressos: 2 `pending` (10000), 3 `confirmed` (10000, 10000, 15000; um com `checked_in`), 4 `declined`, 1 `cancelled`, 1 `refunded` com `checked_in` (fixture). (b) evento só com `pending`, `declined`, `cancelled`, `refunded`.
- **Procedimento:** `DASH` nos dois.
- **Resultado esperado:** (a) 3 / 2 / 1 / 5 / R$ 350,00 (`revenueCents=35000`) / 1. (b) Receita R$ 0,00; Confirmados 0.
- **Evidências:** respostas; screenshots; SQL da fixture.

#### CT-F07-003 — Check-in não mexe em outros números
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F07-005 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** evento com 2 `confirmed` reais; `DASH`; check-in de um (F05); `DASH`.
- **Resultado esperado:** só Check-ins muda (0 → 1).
- **Evidências:** respostas antes e depois.

#### CT-F07-004 — Vagas de evento cancelado (fixture)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F07-007 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** evento lotação 5 sem ingressos marcado `cancelled` por fixture; `DASH`.
- **Resultado esperado:** Vagas 0.
- **Evidências:** resposta.

#### CT-F07-005 — Receita R$ 350,00 por fixture e dinheiro exato
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F07-010, AC-F07-011 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** fixture com 2 `confirmed` a 10000 e 1 a 15000; `DASH`; relatório do teste unitário de formatação.
- **Resultado esperado:** `revenueCents=35000`; página "R$ 350,00" (duas casas, vírgula decimal).
- **Evidências:** resposta; screenshot; JUnit.

#### CT-F07-006 — Painel só do dono
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F07-013, XAC-F01-F07-001 · **Regras:** R13 · **Momento:** W6
- **Procedimento:** painel de um evento de A acessado por B, participante e visitante (API e página).
- **Resultado esperado:** 404 `not_found` / 403 / 401; nenhuma página com números.
- **Evidências:** respostas; screenshots.

#### CT-F07-007 — Somente leitura, sem fonte própria
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-F07-014 · **Momento:** W6
- **Procedimento:** G2; `grep -rniE "insert|update|delete|create table" backend/src/main/java/**/dashboard`; listar migrations.
- **Resultado esperado:** G2 verde; nenhuma escrita; nenhuma tabela de agregados.
- **Evidências:** saídas.

#### CT-F07-008 — Leitura consistente sob concorrência
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** AC-F07-015 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** lotação 5; 30 compras simultâneas (API) e, em paralelo, 50 leituras do painel a cada 50 ms.
- **Resultado esperado:** em toda leitura: Vagas ≥ 0 e Pendentes + Confirmados ≤ 5.
- **Evidências:** amostras.

#### CT-F07-009 — Atualiza ao recarregar
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F07-016 · **Momento:** W6
- **Procedimento:** E2E: painel aberto; nova compra 0001 em outra sessão; aguardar 6 s; recarregar.
- **Resultado esperado:** Confirmados +1 após recarregar (tempo real não é exigido).
- **Evidências:** screenshots.

#### CT-F07-010 — Cenário oficial de receita histórica e check-in
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F07-001, XAC-F05-F07-001 · **Regras:** R12 · **Momento:** W6 (reexecutado na HML)
- **Procedimento ([P04] 7.28):** evento lotação **3**, preço R$ 100,00; 2 compras reais 0001 (aguardar `confirmed`); organizador altera o preço para R$ 150,00; 1 compra real 0001 (aguardar); `DASH`; check-in válido de um ingresso; check-in repetido do mesmo código ("Ingresso já utilizado"); `DASH`.
- **Resultado esperado:** primeira leitura **3 / 0 / 0 / 0 / R$ 350,00 / 0**; após os check-ins, Check-ins **1** e demais inalterados.
- **Evidências:** respostas; screenshots; SQL de `price_cents`.

#### CT-F07-011 — Indicadores após cancelamento
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F06-F07-001 · **Regras:** R11, R12 · **Momento:** W6
- **Procedimento:** (a) [P04]: evento lotação 2 com 1 compra 0001 (aguardar `confirmed`) e 1 compra 0003 (ainda `pending`); cancelar; `DASH`. (b) [PRD]: evento lotação 4 com o cenário R$ 350,00 (3 confirmados) + 1 compra 0003 `pending`; cancelar; `DASH`.
- **Resultado esperado:** (a) **0 / 0 / 0 / 0 / R$ 0,00 / 1**. (b) 0 / 0 / 0 / 0 / R$ 0,00 / 3.
- **Evidências:** respostas; screenshots.

#### CT-F07-012 — Estornado com check-in não conta
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-M-004 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** 1 compra 0001; check-in; cancelar; `DASH`.
- **Resultado esperado:** Check-ins 0; Receita R$ 0,00; Estornados 1.
- **Evidências:** respostas.

#### CT-F07-013 — Painel acompanha a lotação editada
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F02-F07-001 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** lotação 5; 2 compras 0001; organizador aumenta para 8 pela página de gestão; abre o painel pelo link da página.
- **Resultado esperado:** Vagas 6.
- **Evidências:** screenshot; resposta.

#### CT-F07-014 — Status reais refletidos
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** XAC-F03-F07-002 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** lotação 5; compras 0001, 0002 e 0003; `DASH` logo após; `DASH` após 5 s; `DASH` após 41 s.
- **Resultado esperado:** logo após: 0 / 3 / 0 / 2 / R$ 0,00 / 0; após 5 s: 1 / 1 / 0 / 3 / R$ 100,00 / 0; após 41 s: 2 / 0 / 0 / 3 / R$ 200,00 / 0.
- **Evidências:** respostas com horário.

#### CT-F07-015 — Mesmas vagas em todo lugar
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F07-003 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** lotação 6; compras mistas (vitrine 0001, API 0003, vitrine 0002); comparar `availableSeats` da vitrine, `availableSeats` da API e Vagas do painel, imediatamente e após 6 s.
- **Resultado esperado:** três números iguais nas duas leituras.
- **Evidências:** respostas.

#### CT-F07-016 — Painel considera os dois canais
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-M-003, XAC-FND-F07-001 · **Regras:** R12 · **Momento:** W6
- **Procedimento:** evento novo; 1 compra 0001 pela vitrine e 1 pela API; aguardar; `DASH`.
- **Resultado esperado:** Confirmados 2; Receita = soma dos dois preços.
- **Evidências:** respostas.

#### CT-F07-017 — Fluxo oficial de concorrência visto no painel
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** XAC-M-008 · **Regras:** R07, R12 · **Momento:** W6 (e HML)
- **Procedimento:** executar [PROC-CONC-OFFICIAL](../shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07) (duas rodadas); para cada evento, polling do painel a cada 500 ms por até 10 s após a rodada.
- **Resultado esperado:** em cada evento, em até 10 s: Confirmados 5, Vagas 0, Receita = 5 × preço (R$ 500,00 com preço 10000).
- **Evidências:** saídas da concorrência; leituras do painel com horário.

## 13. Evidências obrigatórias

Respostas da API e screenshots da página para cada leitura; horários nas leituras temporais; SQL das fixtures.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F07-001 | R12 | CT-F07-001 | E2E | W6 |
| AC-F07-002 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-003 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-004 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-005 | R12 | CT-F07-003 | HTTP | W6 |
| AC-F07-006 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-007 | R12 | CT-F07-004 | HTTP | W6 |
| AC-F07-008 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-009 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-010 | R12 | CT-F07-005 | HTTP + E2E | W6 |
| AC-F07-011 | R12 | CT-F07-005 | JUnit + E2E | W6 |
| AC-F07-012 | R12 | CT-F07-002 | HTTP | W6 |
| AC-F07-013 | R13 | CT-F07-006 | HTTP + E2E | W6 |
| AC-F07-014 | — | CT-F07-007 | inspeção | W6 |
| AC-F07-015 | R12 | CT-F07-008 | amostras | W6 |
| AC-F07-016 | — | CT-F07-009 | E2E | W6 |

## 15. Mapeamento dos critérios cross-feature

| Critério | Item | Momento |
|---|---|---|
| XAC-F01-F07-001 | CT-F07-006 | W6 |
| XAC-F02-F07-001 | CT-F07-013 | W6 |
| XAC-F03-F07-001 | CT-F07-010 | W6, HML |
| XAC-F03-F07-002 | CT-F07-014 | W6 |
| XAC-F03-F07-003 | CT-F07-015 | W6 |
| XAC-F05-F07-001 | CT-F07-010 | W6 |
| XAC-F06-F07-001 | CT-F07-011 | W6, HML |
| XAC-M-003 | CT-F07-016 | W6 |
| XAC-M-004 | CT-F07-012 | W6 |
| XAC-M-008 | CT-F07-017 | W6, HML |

**Fundação (BRF-06):** XAC-FND-F07-001 → CT-F07-016 (W6).

## 16. Estratégia de avaliação

Fixtures só para as fórmulas isoladas (CT-F07-002, 004, 005); todos os XAC com compras, check-ins e cancelamentos reais.

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Aprovação: CT-F07-001..017 em PASS.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Reavaliação completa.
