# Catraca — Git workflow (branches, commits, PRs e paralelismo)

| Campo | Valor |
|---|---|
| Versão | 0.1.0 |
| Criado em | Passo 05 (2026-11-28) |
| Base | [PRD §24](../PRD.md#24-estratégia-de-paralelização) (wave paralela, DEC-08), [architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes), ADR-012 |
| Repositório | https://github.com/igorblopes/desafio-catraca (público, branch padrão `main`) |

## 1. Modelo

Fluxo simples baseado em `main` + branches de trabalho curtas, integradas por Pull Request com **merge commit** (sem squash e sem rebase-merge).

```mermaid
gitGraph
    commit id: "docs P01-P04"
    branch chore/project-bootstrap
    commit id: "build: backend"
    commit id: "build: frontend"
    checkout main
    merge chore/project-bootstrap
    branch feature/FND-foundation
    commit id: "W0"
    checkout main
    merge feature/FND-foundation
```

## 2. Responsabilidade da `main`

- Sempre compilável; é a baseline da qual toda branch e todo worktree parte.
- Contém apenas trabalho integrado. Entrega final do desafio = `main`.
- Histórico preservado: **proibido** force push, reset, rebase ou reescrita de commits já publicados.
- Gates (quando existirem, Passo 07) rodam na `main` após cada merge.

## 3. Nomes de branches

| Prefixo | Uso | Exemplos |
|---|---|---|
| `chore/` | Fundação, infraestrutura, governança (Passos 05–08) | `chore/project-bootstrap`, `chore/local-harness`, `chore/quality-gates`, `chore/agent-governance` |
| `feature/<ID>-<slug>` | Implementação de uma feature do PRD | `feature/FND-foundation`, `feature/F01-identity`, `feature/F02-events`, `feature/F03-purchases`, `feature/F04-partner-api`, `feature/F05-check-in`, `feature/F06-cancellation`, `feature/F07-dashboard` |
| `fix/<ID>-<slug>` | Correção após avaliação reprovada ou bug integrado | `fix/F06-late-payment-transition` |
| `docs/<slug>` | Mudança só documental (ex.: revisão de spec) | `docs/f03-spec-0.2.0` |

Os nomes `feature/*` seguem as pastas de `docs/features/` (fonte: PRD e planos). Branches são criadas **quando a implementação começa**, nunca antecipadamente.

## 4. Ciclo de uma branch

1. Atualize a `main` local: `git switch main && git pull --ff-only`.
2. Crie a branch (ou o worktree, §8) a partir da `main`.
3. Commits pequenos e coerentes (§6). Faça push cedo: `git push -u origin <branch>`.
4. Para incorporar mudanças da `main`: `git merge main` (preferido, preserva datas) ou `git rebase main` **apenas** enquanto a branch não foi publicada.
5. Conflitos: resolva sem mudar contratos compartilhados; se a resolução exigir mudança de contrato, pare e registre (conventions.md §10). Rode os testes/gates de novo.
6. Abra o PR com o [template](../../.github/pull_request_template.md).
7. Após correções em código já avaliado, a feature é **reavaliada** (novo relatório; o antigo não é editado).
8. Merge com merge commit; depois apague a branch remota e local (`git push origin --delete <branch>`, `git branch -d <branch>`).

## 5. Pull Requests

| Tipo de PR | Exige | Não exige |
|---|---|---|
| Fundação / infra (`chore/`, `build`, `docs`) | Descrição, testes/builds executados, revisão de segredos | Relatório de avaliação de feature |
| Feature (`feature/`) | Spec, plano, contrato, commit avaliado, relatório EVAL aprovado, XAC exercitados e pendentes | — |
| Correção (`fix/`) | Referência ao relatório reprovado e nova avaliação | — |

- Merge **sem squash** (DEC-08): os commits individuais são evidência temporal do paralelismo (AC-ENG-016).
- Wave paralela W4: o primeiro PR aprovado entra; o segundo incorpora a `main`, roda gates de novo e é reavaliado se houve mudança de código (PRD §24.4).

## 6. Commits (Conventional Commits)

Formato: `<tipo>(<escopo opcional>): <resumo em inglês, imperativo, ≤ 72 colunas>`

| Tipo | Uso |
|---|---|
| `feat` | Funcionalidade de feature |
| `fix` | Correção |
| `test` | Só testes |
| `build` | Build, dependências, wrappers, scaffolds |
| `chore` | Estrutura, configuração de repositório |
| `docs` | Documentação, specs, ADRs, relatórios |
| `refactor` | Mudança sem alteração de comportamento |
| `ci` | Pipeline (Passo 07) |

**Escopo:** o ID da feature (`F01`…`F07`, `FND`) ou a área (`backend`, `frontend`, `deps`). Ex.: `feat(F01): implement participant registration`, `test(F03): verify concurrent ticket purchases`, `fix(F06): prevent late payment state transitions`, `build(deps): bump vite to 8.4.1`.

**Regras:**

- Um commit = uma mudança coerente que compila. Não misture refatoração, dependência e feature.
- Mudança de spec/plano/contrato em commit `docs(<F>)` próprio, com versão do documento incrementada.
- Relatório de avaliação: commit `docs(<F>): add evaluation report EVAL-<F>-NNN`; o arquivo **nunca** é editado depois (um commit por arquivo, AC-ENG-015).
- Proibido: commits artificiais para gerar evidência, alterar datas de autor/commit (`GIT_*_DATE`, `--date`) ou reescrever histórico publicado.
- Identidade: a configurada pelo próprio desenvolvedor/agente na máquina; nunca inventar nome ou e-mail.

## 7. Proteção da `main`

| Regra | Situação em 2026-11-28 |
|---|---|
| Integração por PR | **Convenção documentada** (não configurada no GitHub) |
| Proibir force push e exclusão da `main` | **Planejada**: configurar no GitHub (Settings → Rules) pelo mantenedor; não configurada no Passo 05 (GitHub CLI ausente na máquina) |
| Revisões obrigatórias | **Não** será exigida aprovação de terceiros (projeto individual; o mantenedor precisa integrar). Revisão = avaliação independente |
| Status checks obrigatórios | **Depende do Passo 07** (gates/CI). Não configurar checks que ainda não existem |
| Imutabilidade de relatórios de avaliação | Verificação automática no GATE-15 (Passo 08, `scripts/governance/check-report-immutability.mjs`) |
| Controle de contratos compartilhados | Convenção (conventions.md §10); checklist do PR |

> [!NOTE]
> A baseline do Passo 05 foi integrada à `main` por merge local `--no-ff` da branch `chore/project-bootstrap` e push, porque ainda não havia proteção nem CLI do GitHub para abrir PR. A partir do Passo 06, tudo entra por PR.

## 8. Desenvolvimento paralelo com Git worktrees

Cada agente trabalha num **worktree** próprio (diretório e branch próprios) partindo da mesma `main` estável. O avaliador usa outro worktree, criado a partir do commit avaliado.

Comandos de referência — **executar só quando a wave W4 começar** (nenhum worktree é criado no Passo 05):

```bash
git switch main && git pull --ff-only
git worktree add -b feature/F04-partner-api ../catraca-f04 main
git worktree add -b feature/F05-check-in    ../catraca-f05 main

# avaliador (somente leitura do código), a partir do commit exato:
git worktree add --detach ../catraca-eval-f04 <commit-avaliado>

# limpeza após o merge
git worktree remove ../catraca-f04
git worktree prune
```

**Recursos compartilhados e coordenação:**

| Recurso | Regra |
|---|---|
| `pom.xml`, `package.json`, lockfiles | Não alterar na wave paralela; se inevitável, mudança aditiva em commit `build(deps)` próprio, registrada no handoff |
| Migrations | Faixa da feature (`V4_*`, `V5_*`); esquema da W4 já entregue pela FND (DEC-05) |
| Pacotes `api`/`spi`, `TicketLifecycle`, `EventLocks` | Congelados após W3; só aditivo |
| Rotas e `SecurityConfig` | Prefixos fechados na FND; features não editam `SecurityConfig` |
| Agregador de rotas do frontend | Uma linha por feature |
| README, `project-state.json` (Passo 08; antes proposto como `docs/project-state.md`) | Cada feature edita só a própria entrada/seção; conflito resolvido no segundo PR ([project-state-guide §6](project-state-guide.md#6-atualização-concorrente)) |
| Estrutura de testes e scripts de gates | Só o Passo 07 / FND altera |

**Isolamento de ambiente** (implementado no Passo 06, ADR-012): nome do projeto Compose derivado da pasta do worktree (prefixa containers, volumes e rede), sem `container_name`, única porta publicada configurável por `.env` local, gates em projeto efêmero sem portas e com banco em `tmpfs`.
