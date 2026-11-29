# CHG-006 — GATE-01: evidências de avaliação fora do `bash -n`

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · agente de suporte (diagnóstico dos gates na `docs/f04-eval-001`), aprovado pelo mantenedor na conversa do projeto |
| Motivação | O [EVAL-F04-001](../features/F04-partner-api/evaluations/) commitou `docs/features/F04-partner-api/evaluations/evidence/EVAL-F04-001/scripts/reg.sh`, um apoio do avaliador em que a senha dos participantes de carga foi mascarada como `<senha dos participantes de carga>`, sem aspas (linha 6). O Bash lê o `<` como redirecionamento e o `bash -n` do GATE-01 reprova (execuções `20261129t231615z-9b6d28`, na máquina do mantenedor, e `20261129t232020z-f90659`). O arquivo é imutável (GATE-15) e a branch já está publicada, então nem o arquivo nem o commit podem ser corrigidos |
| Artefatos afetados | `scripts/gates.sh` (`cfg_sh_syntax`, GATE-01); `docs/development/quality-gates.md` (linha do GATE-01) |
| Mudança | O `cfg_sh_syntax` passa a excluir `docs/features/*/evaluations/evidence/*`, a mesma exclusão que o adendo do [CHG-004](CHG-004-report-item-comp-label.md) aplica ao ShellCheck (GATE-02). Isso revoga, só para as evidências, a frase do CHG-004 de que o GATE-01 continuaria cobrindo esses arquivos |
| Compatibilidade | Todos os demais `*.sh` versionados ou não rastreados continuam passando pelo `bash -n`. As verificações de modo 100755 e de LF continuam cobrindo também as evidências |
| Critérios reduzidos | nenhum critério de aceite: scripts de evidência não rodam nos gates nem no produto, e o mascaramento de credenciais nas evidências é exigido pela segurança (AGENTS.md §22) |
| Reavaliação necessária | nenhuma; nenhuma evidência ou relatório foi alterado |
| Aprovação necessária | mantenedor (aprovação registrada na conversa do projeto em 2026-11-29; revisão no PR da `docs/f04-eval-001`) |
