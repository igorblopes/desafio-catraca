---
evaluationId: EVAL-<F>-NNN
feature: <FXX>
previousEvaluation: <EVAL-<F>-NNN-1 ou none>
evaluatedAt: <AAAA-MM-DDTHH:MM:SSZ>
evaluatedCommit: <hash completo de 40 caracteres>
evaluatedBranch: <feature/FXX-slug>
contractVersion: <versão do contract.md no commit avaliado>
moment: <Wn | IC-W4 | W5 | W6 | HML | Reavaliação>
agentTool: <ferramenta, ex.: Claude Code, Codex, Gemini CLI, Cursor>
agentModel: <modelo informado pela ferramenta>
evaluatorSession: <identificador da sessão/subagente do avaliador>
independentContext: <yes | no>
verdict: <APROVADA | APROVADA_PARCIALMENTE | REPROVADA>
---

# EVAL-<F>-NNN — Relatório de avaliação de <FXX>

> **Relatório imutável.** Depois de commitado, este arquivo não é editado, removido nem renomeado (verificado pelo GATE-15). Uma nova avaliação gera um novo arquivo (`NNN+1`). Local: `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md`; evidências em `docs/features/<pasta>/evaluations/evidence/EVAL-<F>-NNN/`. Protocolo: [evaluator.md](../agents/evaluator.md).
>
> **Front matter obrigatório** (lido pelo `validate-state.mjs` e pelo `state.mjs`): todos os campos preenchidos com valores reais. Placeholders, `-`, `n/a` ou vazio em `agentTool`, `agentModel`, `evaluatedCommit` ou `verdict` impedem que o relatório sustente aprovação. Não invente ferramenta, modelo ou sessão: se a informação não estiver disponível, registre a ausência na §7 e o relatório não poderá aprovar a feature.

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature | <FXX> — <nome> |
| Avaliação / anterior | EVAL-<F>-NNN / <anterior ou "nenhuma"> |
| Data e hora (UTC) | |
| Versão do contrato | |
| Branch e commit avaliados (hash completo) | |
| Momento | |
| Ferramenta e modelo | |
| Sessão do avaliador | |
| Pacote de avaliação recebido | `docs/features/<pasta>/evaluations/requests/<arquivo>` ou "nenhum" |
| Separação de contexto | ☐ Sessão nova ou subagente com contexto vazio, sem acesso ao histórico do implementador · ☐ Worktree próprio no commit avaliado (`git rev-parse HEAD` conferido) · ☐ A narrativa/handoff do implementador não foi usada como fonte de verdade |

## 2. Ambiente e configurações

| Item | Valor |
|---|---|
| Sistema operacional | |
| Versões (Docker, Compose, Node, Git) | |
| Projeto Compose / `CATRACA_ENV` | |
| Perfil (padrão com tempos oficiais ou `test`) | |
| Banco | PostgreSQL <versão> (ambiente da avaliação, descartável) |
| Modo de pagamento | gateway `simulated`, tempos <oficiais/teste> |
| Variáveis relevantes (sem segredos) | |
| Fixtures usadas (SQL exato e linhas afetadas) | |
| Execução dos gates no commit avaliado | `artifacts/quality-gates/<execução>/summary.json` (resultado e código) |

## 3. Procedimentos executados

Lista na ordem real de execução, com os comandos efetivamente rodados.

## 4. Resultado por item

Uma linha por item `CT-*` do contrato (inclusive complementares). Resultado: exatamente `PASS`, `FAIL`, `BLOCKED` ou `NOT_RUN`. Item fora de PASS precisa de observação com o motivo (para BLOCKED/NOT_RUN por dependência futura: o momento que o fecha).

| Item | Critério | Resultado | Evidência | Observação |
|---|---|---|---|---|
| CT-<F>-001 | AC-... | | `evidence/EVAL-<F>-NNN/...` | |

## 5. Falhas encontradas

| Item | Esperado | Observado | Evidência |
|---|---|---|---|

## 6. Impedimentos

| Item | Motivo (dependência, ambiente, pendência do brief) | Quando poderá ser executado |
|---|---|---|

## 7. Limitações

## 8. Referências das evidências

## 9. Veredito final

`APROVADA` · `APROVADA_PARCIALMENTE` (pendente por dependência futura) · `REPROVADA` — o mesmo valor do campo `verdict` do front matter.

Justificativa em uma ou duas frases, citando os itens decisivos.

## 10. Observações do avaliador

> Regras de preenchimento: só evidências obtidas nesta avaliação; nenhum resultado esperado copiado como observado; itens não executados ficam BLOCKED ou NOT_RUN com motivo; nenhum item obrigatório omitido; nenhuma dispensa de critério. `APROVADA` exige todos os itens obrigatórios em PASS; `APROVADA_PARCIALMENTE` não admite FAIL obrigatório ([features/README §4](../features/README.md#4-regras-comuns-de-avaliação)).
