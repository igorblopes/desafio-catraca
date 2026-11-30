# Wave W4 — avaliação independente da integração (wave-04-evaluation-001)

> Relatório **novo** do avaliador independente do Passo 15.2. Depois de commitado, não é editado: uma nova avaliação gera `wave-04-evaluation-002`. Completa os relatórios formais desta mesma sessão, que seguem os caminhos da governança: [EVAL-F04-002](../../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md), [EVAL-F05-002](../../features/F05-check-in/evaluations/EVAL-F05-002-20261130.md) e [EVAL-HML-001](../../features/HML-homologation/evaluations/EVAL-HML-001-20261130.md), que é o relatório do checkpoint IC-W4 pelo contrato HML. Este documento consolida o roteiro do Passo 15.2 (etapas 5.1–5.21). As evidências dos cenários 5.7–5.17 estão em [`evidence/wave-04-evaluation-001/`](evidence/wave-04-evaluation-001/).

**Veredito final: `CHANGES_REQUIRED`** (equivalente a `REPROVADA` no EVAL-HML-001), **só por não conformidade de processo**: a prova de desenvolvimento paralelo da W4 falha (CT-HML-005 e CT-HML-006, BLK-006). A **integração funcional F04 + F05 foi aprovada**: 33/33 itens de contrato em PASS, 11 cenários cross-feature do roteiro em PASS, gates 17/17 PASS na `main`, nenhuma regressão e nenhum defeito de código encontrado.

## 1. Identificação (5.1)

| Campo | Valor |
|---|---|
| Wave | W4 (paralela): F04 — API de parceiros ∥ F05 — Check-in de participantes |
| Data | 2026-11-30, 11:50–12:25 UTC |
| Ferramenta e modelo | Claude Code (Remote Control na máquina do mantenedor, thread de projeto do claude.ai) / `claude-opus-5-5` |
| Sessão do avaliador | `local_53c6cfce-d419-4390-9b88-f78add3516ce` |
| SHA avaliado | `b00037f47acac0cc27093d397a18be825aa5a743`: a `main` **depois** dos merges (PR #18 F04, #21 F05, #24 consolidação). Não é um candidato temporário |
| Branch | `main` |
| Correspondência com o pedido | os pedidos citam `eb3ab42`; a `main` avançou só pelo PR #24 (docs/estado). `git diff --stat eb3ab42 b00037f -- backend frontend scripts tests docker-compose*.yml package.json` = vazio |
| Ambientes | worktrees detached próprios: `eval-icw4-f04` (porta 8096) e `eval-icw4-f05` (8097), projetos Compose isolados, perfil `default,seed` (tempos oficiais), gateway `simulated`, seed carregada (`up.sh`: Seed OK, Migrations OK) |
| Contexto independente | sim: não participei da F04, da F05 nem da integração; o relatório do integrador foi usado só para localizar artefatos |

## 2. Auditoria dos artefatos (5.2)

Todos presentes no commit avaliado ([auditoria](evidence/wave-04-evaluation-001/5.02-5.20-audit.txt)): spec, plano, contrato (0.2.0) e `handoff.md` da F04 e da F05; handoffs de implementação HO-F04-001 e HO-F05-001; EVAL-F04-001 e EVAL-F05-001; [parallel-wave-04.md](../parallel-wave-04.md), [parallel-wave-04-integration.md](../parallel-wave-04-integration.md), [parallel-wave-04-evidence.md](../parallel-wave-04-evidence.md), [contract-traceability.md](../../product/contract-traceability.md), `evidence/parallel-wave-04-prs.json`; PRs #18 e #21 `merged`.

**Coerência com o `project-state.json`** (no commit avaliado): F04 e F05 `AWAITING_CROSS_FEATURE` com PR, merge e pendências `CT-F04-021@IC-W4` / `CT-F05-012@IC-W4`; IC-W4 `IN_PROGRESS`; BLK-006 (crítico) e BLK-003 abertos; F06/F07 `PLANNED`. Coerente com os documentos. Os novos relatórios EVAL-F04-002/F05-002 ainda **não** estão registrados no estado (ver §13).

## 3. Auditoria das avaliações individuais (5.3)

| Relatório | Commit avaliado | Sessão do avaliador | Sessão do implementador | Veredito | Commits no histórico | Mudança de código até `b00037f` |
|---|---|---|---|---|---|---|
| EVAL-F04-001 | `33094de` | `session_01F7PWCQqeu5gU7fxYG2e4dU` | "sessão A da W4" (HO-F04-001) | APROVADA_PARCIALMENTE (CT-F04-021 BLOCKED) | 1 | nenhuma em `partnerapi` |
| EVAL-F05-001 | `12a191f` | `cse_01F7PWCTDJxfHZNNVevZCcUV` | "sessão B da W4" (HO-F05-001) | APROVADA | 1 | só `backend/Dockerfile` (PR #23, tentativas de download do Maven; sem efeito no produto) |

Independência declarada e coerente; relatórios imutáveis (1 commit cada; `check-report-immutability.mjs` = 0). Correções posteriores aos candidatos: PR #19 (GATE-01 ignora evidências), PR #20 (teste instável da F04), PR #23 (Dockerfile); nenhuma altera código de produto, então não exigiam reavaliação individual. Mesmo assim, **reexecutei os dois contratos inteiros** na `main` (EVAL-F04-002 21/21, EVAL-F05-002 12/12): um relatório aprovado não foi tratado como garantia de ausência de regressão.

## 4. Auditoria de paralelismo (5.4)

Fonte: lista de commits dos PRs na API do GitHub (consultada pelo avaliador em 2026-11-30T12:05:44Z) e `check-parallelism.mjs --github … --pr F04=18 --pr F05=21` (código 1). Evidência: [EVAL-HML-001/pr-commits.txt](../../features/HML-homologation/evaluations/evidence/EVAL-HML-001/pr-commits.txt), [check-parallelism.txt](../../features/HML-homologation/evaluations/evidence/EVAL-HML-001/check-parallelism.txt), [git-audit.txt](../../features/HML-homologation/evaluations/evidence/EVAL-HML-001/git-audit.txt).

| PR | Primeiro commit | Último commit | Sobreposição comprovada | Evidência |
|---|---|---|---|---|
| [#18](https://github.com/igorblopes/desafio-catraca/pull/18) F04 (8 commits) | `7a2ff75` 2026-11-29T22:01:23Z | `78d5cd3` 2026-11-29T22:19:25Z | **Não** | pr-commits.txt |
| [#21](https://github.com/igorblopes/desafio-catraca/pull/21) F05 (7 commits) | `0f88384` 2026-11-29T23:58:23Z | `b98a07b` 2026-11-30T10:16:28Z | **Não** | pr-commits.txt |

- `first(F04) < last(F05)`: 22:01:23Z < 10:16:28Z (+1 dia) → **verdadeira**.
- `first(F05) < last(F04)`: 23:58:23Z < 22:19:25Z → **falsa**.
- A F05 começou a partir de `452ce15`, que já continha o merge da F04 (`1149585`); `git merge-base 78d5cd3 b98a07b` = `78d5cd3`.
- **Trabalho real:** os 15 commits têm um pai cada, autor = committer, datas coerentes com os merges e mensagens de implementação, teste ou documentação compatíveis com os diffs. Não há commit vazio nem data alterada.
- **Entrega:** os dois PRs estão `merged` por merge commit; os commits individuais estão em `origin/main`; o README traz os links (linhas 439–440); a evidência está versionada (`docs/development/evidence/parallel-wave-04-prs.json` e a do EVAL-HML-001).

**Resultado: FAIL** (CT-HML-005 e CT-HML-006). Confirma o BLK-006.

## 5. Ambiente (5.5)

`./scripts/up.sh` sem ajuste manual: READY em ~20 s, seed OK, 1 migration, gateway `simulated` em tempos oficiais (`SPRING_PROFILES_ACTIVE=default,seed`, sem `test`), API, web e chave da seed respondendo. O banco de cada ambiente é próprio e sem porta publicada.

## 6. Contratos HTTP (5.6)

As três rotas foram exercidas com campos, tipos, status, corpos de erro, autenticação e precedência (CT-F04-001..013 em [EVAL-F04-002](../../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md)): todos PASS, com corpos de erro comparados literalmente com o brief. Observação: `startsAt` sai em UTC com `Z` (mesmo instante do banco), considerado conforme.

## 7. Critérios cross-feature

| Critério | Features | Esperado | Observado | Veredito | Evidência |
|---|---|---|---|---|---|
| XAC-F04-F05-002 (CT-F04-021) | F04×F05 | `checkedIn` false → true; `status` `confirmed` | idem | PASS | EVAL-F04-002 |
| XAC-F04-F05-001 (CT-F05-012) | F04×F05 | ingresso da API → "Entrada liberada" pela página | idem; `checked_in=t` | PASS | EVAL-F05-002 |
| 5.7 compra API + check-in pela página | F04×F05 | 202 `pending`, código único, reserva imediata (5→4); `confirmed/false`; "Entrada liberada"; `confirmed/true`; 2ª "Ingresso já utilizado" | exatamente isso; código `N35APN5B` (1 linha); persistência `checked_in_at` gravado | PASS | [5.07](evidence/wave-04-evaluation-001/5.07-partner-checkin.txt), `screens/w57-*.png` |
| 5.8 ingresso web consultado e usado | F03×F04×F05 | comportamento igual ao do parceiro | API `confirmed/false` → check-in "Entrada liberada" → `confirmed/true`; 2ª "Ingresso já utilizado" | PASS | [5.08](evidence/wave-04-evaluation-001/5.08-web-ticket.txt) |
| 5.9 comprador externo | F01×F04×F05 | sem conta criada, sem vínculo, consulta e check-in funcionam | e-mail novo: 0 contas criadas; e-mail do participante: ingresso com `participant_id` nulo, ausente de "Meus ingressos"; nos dois, API e check-in OK; `users` 20 → 20 | PASS | [5.09](evidence/wave-04-evaluation-001/5.09-external-buyer.txt) |
| 5.10 precedência da R10 | F05 | 6 condições | todas conforme (CT-F05-001..007); "Evento cancelado" só com fixture | PASS (cancelado real → F06) | EVAL-F05-002 |
| 5.11 ocupação compartilhada (lotação 2, 0004) | F03×F04 | ver passos | web 0001 `confirmed`; API 0004 `pending`; vagas 0 (API e vitrine); nova compra em t+0,4 s → 409 `sold_out`; vitrine "Ingressos esgotados"; recusa em t+39,9 s (gateway 39,36 s, ≤ 45 s); vagas 1; nova compra 202 → `confirmed`; final 2 `confirmed` + 1 `declined` | PASS | [5.11](evidence/wave-04-evaluation-001/5.11-shared-occupancy.txt), `screens/ws511-vitrine-esgotada.png` |
| 5.12 check-in em evento esgotado | F04×F05 | `checkedIn=true`, `confirmed`, ocupação e vagas inalteradas, 409 | ocupadas 2 → 2, vagas 0 → 0 (API e vitrine); compra API 409 `sold_out`; vitrine 409 "Ingressos esgotados" | PASS | [5.12](evidence/wave-04-evaluation-001/5.12-soldout-checkin.txt) |
| 5.14 código de outro evento (organizadores distintos) | F04×F05 | "Ingresso inválido para este evento"; não usado | idem; API `checkedIn=false` | PASS | [5.14](evidence/wave-04-evaluation-001/5.14-other-event-code.txt) |
| 5.17 preço histórico | F02×F03×F04×F05 | 100 + 100 + 150 = 350; check-in não altera | preços `10000,10000,15000`, soma confirmada 35000 antes e depois; 3 confirmados; vagas 7 → 7 | PASS | [5.17](evidence/wave-04-evaluation-001/5.17-historical-price.txt) |
| XAC-M-001 (CT-F04-018), XAC-F03-F04-001..005, XAC-F03-F05-001..005, XAC-F01-F04/F05-001, XAC-F02-F04/F05-001 | várias | ver contratos | conformes | PASS | EVAL-F04-002, EVAL-F05-002 |

## 8. Resultados concorrentes (5.15, 5.16)

| Cenário | Solicitações | Sucessos | Rejeições | Outros | Veredito |
|---|---|---|---|---|---|
| Oficial R1 (evento novo, lotação 5, R$ 100,00, 0001; comando do brief, forma 3b) | 30 | 5 × 202 | 25 × 409 `sold_out` | 0 | PASS: 5 no banco = os 5 `ticketId`; 5 `confirmed`, vagas 0 em 8,0 s |
| Oficial R2 (idem, evento novo) | 30 | 5 × 202 | 25 × 409 `sold_out` | 0 | PASS: idem em 7,9 s |
| Vitrine × API, 3 eventos de lotação 5 (CT-F04-020) | 3 × 30 | 5 por evento | 25 por evento | 0 | PASS: ocupadas = 5 |
| Vitrine × API intercalado (complementar) | 2 × 30 | 5 (3 API + 2 vitrine) | 25 | 0 | PASS |
| Check-in simultâneo, ingresso da API (5.16) | 2 | 1 "Entrada liberada" | 1 "Ingresso já utilizado" | 0 | PASS: `confirmed`, `checkedIn=true`, um `checked_in_at` |
| Check-in simultâneo, ingresso da API (complementar) | 10 | 1 | 9 | 0 | PASS |
| Check-in simultâneo, ingressos da vitrine (CT-F05-008), 5 rodadas | 5 × 10 | 1 por rodada | 9 por rodada | 0 | PASS |

Notas: o preço do teste oficial é o do script do projeto (R$ 100,00); o brief não condiciona o resultado ao preço e o roteiro pedia R$ 10,00, diferença sem efeito no que é medido. As respostas brutas estão nas evidências (60 `out-*.json` e `5.16-n*-responses.txt`); nada do implementador ou do integrador foi reaproveitado.

## 9. Segurança (5.13)

| Teste | Resultado | Evidência |
|---|---|---|
| API Key ausente, inválida e inativa (fixture) nas 3 rotas | 401 `{"error":"unauthorized"}` nas 9 chamadas; nenhum efeito | CT-F04-006 |
| Organizador B: listagem própria, GET da gestão de A, edição, check-in | listagem sem o evento de A; 404 `not_found` em GET, PUT e check-in; evento e ingresso inalterados | [5.13](evidence/wave-04-evaluation-001/5.13-authorization.txt) |
| Participante (perfil) | 403 na gestão e no check-in | 5.13 |
| Visitante (sem sessão) | 401 na gestão e no check-in; a página leva a `/login` | 5.13, CT-F05-009 |
| Acesso direto às páginas `/organizer/events/{id}` (B, participante, visitante) | "Evento não encontrado", "Acesso negado", login; sem dados nem campo de check-in | EVAL-F05-002 `screens/ct009-*.png` |
| Só API Key na área de gestão | GET da gestão e da listagem: 401; check-in: 401 (com CSRF de sessão anônima) e 403 (sem cookie, barrado pelo CSRF antes da autenticação). A chave não dá privilégio de gestão | 5.13 |
| Ausência de efeitos não autorizados | o ingresso de 5.13 segue `confirmed`, `checked_in=f`; o evento segue com os dados originais | 5.13 |
| Compra de parceiro não entra na conta do participante | ausente de "Meus ingressos"; `participant_id` nulo | CT-F04-018, 5.9 |

## 10. Regressões (5.18)

| Feature | Verificação | Resultado | Evidência |
|---|---|---|---|
| F01 | `identity.*` (49 testes), E2E `f01-identity.spec.ts` (5); cenários 5.9 e 5.13 | PASS | gates (§11), 5.9, 5.13 |
| F02 | `events.*` (69), E2E `f02-events.spec.ts` (5); 5.17 (edição de preço) | PASS | gates, 5.17 |
| F03 | `tickets.*` (72), `payments.*` (45), CONC/ASYNC G4 (25), ASYNC-07 em tempos oficiais (10/10), E2E `f03-purchases.spec.ts` (5); 5.11 | PASS | gates, 5.11 |
| F04 | contrato inteiro (21/21); `partnerapi.*` (22, inclui `PartnerApiContractIT` e `PartnerApiConcurrencyIT`) | PASS | EVAL-F04-002, gates |
| F05 | contrato inteiro (12/12); `checkin.*` (151, inclui `CheckInRulesTest` 114, `CheckInHttpIT`, `CheckInConcurrencyIT`), E2E `f05-checkin.spec.ts` (6) | PASS | EVAL-F05-002, gates |

Nenhuma regressão identificada.

## 11. Quality gates (5.19)

| Execução | Comando | Código | Resultado |
|---|---|---|---|
| `20261130t115136z-b9794b` (11:51–11:56Z) | `./scripts/gates.sh` (perfil `full`) no worktree detached em `b00037f`, árvore limpa | 0 | PASS 17/17 — backend UT 265/265, ArchUnit 35 (31 PASS, 4 ignorados: regras de `cancellation`/`dashboard`, ainda sem código), IT 198/198, CONC/ASYNC 25/25, ASYNC-07 10/10 em tempos oficiais, Vitest 80/80, E2E 24/24, smoke 19/19, GATE-14 e GATE-15 PASS |
| `20261130t121621z-1bcf00` (12:16Z) | idem, depois dos cenários 5.7–5.17, para guardar os relatórios por módulo | 0 | PASS 17/17, mesmos números ([`gates-run-2/summary.json`](evidence/wave-04-evaluation-001/gates-run-2/summary.json), `dirty=false`) |

Testes do backend por módulo na 2ª execução (UT + IT, todos com 0 falhas e 0 erros): `identity` 49, `events` 69, `tickets` 72, `payments` 45, `partnerapi` 22, `checkin` 151, `architecture` 35 (4 ignorados). E2E por arquivo ([`e2e-junit.xml`](evidence/wave-04-evaluation-001/gates-run-2/e2e-junit.xml)): `foundation.smoke` 3, `f01-identity` 5, `f02-events` 5, `f03-purchases` 5, `f05-checkin` 6, todos PASS.

Os testes cross-feature relevantes de fato rodam: `CheckInConcurrencyIT` (4), `PartnerApiConcurrencyIT`, `PartnerApiContractIT`, `CheckInHttpIT` aparecem nos relatórios do failsafe com 0 falhas, e `f05-checkin.spec.ts` no E2E. Evidência da primeira execução: `summary.json` em [EVAL-F04-002/gates](../../features/F04-partner-api/evaluations/evidence/EVAL-F04-002/gates/).

## 12. Falhas

| Critério | Requisito | Reprodução | Esperado | Observado | Evidência | Impacto |
|---|---|---|---|---|---|---|
| CT-HML-006 (AC-ENG-018) | brief / PRD §24.3: implementação simultânea | `check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21` | `first(F05) < last(F04)` | 23:58:23Z > 22:19:25Z | EVAL-HML-001 | a entrega não pode declarar paralelismo comprovado; não afeta o produto |
| CT-HML-005 (AC-ENG-017) | branches da wave partindo de `wave-3-done` | `git merge-base 78d5cd3 b98a07b`; pai de `0f88384` | as duas partem de `wave-3-done` | F05 parte de `452ce15` (com F04 integrada) | EVAL-HML-001 | idem |

Nenhuma falha funcional, de segurança, de concorrência ou de regressão.

## 13. Validações futuras (5.20)

| Critério | Feature responsável | Item | Momento | Situação |
|---|---|---|---|---|
| XAC-F04-F06-001, XAC-M-002, XAC-F05-F06-001 | F06 | CT-F06-011 | W5 | rastreado; nenhum PASS registrado |
| XAC-F05-F06-002 | F06 | CT-F06-018 | W5 | idem |
| XAC-F05-F06-003 | F06 | CT-F06-019 | W5 | idem |
| XAC-M-007 | F06 | CT-F06-016 (Comp) | W5 | idem |
| XAC-F05-F07-001 | F07 | CT-F07-010 | W6 | idem |
| XAC-M-004 | F07 (e F06) | CT-F07-012 | W6 | idem |
| XAC-M-003 | F07 | CT-F07-016 | W6 | idem |
| XAC-M-008 | F07 | CT-F07-017 | W6, HML | idem |

Nenhum critério futuro foi marcado PASS nem removido dos contratos. A arquitetura preserva as capacidades: `EventCancellation`, `TicketLifecycle` e `OccupancyQuery` existem na `api`/`spi`; os módulos `cancellation` e `dashboard` existem só com `package-info` e têm as regras de ArchUnit prontas (hoje ignoradas como PLANNED). O caso "evento cancelado" do check-in foi exercitado só com fixture, como os contratos preveem, e **não** é declarado integrado com cancelamento real.

## 14. Entrega da wave (5.21)

| Item | Situação |
|---|---|
| PRs #18 e #21 | `merged`, merge commit, commits individuais na `main` — comprovado |
| Evidência de paralelismo | versionada, mas **não comprova** paralelismo (FAIL) |
| Relatórios individuais | EVAL-F04-001/F05-001 válidos; novos EVAL-F04-002/F05-002 APROVADA (branch `docs/wave-4-eval-001`) |
| Estado consolidado | **pendente**: F04/F05 continuam `AWAITING_CROSS_FEATURE` e IC-W4 `IN_PROGRESS`; o integrador precisa registrar os novos relatórios (`state.mjs transition F04|F05 COMPLETED --report …`) e o resultado do checkpoint. Sem isso, `validate-state` falha na branch dos relatórios |
| README | seções da F04 e F05 e links dos PRs presentes |
| Handoffs | `handoff.md` da F04 e da F05 e HO-20261130-wave-5-F06 presentes |
| Versão integrada | disponível na `main` (`b00037f`) e reproduzível por `./scripts/up.sh` |
| Código × documentação | coerentes (rotas, mensagens, status e scripts conferidos) |

## 15. Impedimentos

Nenhum item obrigatório deixou de ser executado. O BLK-006 (crítico, decisão do mantenedor) continua aberto.

## 16. Totais e veredito

| Conjunto | Critérios | PASS | FAIL | BLOCKED | NOT_RUN |
|---|---|---|---|---|---|
| Contrato F04 (EVAL-F04-002) | 21 | 21 | 0 | 0 | 0 |
| Contrato F05 (EVAL-F05-002) | 12 | 12 | 0 | 0 | 0 |
| Contrato HML no IC-W4 (EVAL-HML-001) | 14 | 1 | 2 | 0 | 11 (momento HML) |
| Roteiro 15.2, cenários 5.7–5.17 | 11 | 11 | 0 | 0 | 0 |
| **Total** | **58** | **45** | **2** | **0** | **11** |

**Veredito: `CHANGES_REQUIRED`.** Não há correção de código a fazer: as duas falhas são de processo (paralelismo da W4) e não podem ser corrigidas retroativamente sem violar AGENTS.md §18/§23. **Próxima ação:** (1) o integrador registra EVAL-F04-002 e EVAL-F05-002 no estado (F04/F05 → `COMPLETED`, cujos contratos estão integralmente aprovados) e o resultado do IC-W4; (2) o mantenedor decide o encaminhamento do BLK-006 pela gestão de alterações (por exemplo, uma wave paralela genuína F06 ∥ F07 registrada antes de começar), seguido de nova avaliação de paralelismo em arquivo novo. Esta sessão não corrigiu nada nem avançou para F06/F07.
