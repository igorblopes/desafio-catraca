# CHG-011 — NC-P232-01: evidência citada no EVAL-F04-002 nunca versionada

> **Status: PROPOSTA — aguardando decisão do mantenedor.** Este registro não altera relatório, evidência, contrato, código nem estado. Ele existe porque o relatório EVAL-F04-002 é imutável ([AGENTS.md §15.1](../../AGENTS.md#151-imutabilidade-dos-relatórios)) e a correção, se houver, precisa ser feita por artefato novo.

## 1. Registro

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-12-01 · responsável pela consolidação da entrega (Passo 24.1), sem aprovação registrada |
| Origem | [EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md) CT-HML-003 (FAIL) e [final-regression-001 §10](../homologation/final-regression-001.md) (NC-P232-01) |
| Fato | O [EVAL-F04-002](../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md) (linha 55) cita `evidence/EVAL-F04-002/gates/gates-console.log` como prova do `./scripts/gates.sh` 17/17. O arquivo nunca entrou no Git: `.gitignore` ignora `*.log` (linha 28). `git log --all -- '*EVAL-F04-002/gates/gates-console.log'` não devolve nenhum commit, e nenhuma cópia local foi encontrada nas worktrees de `D:\Projetos\Fullcycle` em 2026-12-01 |
| O que continua comprovado | `evidence/EVAL-F04-002/gates/summary.txt` e `summary.json` (versionados) registram o resultado dos gates do EVAL-F04-002; os XML do JUnit da mesma pasta também estão versionados |
| Impacto | AC-ENG-013/014 e CT-HML-003: um relatório independente aponta para uma evidência que não existe. O comportamento da F04 não está em dúvida (EVAL-HML-003 passos 1–17 PASS na `main` `1690765`) |
| Artefatos que **não** serão alterados | EVAL-F04-002 e toda a pasta `evidence/EVAL-F04-002/` (imutáveis) |

## 2. Opções para o mantenedor

| Opção | O que acontece | Custo | Efeito no CT-HML-003 |
|---|---|---|---|
| A — Registrar a NC como definitiva | este CHG passa a `ACEITA`; o README §16 e o manifesto da entrega citam a NC | nenhum | continua FAIL na próxima homologação, com justificativa registrada |
| B — Nova avaliação da F04 (EVAL-F04-003) | avaliador independente executa todos os itens do contrato da F04 na `main` atual, com todas as evidências versionadas | uma sessão de avaliação | o relatório mais recente da F04 passa a ter evidências completas; o EVAL-F04-002 fica no histórico |
| C — Prevenção (complementar a A ou B) | exceção no `.gitignore` para `docs/**/evidence/**/*.log`, ou o template de relatório passa a exigir evidência em `.txt` | mudança de harness, com gates | impede repetição; não corrige o EVAL-F04-002 |

Recomendação da consolidação: **B + C**, se o mantenedor quiser tentar fechar o CT-HML-003; **A** se a entrega seguir com as não conformidades registradas (a homologação continua reprovada de qualquer forma pelo BLK-006).

## 3. Aprovação

| Campo | Valor |
|---|---|
| Aprovação necessária | mantenedor humano |
| Aprovação registrada | — (pendente) |
