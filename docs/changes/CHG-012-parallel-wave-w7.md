# CHG-012 — Wave paralela W7 (F04 ∥ F05): paralelismo comprovado com trabalho real

> **Status: APROVADA PELO MANTENEDOR (§6) — EM EXECUÇÃO.** Supersede o [CHG-009](CHG-009-parallel-wave-w7.md), que registrou a não conformidade da W4 sem nova wave. O fato histórico da W4 (executada em sequência; BLK-006, EVAL-HML-001, IC-W4 `FAILED`) **não** muda: nenhum relatório, commit ou data anterior é alterado. Esta alteração busca o critério do brief "Paralelismo e entrega" de forma prospectiva, com uma nova wave de duas features começadas juntas.

## 1. Registro

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-12-08 · responsável pela execução da W7 (implementador), aprovado pelo mantenedor |
| Motivação | Feedback do avaliador da Full Cycle (2026-12-08): "na wave paralela W4, o primeiro commit do PR #21 (F05) é de 23:58 de 29/11, depois de o PR #18 (F04) já estar mergeado às 22:31 [...] Implemente uma wave com duas ou mais features em branches e worktrees separadas, começadas juntas, para que os PRs se sobreponham no histórico." Mesma conclusão da [final-audit-001](../audit/final-audit-001.md) (NC-F01) |
| Por que F04 ∥ F05 | Pelo grafo (PRD §22; `dependsOn` do estado) só F04, F05, F06 e F07 não têm aresta entre si. O `validate-state.mjs` só aceita features abertas juntas quando são da **mesma** wave (F04 ∥ F07 foi recusado: "a wave W6 não pode começar com F04 (W4) ainda em IN_PROGRESS"). A única wave com duas features é a W4, então o par é F04 ∥ F05, sem mudar nenhuma regra do harness |
| Trabalho real escolhido | §2. A tarefa da F04 é uma limitação já registrada no repositório; a da F05 é uma melhoria de uso proposta pelo implementador e aprovada pelo mantenedor |
| Artefatos afetados | `docs/PRD.md` (0.1.1: §24.5, AC-F04-017, AC-F05-014); `F04-partner-api/{spec,plan}.md` e `F05-check-in/{spec,plan}.md` (seção W7 acrescentada) neste PR; `F04-partner-api/contract.md` (0.3.0, CT-F04-022) e `F05-check-in/contract.md` (0.3.0, CT-F05-013) no **primeiro commit de cada branch**, junto com a reabertura da feature, porque o validador exige que o relatório mais recente de uma feature `COMPLETED` cubra todos os itens do contrato; `project-state.json` (F04 e F05 reabertas pelo `state.mjs`, só as próprias entradas; `parallelWave` passa a apontar a W7 depois da comprovação); README §13; as-built §21; AGENTS §1 e §18 |
| Requisitos relacionados | brief "Entrega em waves, com uma em paralelo" e "Paralelismo e entrega"; AC-ENG-017..019 |
| Compatibilidade | aditiva: nenhum item de contrato retirado; nenhuma interface compartilhada, rota, status, mensagem literal ou contrato fixo da API de parceiros muda |
| Reavaliação necessária | F04 e F05: **nova avaliação independente de todos os itens** dos contratos 0.3.0 (governança §16), gerando EVAL-F04-003 e EVAL-F05-003; depois, relatório da wave com `check-parallelism.mjs` sobre os PRs reais |

## 2. Escopo da W7

| | W7-a — F04 (API de parceiros) | W7-b — F05 (check-in) |
|---|---|---|
| Origem | limitação registrada no [HO-F04-001](../features/F04-partner-api/handoffs/HO-F04-001-implementation.md), no EVAL-F04-001 §7 e no EVAL-F06-001 (C9): `npm run eval:concurrency -- --base <url>` marca banco e log como `NOT_RUN` quando o ambiente não é o desta pasta, e o resultado final nunca é PASS | uso real na portaria: depois de cada check-in o campo é limpo e a mensagem ("Entrada liberada", "Ingresso já utilizado"…) fica sem referência ao código verificado; o operador precisa clicar no campo para o próximo ingresso |
| Mudança | opção `--env <id>`: banco e log são lidos, **somente leitura**, do ambiente local `catraca-<id>` (o mesmo identificador do `CATRACA_ENV`). Sem `--env`, o comportamento atual não muda | a mensagem passa a mostrar o código verificado (normalizado, como o backend o leu) num elemento próprio, e o foco volta ao campo depois de cada resposta. As cinco mensagens literais, a precedência e o backend **não mudam** |
| Item de contrato novo | `CT-F04-022` | `CT-F05-013` |
| Arquivos previstos | `scripts/eval/official-concurrency.sh`, teste novo em `tests/concurrency/`, execução do teste no GATE-12 | `frontend/src/features/checkin/*` |
| Conflito esperado | nenhum arquivo em comum além de `project-state.json` (cada uma só na própria entrada) | idem |

Fora do escopo: qualquer outra mudança de produto, de contratos compartilhados, da `SecurityConfiguration` ou do contrato da API de parceiros.

## 3. Regras de execução (simultaneidade real, sem artifício)

1. Este CHG, o PRD, as specs e os planos entram na `main` num PR próprio e sequencial. O merge commit desse PR recebe a tag anotada `wave-7-start`.
2. As branches `feature/F04-eval-env` e `feature/F05-checkin-feedback` são criadas **no mesmo momento** a partir de `wave-7-start`, cada uma na própria worktree (`../catraca-w7-f04`, `../catraca-w7-f05`), com `CATRACA_ENV` próprio.
3. O primeiro commit de cada branch é trabalho real: a reabertura da feature no estado, o contrato 0.3.0 com o item novo e o teste desse item, falhando (teste antes do código). As duas branches são publicadas logo após o primeiro commit.
4. Os dois PRs são abertos (rascunho) **antes** de qualquer merge, assim que as branches têm o primeiro commit publicado. Commits pequenos, intercalados no tempo e empurrados à medida que são feitos.
5. **Nenhum PR da wave é integrado antes de todos os PRs da wave estarem abertos e de cada um ter o primeiro commit publicado** (lição do CHG-009 §9).
6. Proibido: commit vazio, commit só para registrar data, alterar datas (`GIT_*_DATE`, `--date`), rebase de branch publicada, squash no merge, force push.
7. Cada feature: gates full = 0 no candidato, handoff de implementação, `state.mjs transition … --reason "CHG-012"`.
8. Avaliação independente de cada feature em contexto novo (subagente sem o contexto do implementador), com o contrato 0.3.0 inteiro.
9. Merge commit de cada PR depois do relatório aprovado; gates full na `main` resultante; `check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=<n> --pr F05=<n> --json docs/development/evidence/parallel-wave-07-prs.json`; relatório da wave em `docs/development/parallel-wave-07.md`.
10. README §13 e as-built §21 passam a listar a W7 com os PRs **e** mantêm o registro da W4 como executada em sequência.

## 4. Tratamento dos critérios e do histórico da W4

- O rigor dos critérios **não muda** (primeiro commit de cada PR anterior ao último commit do outro; merge sem squash; PRs no README).
- EVAL-HML-001 (IC-W4 REPROVADA), o checkpoint `IC-W4` = `FAILED` e o CHG-009 **permanecem** no histórico. A W7 não apaga nem "corrige" a W4.
- BLK-006 só é resolvido depois da comprovação da W7 por `check-parallelism.mjs` sobre os PRs reais e de um relatório de avaliação independente da wave, com `--resolution` citando os dois.

## 5. Riscos

| Risco | Tratamento |
|---|---|
| Entender que duas melhorias pequenas não são "features em paralelo" | cada uma tem item de contrato novo, teste, avaliação independente e PR próprios; F04 e F05 são features do PRD, reabertas pelo fluxo normal do estado |
| Mudança na tela de check-in quebrar o E2E | mensagens e `data-testid` existentes não mudam; o elemento novo tem `data-testid` próprio |
| `--env` apontar para um ambiente de outra pasta | só leitura (`psql` de consulta e `docker logs`); nenhuma escrita, nenhum `up/down` no ambiente alvo |

## 6. Aprovação

| Quem | Quando (UTC) | Onde | Decisão |
|---|---|---|---|
| Igor (mantenedor) | 2026-12-08 19:46Z | thread do projeto ("ok F04 ∥ F07, mas preciso da F05 tambem") | refazer a wave paralela com trabalho real, incluindo F04 e F05 |
| Igor (mantenedor) | 2026-12-08 21:28Z | thread do projeto ("A, F04 ∥ F05") | diante da recusa do harness a F04 ∥ F07 (§1), opção A: W7 = F04 ∥ F05 agora, sem alterar nenhuma regra do validador; a melhoria da F07 fica fora desta wave |
