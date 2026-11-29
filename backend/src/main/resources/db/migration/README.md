# Migrations Flyway

Diretório oficial das migrations do Catraca (`classpath:db/migration`).

**Situação no Passo 06:** nenhuma migration. O esquema base (`users`, `events`, `tickets`,
`payment_jobs`, `partner_credentials`) é da TASK-FND-003; tabelas de cada feature entram
com a própria feature. Não crie migration vazia nem tabela artificial.

Convenções (detalhe em [local-environment.md §13](../../../../../../docs/development/local-environment.md#13-migrações)):

- Nome: `V<faixa>_<seq>__<descricao_snake_case>.sql`, ex.: `V1_001__base_schema.sql`.
- Faixas: FND `V1_0NN`; F01 `V1_1NN`; demais features conforme `docs/features/*/plan.md`.
- Uma migration publicada na `main` nunca é editada: corrija com outra versão.
- Executadas automaticamente na subida do `api`; falha = `api` não fica pronto.

Este arquivo não é lido pelo Flyway (só arquivos `V*.sql`).
