<!--
Template de PR do Catraca. Preencha as seções que se aplicam ao TIPO de alteração
e escreva "N/A" nas demais. Regras: docs/development/git-workflow.md.
Integração: merge commit (sem squash, sem rebase-merge).
-->

## Identificação

- **Tipo:** <!-- feature | fix | chore | build | docs | test | refactor -->
- **Feature / atividade:** <!-- ex.: F03-purchases, FND-foundation, Passo 06 -->
- **Branch:** <!-- ex.: feature/F03-purchases -->
- **Wave:** <!-- W0..W6, ou N/A -->

## Objetivo

<!-- O que este PR entrega, em uma ou duas frases. -->

## Contexto

<!-- Por que agora; dependências já integradas; decisões que motivaram a mudança. -->

## Alterações realizadas

-

## Rastreabilidade

| Item | Referência |
|---|---|
| Requisitos | <!-- RXX, RF-, RNF-, RE-, INV- --> |
| Critérios de aceite | <!-- AC-, XAC-, AC-FND-, AC-ENG- --> |
| ADRs | <!-- ADR-0NN --> |

## Testes

| Comando | Resultado | Observação |
|---|---|---|
| | | |

<!-- Cole só o resumo (contagens, código de saída). Não cole segredos nem logs com dados pessoais. -->

## Impacto e contratos

- **Impactos sobre outras features:**
- **Alterações em contratos compartilhados** (pacotes `api`/`spi`, esquema, rotas, `SecurityConfig`, agregador de rotas, seed): <!-- nenhuma | aditiva | incompatível (exige ADR) -->
- **Migrations novas (faixa da feature):**

## Evidências

<!-- Relatórios de gates, prints, links. -->

## Riscos e pendências

-

---

## Somente para PRs de feature (F01–F07, FND)

<!-- PRs de fundação/infra (Passo 05–08, chore/build/docs) NÃO exigem relatório de avaliação: escreva N/A. -->

| Item | Valor |
|---|---|
| Spec | `docs/features/<pasta>/spec.md` |
| Plano | `docs/features/<pasta>/plan.md` |
| Contrato | `docs/features/<pasta>/contract.md` |
| Commit avaliado | <!-- hash completo --> |
| Relatório de avaliação independente | `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md` |
| Resultado da avaliação | <!-- APROVADO | REPROVADO | PARCIAL --> |
| Critérios cross-feature exercitados | <!-- XAC-... --> |
| Critérios aguardando integração | <!-- XAC-... (nunca marcar como aprovados) --> |

## Checklist

- [ ] Escopo respeitado (só o pacote/pasta da feature ou atividade).
- [ ] Decisões arquiteturais (ADRs) respeitadas.
- [ ] Testes executados e resultados registrados acima.
- [ ] Gates aprovados, quando disponíveis (`npm run gates`, a partir do Passo 07).
- [ ] Contratos compartilhados preservados (ou mudança aditiva registrada).
- [ ] Avaliação independente realizada, quando aplicável.
- [ ] Relatório de avaliação disponível e não editado após o commit, quando aplicável.
- [ ] Documentação atualizada (README, handoff, estado).
- [ ] Nenhuma credencial, `.env` real ou artefato de build incluído.
- [ ] Riscos e pendências registrados.
