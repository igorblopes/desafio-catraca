# Regressão final independente — FINAL-REGRESSION-001 (Passo 23.2)

> Relatório **novo e imutável** da avaliação independente da Release Candidate do Catraca depois da estabilização do Passo 23.1. Não substitui os relatórios individuais: [EVAL-FND-002](../features/FND-foundation/evaluations/EVAL-FND-002-20261201.md), [harness evaluation-002](../validation/harness/evaluation-002.md) e [EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md). Evidências próprias em [final-regression-001/](final-regression-001/) e nas pastas de cada relatório. Nenhum código, teste, contrato, harness ou relatório histórico foi alterado.

## 1. Identificação

| Campo | Informação |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca |
| SHA homologado anteriormente | `80228231ea96debedbe3f936a99da7cff15534ff` (EVAL-HML-002, REPROVADA) |
| SHA candidato das correções | `ab13617170524579574b402a9333ad5b92c988de` (handoff `255e1bc`), branch `fix/release-hardening`; correção de produto anterior: `8035afac42f3623b706aceb00c75a05333006598` (FND, CHG-010, PR #39) |
| **SHA integrado e avaliado** | `main` @ `1690765a267037550c89bb1a44980b08cce449ff` (merge do PR #41 em 2026-12-01T12:17:34Z); conferido sem mudanças às 12:19Z e às 15:32Z |
| SHA que registra a avaliação | commit posterior na branch `docs/p23-2-final-regression` (base `1690765`) |
| Ambiente | Windows 11 Pro 10.0.26300 + Git Bash, Docker 29.9.2 / Compose 5.6.1, Git 2.55.0, Node v26.13.0; clones novos do GitHub fora da pasta de desenvolvimento |
| Data | 2026-12-01, 12:18–12:48Z e 15:32–15:50Z |
| Ferramenta / modelo | Claude Code (Remote Control na máquina do mantenedor) / `claude-opus-5-5` |
| Sessão | `e4c784ba-b279-4c0c-bff9-394511f5c852` |
| Contexto independente | sim: sessão nova, sem participação nas implementações nem nas correções dos Passos 21.2 (`local_…` do CHG-010) e 23.1 (`local_8a6dd962-…`); resultados do implementador não usados como evidência |

## 2. Escopo

Etapas 6.1–6.18 do pedido do Passo 23.2: auditoria do diff, reprodução das falhas do Passo 22, testes de regressão, impacto, reavaliação da FND, invariantes, segurança, concorrência, tempos, receita, contrato externo, regressão cross-feature, gates, integração, harness, homologação integral e auditoria final. Clones usados: `catraca-eval-fnd-2` e `-2b` (FND @ `8035afa`), `catraca-p232-harness` (harness @ `1690765`), `catraca-p232-hml` (homologação @ `1690765`).

## 3. Auditoria das alterações (6.1)

`8022823..1690765` = commits `b64d87e` (relatório EVAL-HML-002), `8a4526f` (modo `100755` do `repro.sh`), `ab13617` (relatório de estabilização, evidências, checkpoint HML, textos de situação), `255e1bc` (handoff), merges `8cf55d7` e `1690765`. Fora de `docs/`: só `AGENTS.md`, `README.md`, `project-state.json`. **Nenhum arquivo em `backend/`, `frontend/`, `tests/`, `scripts/`, `docker-compose.yml`, `.github/` ou `package.json`**; nenhum relatório `EVAL-*`/`evaluation-*` modificado, removido ou renomeado; o merge `1690765` não introduz diferença em relação a `255e1bc` (sem resolução de conflito). Desde a última validação do harness (`43709e3`), o produto mudou só em `SecurityConfiguration.java` e no teste novo `PartnerChainSessionIT.java` (CHG-010). Justificativas presentes (hardening-report, CHG-010); nenhum escopo novo; nenhum teste removido ou enfraquecido. Evidência: `6.1-diff-audit.txt`.

## 4. Falhas do Passo 22 (6.2)

| Falha original | Cenário | Esperado | Observado nesta avaliação | Veredito |
|---|---|---|---|---|
| HOM-FAIL-001 (GATE-01, `repro.sh` sem bit executável) | `./scripts/gates.sh` na `main` em clone limpo | código 0 | `100755` no Git; gates 17/17 código 0 **três vezes** na `main`/código idêntico (harness, homologação passo 17) e duas no candidato FND | **corrigida** |
| HOM-FAIL-002 (paralelismo da W4) | `check-parallelism.mjs` PRs #18 e #21 | as duas desigualdades verdadeiras | primeiro(F05) 23:58:23Z **não** é anterior a último(F04) 22:19:25Z | **aberta** (BLK-006; não corrigível retroativamente) |
| HOM-FAIL-003 (FND sem avaliação do código integrado) | avaliação independente de `8035afa` | relatório novo aprovando CT-FND-001..014 | **EVAL-FND-002 APROVADA** (14/14 PASS); no SHA `1690765` o estado ainda mostra FND `AWAITING_EVALUATION` até este registro ser integrado | **tratada por esta avaliação; pendente de integração** |
| HOM-FAIL-004 (textos de situação) | README, AGENTS.md, as-built no SHA | coerentes com o estado | coerentes (FND aguardando avaliação, HML reprovada, BLK-003/006) | **corrigida** |
| CT-HML-002 BLOCKED | sessão do implementador nos handoffs | IDs registrados | ausentes | **aberta** (não se inventam IDs) |
| F-H21-01 (Passo 21, motivo do PR #39) | chave de parceiro + cookie de pessoa | sessão preservada | 3 chamadas e 30 simultâneas: 0 `Set-Cookie`, `/me` 200; GATE-13 29/29 em 4 execuções completas | **corrigida** |

## 5. Testes de regressão (6.3) e impacto (6.4)

- `PartnerChainSessionIT` (3 casos) exercita a causa (cadeia 1 com cookie de pessoa), não detalhes internos, e não depende de valores fixos. **No commit `999372b` (teste sem a correção)**, num worktree descartável: `gates --only=G3` código 1, **2 falhas** (`partnerCallKeepsPersonSession`, `concurrentPartnerCallsKeepPersonSession`: o id da sessão mudou), o caso de controle passa. No candidato e na `main`: 3/3 verdes. O teste detecta a reintrodução. Evidência: `EVAL-FND-002/F-H21-01-detection/`.
- Impacto: `SecurityConfiguration` é da FND e afeta F01 (sessão e login), F04 (cadeia de parceiros, contrato fixo) e F07 (CT-F07-017). Reexecutados: autenticação e papéis (logins, 401/403, CSRF), contrato da F04 (passo 16, 401 nas 3 rotas, 422, 404, precedência), troca de id no login pelos testes da F01 no GATE-06, CT-F07-017 nas 4 execuções do GATE-13. O hardening não tocou em código, então não há consumidor novo afetado. Nenhum impacto não considerado encontrado.

## 6. Reavaliações individuais (6.5)

| Feature | Contrato | Relatório novo | SHA avaliado | Resultado |
|---|---|---|---|---|
| FND | 0.2.1 | EVAL-FND-002-20261201 | `8035afac42f3623b706aceb00c75a05333006598` (código idêntico ao da `main` `1690765`) | **APROVADA** (CT-FND-001..014 PASS) |
| Harness (Passo 21) | Passo 21 | evaluation-002 | `1690765a267037550c89bb1a44980b08cce449ff` | **APROVADO com ressalva** (HARNESS-015 BLOCKED, plataforma) |
| HML | 0.2.0 | EVAL-HML-003-20261201 | `1690765a267037550c89bb1a44980b08cce449ff` | **REPROVADA** (passo 18) |

F01–F07: nenhum código mudou desde as avaliações aprovadas (CHG-010 declara contratos inalterados); os comportamentos consumidos foram reexercitados no fluxo oficial e na regressão abaixo, sem falha. Não foram gerados relatórios novos para elas.

## 7. Matriz de regressão final (6.6–6.12)

| Categoria | Cenário | Regra | Feature | Esperado | Observado | Veredito | Evidência |
|---|---|---|---|---|---|---|---|
| Invariantes | ocupação ≤ lotação, 3 rodadas oficiais | R07 | F03/F04 | 5×202, 25×409 | 5/25 em E4, E5, E6; 5 `confirmed` no banco | PASS | HML `host/p15-*` |
| Invariantes | vitrine e API dividem a lotação (2 rajadas mistas 15+15) | R07, INV-013 | F03/F04 | 5 aceitas no total | 5 aceitas (todas web), 25×409; painel 5/0 | PASS | `extra-regression.*` |
| Invariantes | pendente reserva, recusa libera | R05, R06 | F03 | vagas 0 → 1 | passos 6–8 | PASS | HML |
| Invariantes | códigos únicos | R09 | FND | `23505` em duplicado | CT-FND-001 | PASS | FND |
| Invariantes | preço histórico | R03, R12 | F02/F07 | R$ 350,00 | passo 9 | PASS | HML |
| Invariantes | check-in não muda status nem receita nem vagas; uso único | R10 | F05 | status `confirmed`; 2º uso recusado | passo 10, CT-FND-002 | PASS | HML, FND |
| Invariantes | cancelamento irreversível; resposta tardia não reativa | R11, INV-007 | F06/F03 | T5 `cancelled` aos 45 s | job 0003 processado após o cancelamento, T5 continua `cancelled` | PASS | HML `p14-payment-jobs-e3.txt` |
| Invariantes | estornado fora da receita | R12 | F07 | E3 R$ 0,00, estornados 1 | passo 14 | PASS | HML |
| Invariantes | organizador só no próprio evento | R13 | F01/F02 | 404 / nenhum dado | passo 11, smoke (B → 404) | PASS | HML, harness |
| Segurança | autenticação, cadastro, perfis, CSRF | — | F01 | 401/403/409 | senha errada 401; cadastro duplicado 409; visitante na área de organizador 401; participante 403; organizador comprando 403; participante no check-in 403; POST sem CSRF 403 | PASS | `extra-regression.*` |
| Segurança | isolamento entre participantes | INV-014 | F01/F03 | 404 | outro participante lê o ingresso → 404, lista não contém | PASS | `extra-regression.*` |
| Segurança | rotas de parceiros | — | F04 | 401 `unauthorized` | 6/6; chave + cookie não mexe na sessão | PASS | HML passo 16, FND |
| Segurança | entradas inválidas, exposição | — | F04/FND | 422/404; nada sensível | e-mail inválido 422; evento inexistente 404 `event_not_available`; id malformado 404; `/actuator/env` 404; logs sem cartão/chave/senha; GATE-14 | PASS | `extra-regression.*`, FND |
| Concorrência | compra × edição, compra × cancelamento, pagamento × cancelamento, check-in × cancelamento, check-ins simultâneos, pagamento duplicado | R07, R10, R11 | F03–F06 | conforme contratos | GATE-16 35/35 (CONC/ASYNC) em 4 execuções; passo 12–14 ao vivo | PASS (testes automatizados + fluxo) | gates |
| Tempos | 0001/0002/0009 rápidos; 0003/0004 lentos; reserva imediata; compra sem espera | R04, R05 | F03 | 2–5 s / 30–40 s; 202 imediato | 2,3–3,8 s; 31,4 e 39,3 s; 202 em ~30 ms | PASS | harness `smoke/gateway*` |
| Tempos | cancelamento antes da resposta lenta; transições ≤ 10 s | R11 | F06 | ≤ 10 s | 249 ms | PASS | HML passo 13 |
| Receita | E1 R$ 350,00; check-in não altera; cancelado zero; pendentes/recusados fora; web+API somados; eventos isolados | R12 | F07 | valores calculados à mão | 350/350/0; E4–E6 R$ 50,00 cada; smoke R$ 200,00 | PASS | HML, harness |
| Contrato externo | 3 rotas, campos, códigos, R10 | R10 | F04/F05 | contrato fixo | passos 4, 6, 8, 13, 16; mensagens de R10 exatas | PASS | HML |
| Gates | `./scripts/gates.sh` na `main` | — | todas | 0 | 17/17, 0 (2×) | PASS | harness, HML |
| Harness | Passo 21 | — | FND | itens executáveis PASS | 18 PASS, 1 BLOCKED | PASS com ressalva | harness |
| Homologação | 18 passos | — | todas | 18 PASS | 1–17 PASS, 18 FAIL | **FAIL** | EVAL-HML-003 |
| Governança | paralelismo da W4 | AC-ENG-018 | F04/F05 | comprovado | não comprovado | **FAIL** | HML `p18/parallelism.txt` |
| Governança | estado final | AC-ENG-020/021 | todas | `--final` = 0 | 1 | **FAIL** | HML `p18/validate-state-final.txt` |
| Governança | evidências citadas existem | AC-ENG-013/014 | F04 | todas | `EVAL-F04-002/gates/gates-console.log` ausente (ignorado por `*.log`) | **FAIL** | HML `p18/audit-reports.txt` |
| Governança | separação de contexto comprovável | AC-ENG-012 | todas | sessões comparáveis | IDs de implementador ausentes | BLOCKED | HML |
| Governança | merge só com CI verde e `main` protegida | BLK-003 | — | — | PR #41 integrado antes de a CI do PR terminar; `main` sem proteção | **FAIL** (não conformidade de processo) | harness `ci/` |

| Categoria | PASS | FAIL | BLOCKED | NOT_RUN |
|---:|---:|---:|---:|---:|
| Invariantes | 9 | 0 | 0 | 0 |
| Segurança | 4 | 0 | 0 | 0 |
| Concorrência | 1 | 0 | 0 | 0 |
| Tempos | 2 | 0 | 0 | 0 |
| Receita | 1 | 0 | 0 | 0 |
| Contrato externo | 1 | 0 | 0 | 0 |
| Gates / harness | 2 | 0 | 0 | 0 |
| Homologação | 0 | 1 | 0 | 0 |
| Governança | 0 | 4 | 1 | 0 |

Rodadas de concorrência (todas registradas; nenhuma descartada):

| Rodada | Requisições | HTTP 202 | HTTP 409 | Outros | Resultado |
|---|---:|---:|---:|---:|---|
| E4 (oficial) | 30 | 5 | 25 | 0 | PASS, painel 5/0 em 3,6 s |
| E5 (oficial) | 30 | 5 | 25 | 0 | PASS, 3,1 s |
| E6 (extra) | 30 | 5 | 25 | 0 | PASS, 4,2 s |
| misto 1 (15 web + 15 API) | 30 | 5 | 25 | 0 | PASS |
| misto 2 (15 web + 15 API) | 30 | 5 | 25 | 0 | PASS |

## 8. Integração (6.14)

O PR #41 já estava integrado quando esta avaliação começou (merge commit `1690765`, sem squash, sem resolução de conflito). O integrador não esperou a avaliação independente nem a CI do PR (merge 12:17:34Z; CI do PR concluída verde às 12:24:23Z). Como o PR #41 só mudou documentação, estado e um bit de modo, nenhum código não avaliado entrou na `main`. A FND (`8035afa`) foi integrada no PR #39 antes de qualquer avaliação; o EVAL-FND-002 agora a cobre, e cabe ao integrador marcar `COMPLETED` depois que este registro for integrado.

## 9. Falhas e não conformidades

| ID | Descrição | Commit | Regra / critério | Impacto | Encaminhamento |
|---|---|---|---|---|---|
| HOM-FAIL-002 (BLK-006) | W4 sem sobreposição temporal | PRs #18/#21 | AC-ENG-018 | reprova o passo 18 | decisão do mantenedor (não corrigível retroativamente) |
| HOM-FAIL-003 (resíduo) | estado da `main` ainda com FND `AWAITING_EVALUATION` | `1690765` | AC-ENG-020 | `--final` = 1 | integrar este registro; integrador transiciona a FND |
| BLK-003 | `main` sem proteção; PR #41 integrado com CI em andamento | `1690765` | governança | risco de repetir HOM-FAIL-001 | mantenedor: proteção da `main` |
| NC-P232-01 (novo) | EVAL-F04-002 cita `evidence/EVAL-F04-002/gates/gates-console.log`, que nunca foi versionado (`.gitignore` `*.log`) | `c229cf0` | AC-ENG-013/014, CT-HML-003 | evidência citada inexistente (o resultado dos gates segue nos `summary.*` versionados) | mantenedor/responsável pela correção: registrar por artefato novo (CHG), sem editar o relatório; ou nova avaliação da F04 |
| CT-HML-002 | IDs das sessões de implementação ausentes | — | AC-ENG-012 | BLOCKED | mantenedor declarar a origem |

Nenhuma falha de produto foi encontrada.

## 10. Limitações

Plataforma só Windows + Git Bash (o brief pede Linux/macOS; HARNESS-015 BLOCKED); mesma máquina do desenvolvimento, cache de build aquecido; a reexecução item a item dos 65 XAC não foi feita (cobertos pelos gates, pelo fluxo e pela matriz acima); segurança verificada por amostragem nas áreas listadas, sem afirmação de ausência de vulnerabilidades; logs da CI não lidos (exigem login); árvore Maven transitiva não varrida nesta sessão.

## 11. Veredito

**RELEASE CANDIDATE REPROVADA.**

O produto na `main` `1690765` passou em todas as verificações funcionais, de concorrência, de tempo, de receita e de segurança executadas, e os gates passam. A versão não pode ser aprovada porque critérios obrigatórios de engenharia continuam falhando: paralelismo da W4 (BLK-006), estado final inválido, evidência citada inexistente (NC-P232-01) e separação de contexto não comprovável (CT-HML-002 BLOCKED). Não há handoff para o Passo 24.

## 12. Handoff

- **Para o mantenedor:** (1) revisar e integrar a branch `docs/p23-2-final-regression` por PR com merge commit, esperando a CI verde; (2) decidir sobre BLK-006 (não conformidade definitiva aceita ou nova wave paralela real); (3) ativar a proteção da `main` (BLK-003); (4) tratar NC-P232-01 por artefato novo; (5) declarar a origem das sessões de implementação se quiser destravar CT-HML-002.
- **Para o integrador:** depois do merge deste registro, FND `AWAITING_INTEGRATION → COMPLETED` com `--integrated` apontando o merge do PR #39 (`8022823`) ou o desta branch, conforme o guia do estado.
- **Para a próxima homologação (EVAL-HML-004):** só depois de o mantenedor resolver BLK-006 e de qualquer novo merge; rodar o fluxo inteiro de novo em clone limpo, porque este relatório vale só para `1690765`.
- **Passo 24:** não iniciar.
