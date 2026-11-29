# Evidências EVAL-F03-001

Produzidas pelo avaliador independente em 2026-11-29 (UTC), ambiente `CATRACA_ENV=eval-f03`, porta 8104, modo padrão (tempos oficiais).

- Números de cartão completos foram **mascarados** (`4000********NNNN`) em todas as saídas e scripts, inclusive onde o comando original usava o cartão de teste completo do README. Para reexecutar os scripts, substitua a máscara pelo cartão de teste correspondente.
- A senha da seed não é gravada aqui: `scripts/lib.sh` e `scripts/eval-ui.cjs` leem `CATRACA_SEED_PASSWORD`.
- Arquivos `*-tentativa*` são execuções descartadas (registradas por transparência); o relatório explica por quê.
- `gates/` traz os resumos das duas execuções do `./scripts/gates.sh` completo; a pasta completa `artifacts/quality-gates/` ficou fora do Git.
