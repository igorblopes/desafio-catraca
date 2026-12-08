# F04 — API de parceiros · Contrato de avaliação

> Verifica o contrato HTTP fixo **literalmente** (rotas, campos, tipos, status, códigos, corpo de erro e precedência), a equivalência com a vitrine e o **teste oficial de concorrência** em duas rodadas. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F04 / W4 (paralela) |
| Versão do contrato | 0.3.0 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md): CT-F04-022, W7); 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§17](../../PRD.md#17-f04--api-de-parceiros), [§25.4](../../PRD.md#254-f04), [§26.2](../../PRD.md#262-identidade--ingressos-dep-002-dep-004), [§26.4](../../PRD.md#264-compras--api-de-parceiros-dep-005-dep-006-val-009), [§26.6](../../PRD.md#266-api-de-parceiros--check-in-val-002-checkpoint-ic-w4) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F04-001..016; XAC-F01-F04-001, XAC-F02-F04-001, XAC-F03-F04-001..005, XAC-M-001, XAC-M-005, XAC-M-006, XAC-F04-F05-002. Regras: R02, R05, R06, R08, R09, R07, R11 |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01, F02, F03 `Concluída`; para CT-F04-021: F05 integrada (IC-W4) |
| Commit | Avaliação individual: commit candidato da branch `feature/F04-partner-api` (que parte de `wave-3-done`). IC-W4: commit da `main` com F04 e F05 |
| Ambiente | PROC-ENV, modo padrão |
| Chave | `KEY` do README; chave inválida: `invalida-eval`; chave inativa: fixture (CT-F01-007) |
| Eventos | Novos por item (PROC-EVENT) |
| Padrões dos itens | Dependências = esta tabela; Pré-condições = PROC-ENV; Limpeza = nenhuma (evento novo por item); Veredito = _reservado ao avaliador_ |

Atalhos: `P() { curl -s -w "\nHTTP %{http_code}\n" -H "X-Api-Key: $KEY" -H "Content-Type: application/json" "$@"; }`.

## 12. Itens verificáveis

#### CT-F04-001 — Listagem: campos
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-001 · **Momento:** W4
- **Procedimento:** evento publicado; `P $API/api/partner/events`.
- **Resultado esperado:** 200; cada item tem **exatamente** as chaves `id`, `name`, `startsAt`, `priceCents`, `availableSeats` (chaves extras = FAIL, pois alteram o contrato fixo).
- **Evidências:** resposta completa.

#### CT-F04-002 — Listagem: conjunto
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-002, XAC-F02-F04-001 · **Regras:** R02 (indício), R07 · **Momento:** W4
- **Dados:** evento rascunho; publicado com vagas; publicado esgotado (lotação 1 + 1 compra real).
- **Procedimento:** `GET /api/partner/events`; `GET /api/public/events`; comparar ids e vagas.
- **Resultado esperado:** rascunho ausente nos dois; publicado e esgotado presentes nos dois; esgotado com `availableSeats: 0`; mesmos conjuntos e mesmas vagas.
- **Evidências:** as duas respostas; diff.

#### CT-F04-003 — Compra aceita
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-003 · **Momento:** W4
- **Procedimento:** `P -X POST $API/api/partner/events/$EV/purchases -d '{"buyerEmail":"ana@example.com","cardNumber":"4000000000000001"}'`; SQL do ingresso.
- **Resultado esperado:** 202 com exatamente `ticketId`, `code`, `status="pending"`; no banco: canal `partner`, `participant_id` nulo, `partner_id` do parceiro da seed, `buyer_email='ana@example.com'`.
- **Evidências:** resposta; SQL.

#### CT-F04-004 — Consulta de ingresso
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-004 · **Momento:** W4
- **Procedimento:** consultar o ingresso de CT-F04-003 logo após a compra e 5 s depois.
- **Resultado esperado:** 200 com exatamente `ticketId`, `code`, `eventId`, `status`, `checkedIn`; `pending` e depois `confirmed`; `checkedIn=false`.
- **Evidências:** respostas.

#### CT-F04-005 — Ingresso inexistente
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-005 · **Momento:** W4
- **Procedimento:** consultar uuid aleatório e `abc`.
- **Resultado esperado:** 404 e corpo exatamente `{"error":"ticket_not_found"}` nos dois.
- **Evidências:** respostas.

#### CT-F04-006 — Autenticação nas três rotas
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F04-006, AC-F04-007, XAC-F01-F04-001 · **Momento:** W4
- **Procedimento:** as 3 rotas (com ids e corpo válidos) sem cabeçalho, com `invalida-eval`, com chave inativa (fixture) e com `$KEY`.
- **Resultado esperado:** 401 `{"error":"unauthorized"}` nas 9 chamadas inválidas; 2xx com `$KEY` (chave documentada no README).
- **Evidências:** tabela 4 × 3 de códigos e corpos.

#### CT-F04-007 — Corpo inválido
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-008 · **Momento:** W4
- **Dados:** sem `buyerEmail`; sem `cardNumber`; `buyerEmail":"ana"`; cartão com 15 e 17 dígitos; cartão com letra; JSON malformado (`{`); corpo vazio.
- **Procedimento:** comprar com cada um num evento com vagas; contar ingressos.
- **Resultado esperado:** 422 `{"error":"invalid_request"}` em todos; nenhum ingresso.
- **Evidências:** tabela entrada → resposta; SQL.

#### CT-F04-008 — Evento indisponível
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-009 · **Regras:** R11 (com F06 em CT-F06-011) · **Momento:** W4
- **Procedimento:** comprar (corpo válido) em uuid inexistente, em `abc` e em rascunho.
- **Resultado esperado:** 404 `{"error":"event_not_available"}`; nenhum ingresso.
- **Evidências:** respostas.

#### CT-F04-009 — Evento esgotado
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-010 · **Regras:** R07 · **Momento:** W4
- **Procedimento:** evento lotação 1; uma compra aceita; segunda compra.
- **Resultado esperado:** 409 `{"error":"sold_out"}`; 1 ingresso.
- **Evidências:** respostas; SQL.

#### CT-F04-010 — Precedência com condições simultâneas
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-011, AC-F04-012, AC-F04-013 · **Momento:** W4
- **Procedimento e resultado esperado:**

| Caso | Chave | Corpo | Evento | Esperado |
|---|---|---|---|---|
| a | ausente | inválido | inexistente | 401 `unauthorized` |
| b | inválida | válido | esgotado | 401 `unauthorized` |
| c | válida | inválido | inexistente | 422 `invalid_request` |
| d | válida | inválido (cartão 15 dígitos) | esgotado | 422 `invalid_request` |
| e | válida | válido | rascunho com lotação "cheia" por fixture | 404 `event_not_available` |
| f | válida | válido | esgotado | 409 `sold_out` |

- **Reprovação:** qualquer caso com outro código.
- **Evidências:** tabela preenchida com respostas.

#### CT-F04-011 — Tipos dos campos
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-014 · **Momento:** W4
- **Procedimento:** inspecionar com `node -e` os tipos JSON das respostas de CT-F04-001, 003 e 004.
- **Resultado esperado:** `priceCents` e `availableSeats` números inteiros; `checkedIn` booleano; `id`, `ticketId`, `code`, `eventId`, `status`, `name` strings; `startsAt` string ISO-8601 que representa o instante de início do evento. O brief mostra o formato com deslocamento (`2026-12-05T21:00:00-03:00`): `startsAt` deve ser ISO-8601 com deslocamento explícito e igual ao `starts_at` do banco.
- **Evidências:** saída do script de tipos.

#### CT-F04-012 — Status literais
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-F04-015 · **Momento:** W4
- **Procedimento:** fixtures de ingressos em cada status (`pending`, `confirmed`, `declined`, `cancelled`, `refunded`) num evento; consultar cada um.
- **Resultado esperado:** `status` exatamente igual ao valor do banco, em minúsculas.
- **Evidências:** respostas.

#### CT-F04-013 — Adaptador sem regra própria
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-F04-016 · **Momento:** W4
- **Procedimento:** G2 (ArchUnit); `grep -rn "FOR UPDATE\|count(\|JdbcClient\|payments" backend/src/main/java/**/partnerapi`; conferir que a compra chama `PurchaseService`; conferir as rotas declaradas.
- **Resultado esperado:** G2 verde; nenhum SQL nem acesso a `payments` em `partnerapi`; rotas idênticas às do contrato.
- **Evidências:** saídas; trecho do controller.

#### CT-F04-014 — Dois canais, mesma disponibilidade
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F04-001, XAC-F03-F04-004 · **Regras:** R07 · **Momento:** W4
- **Procedimento:** (a) lotação 3: 2 compras pela vitrine; `GET` API (vagas); 1 compra API; mais 1 compra API. (b) lotação 2: 2 compras API; visitante abre `/`; participante tenta comprar pela vitrine.
- **Resultado esperado:** (a) API mostra 1 vaga; 3ª compra 202; 4ª 409 `sold_out`. (b) vitrine mostra "Ingressos esgotados"; compra pela vitrine 409 `sold_out`.
- **Evidências:** respostas; screenshot.

#### CT-F04-015 — Ingresso da vitrine consultável pela API
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F04-002, XAC-FND-F04-001 · **Momento:** W4
- **Procedimento:** compra pela vitrine; `GET /api/partner/tickets/{ticketId}`; comparar com `GET /api/me/tickets/{ticketId}`.
- **Resultado esperado:** 200; `code`, `eventId` e `status` iguais nos dois canais.
- **Evidências:** respostas.

#### CT-F04-016 — Mesma máquina de estados pela API
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** XAC-F03-F04-003 · **Regras:** R07 · **Momento:** W4
- **Procedimento:** lotação 2; compras API com 0001 e 0002; polling até 5 s; ler vagas.
- **Resultado esperado:** `confirmed` e `declined` nas faixas do PROC-TIME; vagas voltam a 1.
- **Evidências:** tabela temporal; respostas.

#### CT-F04-017 — Mesma regra de cartão nos dois canais
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F03-F04-005 · **Momento:** W4
- **Procedimento:** cartões `400000000000001` e `400000000000000A` pela vitrine e pela API.
- **Resultado esperado:** vitrine 422 `invalid_request`; API 422 `{"error":"invalid_request"}`; nenhum ingresso.
- **Evidências:** respostas; SQL.

#### CT-F04-018 — Compra de parceiro não vai para conta de participante
- **Tipo:** segurança · **Obrigatório** · **Critérios:** XAC-M-001 · **Regras:** R13 · **Momento:** W4
- **Procedimento:** parceiro compra com `buyerEmail = $PART_EMAIL`; participante da seed abre `GET /api/me/tickets`; parceiro consulta o ingresso.
- **Resultado esperado:** ingresso **não** aparece para o participante; API devolve 200; `participant_id` nulo.
- **Evidências:** respostas; SQL.

#### CT-F04-019 — Teste oficial de concorrência (duas rodadas)
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** XAC-M-005 · **Regras:** R07 · **Momento:** W4 (reexecutado na HML; painel em CT-F07-017)
- **Procedimento:** [PROC-CONC-OFFICIAL](../shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07) com R = 1 e R = 2, cada uma em evento **novo** de lotação 5, cartão final 0001, modo padrão. Pode ser executado via `npm run eval:concurrency` [PLANEJADO], desde que a saída mostre o comando oficial.
- **Resultado esperado (cada rodada):** `5 202` e `25 409`; os 25 corpos 409 = `{"error":"sold_out"}`; nenhuma outra resposta; 5 ingressos no banco, cada um com 202 correspondente; em até 10 s, 5 `confirmed` e `availableSeats: 0`.
- **Reprovação:** qualquer desvio em qualquer rodada; aprovação de uma rodada só.
- **Evidências:** `conc-R1-codes.txt`, `conc-R2-codes.txt`, os 60 corpos, SQL, leituras pós-processamento com horário.

#### CT-F04-020 — Vitrine e API disputando as mesmas vagas
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** XAC-M-006 · **Regras:** R07 · **Momento:** W4
- **Procedimento:** lotação 5; 15 compras pela vitrine (15 participantes cadastrados) e 15 pela API, disparadas juntas (`xargs -P 30`); repetir em 3 eventos novos.
- **Resultado esperado:** em cada evento, exatamente 5 respostas de aceite no total (202 nos dois canais) e 25 `sold_out`; ocupadas = 5.
- **Evidências:** contagens por canal; SQL.

#### CT-F04-021 — API reflete `checkedIn` (IC-W4)
- **Tipo:** integração · **Obrigatório** · **Critérios:** XAC-F04-F05-002 · **Regras:** R10 · **Momento:** **IC-W4** (na avaliação individual: BLOCKED "aguarda F05 integrada")
- **Procedimento:** na `main` com F04 e F05: parceiro compra (0001) num evento do Organizador A; aguarda `confirmed`; consulta (`checkedIn=false`); organizador faz check-in com o `code` (rota de F05); consulta de novo.
- **Resultado esperado:** `checkedIn` `false` → `true`; `status` continua `confirmed`.
- **Evidências:** respostas antes e depois; resposta do check-in.

#### CT-F04-022 — `eval:concurrency` confere banco e log de outro ambiente local (W7)
- **Tipo:** harness · **Obrigatório** · **Critérios:** AC-F04-017 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md)) · **Regras:** R07 · **Momento:** W7
- **Procedimento:** (a) `node --test tests/concurrency/*.test.mjs` (teste automatizado, executado também no GATE-12); (b) com um ambiente subido numa pasta/`CATRACA_ENV` próprios (ex.: `CATRACA_ENV=evalenv CATRACA_HTTP_PORT=18080 ./scripts/up.sh` num clone separado), rodar a partir **de outra pasta** `npm run eval:concurrency -- --base http://localhost:18080 --env evalenv`; (c) a mesma chamada só com `--base`; (d) `--env` com identificador inválido e com ambiente inexistente.
- **Resultado esperado:** (a) testes PASS; (b) em cada rodada, as verificações "log do api" e "banco" aparecem como PASS (lidas do ambiente `catraca-evalenv`, sem nenhuma escrita nele), e o resultado final é PASS; (c) comportamento anterior: banco e log `NOT_RUN` e resultado final não PASS; (d) código de saída 2 (identificador inválido) e 3 (ambiente inexistente ou banco não saudável), com mensagem clara e sem disparar compras.
- **Evidências:** saída dos testes; `summary.txt` das execuções (b) e (c); saídas de (d).

## 13. Evidências obrigatórias

Respostas completas (status, cabeçalhos relevantes, corpo); arquivos da concorrência; SQL; hash do commit. Corpos de erro comparados byte a byte com o contrato.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F04-001 | — | CT-F04-001 | HTTP | W4 |
| AC-F04-002 | R02, R07 | CT-F04-002 | HTTP | W4 |
| AC-F04-003 | — | CT-F04-003 | HTTP + SQL | W4 |
| AC-F04-004 | — | CT-F04-004 | HTTP | W4 |
| AC-F04-005 | — | CT-F04-005 | HTTP | W4 |
| AC-F04-006 | — | CT-F04-006 | HTTP | W4 |
| AC-F04-007 | — | CT-F04-006 | HTTP | W4 |
| AC-F04-008 | — | CT-F04-007 | HTTP + SQL | W4 |
| AC-F04-009 | R11 | CT-F04-008 | HTTP | W4 |
| AC-F04-010 | R07 | CT-F04-009 | HTTP | W4 |
| AC-F04-011 | — | CT-F04-010 | HTTP | W4 |
| AC-F04-012 | — | CT-F04-010 | HTTP | W4 |
| AC-F04-013 | — | CT-F04-010 | HTTP | W4 |
| AC-F04-014 | — | CT-F04-011 | script de tipos | W4 |
| AC-F04-015 | — | CT-F04-012 | HTTP | W4 |
| AC-F04-016 | — | CT-F04-013 | G2 + inspeção | W4 |
| AC-F04-017 | R07 | CT-F04-022 | teste + execução | W7 |

## 15. Mapeamento dos critérios cross-feature

| Critério | Item | Momento |
|---|---|---|
| XAC-F01-F04-001 | CT-F04-006 | W4 |
| XAC-M-001 | CT-F04-018 | W4 |
| XAC-F02-F04-001 | CT-F04-002 | W4 |
| XAC-F03-F04-001 | CT-F04-014 | W4 |
| XAC-F03-F04-002 | CT-F04-015 | W4 |
| XAC-F03-F04-003 | CT-F04-016 | W4 |
| XAC-F03-F04-004 | CT-F04-014 | W4 |
| XAC-F03-F04-005 | CT-F04-017 | W4 |
| XAC-M-005 | CT-F04-019 | W4, HML |
| XAC-M-006 | CT-F04-020 | W4 |
| XAC-F04-F05-002 | CT-F04-021 | IC-W4 |

Dependentes de features futuras: XAC-F04-F06-001 e XAC-M-002 → F06 (W5); XAC-M-003, XAC-M-008 → F07 (W6).

**Fundação (BRF-06):** XAC-FND-F04-001 → CT-F04-015 (W4).

## 16. Estratégia de avaliação

Tudo por HTTP real no ambiente em containers; nenhum teste de contrato é aceito só com MockMvc. Duas avaliações previstas: individual (W4, CT-F04-021 BLOCKED) e IC-W4 (novo relatório que reexecuta o contrato inteiro, incluindo CT-F04-021).

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Avaliação individual pode sair "APROVADA PARCIALMENTE" só por CT-F04-021. Aprovação integral: CT-F04-001..021 em PASS no mesmo relatório.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Reavaliação após rebase com mudança de código: itens CT-F04-001..020 de novo.
