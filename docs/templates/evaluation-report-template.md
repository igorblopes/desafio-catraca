# EVAL-<F>-NNN — Relatório de avaliação de <FXX>

> **Relatório imutável.** Depois de commitado, este arquivo não é editado. Uma nova avaliação gera um novo arquivo (`NNN+1`) que referencia este. O relatório de maior `NNN` é a referência do estado atual da feature. Local: `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md`.

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature | <FXX> — <nome> |
| Avaliação | EVAL-<F>-NNN |
| Avaliação anterior | EVAL-<F>-<NNN-1> ou "nenhuma" |
| Data e hora (UTC) | |
| Versão do contrato | |
| Branch avaliada | |
| Commit avaliado (hash completo) | |
| Momento | Feature (Wn) · IC-W4 · W5 · W6 · HML · Reavaliação |
| Ferramenta | |
| Modelo | |
| Identificação da sessão do avaliador | |
| Separação de contexto | ☐ Sessão nova, sem acesso ao histórico do implementador · ☐ Worktree próprio · ☐ A narrativa do implementador não foi usada como fonte de verdade |

## 2. Ambiente e configurações

| Item | Valor |
|---|---|
| Sistema operacional | |
| Versões (Docker, Node, Git) | |
| Projeto Compose | |
| Perfil (padrão ou `test`) | |
| Variáveis relevantes (sem segredos) | |
| Fixtures usadas (SQL exato e linhas afetadas) | |

## 3. Procedimentos executados

Lista na ordem real de execução, com os comandos efetivamente rodados.

## 4. Resultado por item

| Item | Critério | Resultado | Evidência | Observação |
|---|---|---|---|---|
| CT-<F>-001 | AC-... | PASS · FAIL · BLOCKED · NOT_RUN | `evidence/EVAL-<F>-NNN/...` | |

## 5. Falhas encontradas

| Item | Esperado | Observado | Evidência |
|---|---|---|---|

## 6. Impedimentos

| Item | Motivo (dependência, ambiente, pendência do brief) | Quando poderá ser executado |
|---|---|---|

## 7. Limitações

## 8. Veredito final

☐ APROVADA · ☐ APROVADA PARCIALMENTE (pendente por dependência) · ☐ REPROVADA

Justificativa em uma ou duas frases, citando os itens decisivos.

> Regras de preenchimento: só evidências obtidas nesta avaliação; nenhum resultado esperado copiado como observado; itens não executados ficam BLOCKED ou NOT_RUN com motivo; nenhum item obrigatório omitido.
