# F05 — Check-in de participantes · Contrato de avaliação

> Verifica a precedência e as cinco mensagens literais, o uso único sob concorrência, o isolamento por organizador e a integração com ingressos reais de F03 (W4) e da API de parceiros (IC-W4). O caso "evento cancelado" é exercitado aqui com fixture; com cancelamento real, no contrato de F06. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F05 / W4 (paralela) |
| Versão do contrato | 0.3.0 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md): CT-F05-013, W7); 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§18](../../PRD.md#18-f05--check-in-de-participantes), [§25.5](../../PRD.md#255-f05), [§26.5](../../PRD.md#265-compras--check-in-dep-007009), [§26.6](../../PRD.md#266-api-de-parceiros--check-in-val-002-checkpoint-ic-w4) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F05-001..013; XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-001..005, XAC-F04-F05-001. Regras: R04, R10, R13 |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01, F02, F03; para CT-F05-012: F04 integrada (IC-W4) |
| Ambiente | PROC-ENV, modo padrão |
| Eventos | X e Y do Organizador A; Z do Organizador B (PROC-EVENT) |
| Ingressos | Reais pela vitrine (cartões 0001, 0002, 0003) salvo indicação de fixture |
| Check-in | `CI() { call orgA.jar POST /api/organizer/events/$1/check-ins "{\"code\":\"$2\"}"; }` |
| Padrões dos itens | Dependências = esta tabela; Pré-condições = PROC-ENV, eventos e sessões; Limpeza = nenhuma; Veredito = _reservado ao avaliador_ |

Mensagens esperadas (comparação exata, incluindo acentos e maiúsculas): "Ingresso inválido para este evento", "Evento cancelado", "Ingresso não confirmado", "Ingresso já utilizado", "Entrada liberada".

## 12. Itens verificáveis

#### CT-F05-001 — Ingresso confirmado válido entra uma vez
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F05-001, XAC-F03-F05-003 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** compra real 0001 em X; aguardar `confirmed`; `CI X <code>`; SQL do ingresso; `CI X <code>` de novo; SQL.
- **Resultado esperado:** 1ª: 200 `ENTRY_ALLOWED` "Entrada liberada", `checked_in=true`, `status='confirmed'`; 2ª: "Ingresso já utilizado", nada muda.
- **Evidências:** respostas; SQL antes e depois.

#### CT-F05-002 — Ingresso inexistente
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-002 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** `CI X ZZZZZZZZ`; `CI X " k7q2m9xa "` com código inexistente em minúsculas e espaços.
- **Resultado esperado:** "Ingresso inválido para este evento" nos dois.
- **Evidências:** respostas.

#### CT-F05-003 — Ingresso de outro evento
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F05-003, XAC-F02-F05-001, XAC-F03-F05-004 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** ingresso real `confirmed` de X; E2E: abrir a página de gestão de Y e informar o código na seção de check-in; também `CI Y <code>`; SQL.
- **Resultado esperado:** "Ingresso inválido para este evento"; `checked_in` continua `false`.
- **Evidências:** screenshot; resposta; SQL.

#### CT-F05-004 — Evento cancelado (fixture)
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-004 · **Regras:** R10, R11 · **Momento:** W4 (com cancelamento real: CT-F06-011, CT-F06-018)
- **Procedimento:** evento W com ingresso `confirmed` real; por fixture, `events.status='cancelled'` e ingresso `refunded`; `CI W <code>`.
- **Resultado esperado:** "Evento cancelado".
- **Evidências:** SQL da fixture; resposta.

#### CT-F05-005 — Ingressos pendente e recusado
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F05-005, AC-F05-006, XAC-F03-F05-001, XAC-F03-F05-002 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** compra real 0003 (ainda `pending`): `CI`; compra real 0002, aguardar `declined`: `CI`.
- **Resultado esperado:** "Ingresso não confirmado" nos dois; nada muda.
- **Evidências:** respostas; SQL.

#### CT-F05-006 — Ingresso já utilizado
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-007 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** coberto pela 2ª chamada de CT-F05-001; repetir com um segundo ingresso para independência.
- **Resultado esperado:** "Ingresso já utilizado".
- **Evidências:** respostas.

#### CT-F05-007 — Combinações de precedência
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-008 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** (a) ingresso de X, check-in em evento C cancelado por fixture; (b) evento C cancelado com ingresso `pending` (fixture); (c) evento C cancelado com ingresso `confirmed` já utilizado (fixture); relatório do teste de tabela TS-F05-001.
- **Resultado esperado:** (a) "Ingresso inválido para este evento"; (b) e (c) "Evento cancelado"; TS-F05-001 cobre todas as combinações das 4 condições.
- **Evidências:** respostas; relatório JUnit.

#### CT-F05-008 — Tentativas simultâneas de check-in
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** AC-F05-009, XAC-F03-F05-005, XAC-FND-F05-001 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** ingresso real `confirmed`; 10 chamadas simultâneas (`seq 10 | xargs -P 10 ...` com o mesmo cookie jar); repetir em 5 ingressos; relatório CONC-05 (N=20).
- **Resultado esperado:** em cada rodada exatamente 1 "Entrada liberada" e 9 "Ingresso já utilizado"; `checked_in_at` único.
- **Evidências:** contagens por mensagem; SQL; relatório G4.

#### CT-F05-009 — Acesso por organizador não autorizado e papel
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F05-010, AC-F05-011, XAC-F01-F05-001 · **Regras:** R13 · **Momento:** W4
- **Procedimento:** com ingresso `confirmed` de X (Organizador A): B chama check-in em X; participante e visitante chamam; E2E: B, participante e visitante abrem `/organizer/events/X`; SQL.
- **Resultado esperado:** B → 404 `not_found` (sem mensagem da precedência); participante → 403; visitante → 401; páginas negadas; `checked_in=false`.
- **Evidências:** tabela de códigos; screenshots; SQL.

#### CT-F05-010 — Rejeição não altera estado
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F05-012 · **Regras:** R10 · **Momento:** W4
- **Procedimento:** para os casos de CT-F05-002..007, registrar `status`, `checked_in`, `checked_in_at` antes e depois.
- **Resultado esperado:** valores idênticos em todos os casos rejeitados.
- **Evidências:** tabela antes/depois.

#### CT-F05-011 — Mensagens na interface e alternativa autorizada
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-013 · **Regras:** R10 · **Momento:** W4 (com cancelamento real: CT-F06-019)
- **Procedimento:** E2E: executar pela página os casos liberada, já utilizado, inválido, não confirmado; para "Evento cancelado", abrir a página de gestão do evento cancelado por fixture. Todos os casos acontecem em `/organizer/events/$EV`.
- **Resultado esperado:** `checkin-message` com o texto literal de cada caso; no evento cancelado, `checkin-code-input` **ausente** e `checkin-event-cancelled` com "Evento cancelado" (na própria página de gestão; o brief aceita a mensagem no lugar do campo).
- **Evidências:** screenshots; relatório Playwright.

#### CT-F05-012 — Ingresso vendido pela API faz check-in (IC-W4)
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F04-F05-001 · **Regras:** R10 · **Momento:** **IC-W4** (avaliação individual: BLOCKED "aguarda F04 integrada")
- **Procedimento:** na `main` com F04 e F05: parceiro compra (0001) em X; aguarda `confirmed` via `GET /api/partner/tickets/{id}`; Organizador A faz check-in pela página com o `code`.
- **Resultado esperado:** "Entrada liberada"; `checked_in=true`; `status` continua `confirmed`.
- **Evidências:** respostas da API; screenshot; SQL.

#### CT-F05-013 — Resposta identifica o código verificado e o campo volta ao foco (W7)
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F05-014 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md)) · **Regras:** R10 · **Momento:** W7
- **Procedimento:** (a) testes do frontend (Vitest) com o ID no nome; (b) E2E ou manual em `/organizer/events/$EV`: check-in de um ingresso válido digitado em minúsculas e com espaços (ex.: `" k7q2m9xa "` de um código real), depois o mesmo código de novo, depois um código inexistente.
- **Resultado esperado:** a cada resposta da R10, `checkin-message` mantém o texto literal de CT-F05-011 (inalterado) e `checkin-checked-code` mostra o código verificado normalizado (maiúsculas, sem espaços); o campo `checkin-code-input` fica vazio e com foco; em erro de validação/técnico (`checkin-error`), `checkin-checked-code` não aparece; no evento cancelado, nada muda em relação a CT-F05-011.
- **Evidências:** saída dos testes; screenshots.

## 13. Evidências obrigatórias

Respostas HTTP com mensagem; SQL antes e depois; screenshots; relatórios G4/G5; SQL das fixtures.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F05-001 | R10 | CT-F05-001 | HTTP + SQL | W4 |
| AC-F05-002 | R10 | CT-F05-002 | HTTP | W4 |
| AC-F05-003 | R10 | CT-F05-003 | HTTP + E2E | W4 |
| AC-F05-004 | R10, R11 | CT-F05-004 | HTTP | W4 |
| AC-F05-005 | R10 | CT-F05-005 | HTTP | W4 |
| AC-F05-006 | R10 | CT-F05-005 | HTTP | W4 |
| AC-F05-007 | R10 | CT-F05-006 | HTTP | W4 |
| AC-F05-008 | R10 | CT-F05-007 | HTTP + JUnit | W4 |
| AC-F05-009 | R10 | CT-F05-008 | contagens | W4 |
| AC-F05-010 | R13 | CT-F05-009 | HTTP | W4 |
| AC-F05-011 | R13 | CT-F05-009 | HTTP + E2E | W4 |
| AC-F05-012 | R10 | CT-F05-010 | SQL | W4 |
| AC-F05-013 | R10 | CT-F05-011 | E2E | W4 |
| AC-F05-014 | R10 | CT-F05-013 | Vitest + E2E | W7 |

## 15. Mapeamento dos critérios cross-feature

| Critério | Item | Momento |
|---|---|---|
| XAC-F01-F05-001 | CT-F05-009 | W4 |
| XAC-F02-F05-001 | CT-F05-003 | W4 |
| XAC-F03-F05-001 | CT-F05-005 | W4 |
| XAC-F03-F05-002 | CT-F05-005 | W4 |
| XAC-F03-F05-003 | CT-F05-001 | W4 |
| XAC-F03-F05-004 | CT-F05-003 | W4 |
| XAC-F03-F05-005 | CT-F05-008 | W4 |
| XAC-F04-F05-001 | CT-F05-012 | IC-W4 |

Dependentes de features futuras: XAC-F05-F06-001..003 e XAC-M-007 → F06 (W5); XAC-F05-F07-001, XAC-M-004 → F07 (W6).

**Fundação (BRF-06):** XAC-FND-F05-001 → CT-F05-008 (W4).

## 16. Estratégia de avaliação

HTTP para a precedência e o isolamento; E2E para as mensagens na tela; disparo real para concorrência. Fixtures só nos itens marcados (casos individuais de evento cancelado).

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Avaliação individual pode sair "APROVADA PARCIALMENTE" só por CT-F05-012. Aprovação integral: CT-F05-001..012 em PASS no mesmo relatório (a avaliação do IC-W4 reexecuta o contrato inteiro).

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Após rebase com mudança de código, antes do IC-W4: reexecutar CT-F05-001..011.
