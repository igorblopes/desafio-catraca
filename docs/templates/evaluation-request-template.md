# Pedido de avaliação — <FXX> @ <commit curto>

> Pacote mínimo entregue ao avaliador independente ([agent-governance.md §8.1](../development/agent-governance.md#81-pacote-de-avaliação)). Local: `docs/features/<pasta>/evaluations/requests/REQ-<F>-<AAAAMMDD>-<commit curto>.md`, commitado pelo implementador junto com o handoff, **depois** do commit candidato.
>
> **Não incluir:** afirmação de que a feature está aprovada; pedido para aceitar falhas; evidência apresentada como substituta da execução; narrativa sobre a qualidade da implementação. O avaliador verifica o comportamento diretamente.

| Campo | Valor |
|---|---|
| Feature | <FXX> — <nome> |
| Branch | `feature/<FXX>-<slug>` |
| Commit candidato (hash completo) | |
| Contrato | `docs/features/<pasta>/contract.md`, versão <x.y.z> |
| Spec e plano (versões) | |
| Dependências esperadas | features e estados no `project-state.json` no momento do pedido |
| Momento da avaliação | Wn · IC-W4 · W5 · W6 · HML · Reavaliação |
| Itens que dependem de momento futuro | `CT-*` e o momento que os fecha (do próprio contrato) |
| Comandos | `./scripts/up.sh`, `./scripts/gates.sh`, procedimentos de [shared-test-procedures.md](../features/shared-test-procedures.md) |
| Configuração de ambiente | `CATRACA_ENV=eval-<f>`, `CATRACA_HTTP_PORT=<porta>`, perfil |
| Avaliação anterior | `EVAL-<F>-NNN` ou "nenhuma" (só referência; os itens são reexecutados) |
| Informação auxiliar (não é prova) | handoff de implementação `HO-<F>-NNN-implementation.md` |
