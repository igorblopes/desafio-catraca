# ADR-012 — Infraestrutura local e isolamento de ambientes

| Campo | Valor |
|---|---|
| Identificador | ADR-012 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-002](ADR-002-technology-stack.md) |
| Relacionados | [ADR-011](ADR-011-testing-strategy.md) |
| Detalhe (fonte de verdade) | [architecture.md §24](../architecture.md#24-infraestrutura-local) |

## Contexto

O ambiente precisa subir com um comando a partir de um clone limpo, com seed idempotente, sem credenciais reais e sem runtimes além de Docker, Git e Node LTS. Vários agentes trabalharão em Git worktrees simultâneos, cada um podendo subir ambiente e rodar gates.

## Problema

Definir a composição Docker e uma estratégia de isolamento que evite conflitos de portas, nomes de containers, volumes, redes e dados entre worktrees.

## Direcionadores

ASR-012, ASR-013, ASR-014.

## Requisitos relacionados

RE-009, RE-010, RE-011, RE-013; RNF-012, RNF-014.

## Alternativas

| Critério | Containers com `container_name` e portas fixas | 🟩 Projeto Compose por worktree (`-p`) + portas por variável + gates sem portas publicadas | Um ambiente compartilhado por todos os agentes |
|---|---|---|---|
| Conflito de nomes | 🟥 sim | Não: nomes prefixados pelo projeto | Não |
| Conflito de portas | 🟥 sim | Só no ambiente interativo, resolvido por `.env` local | Não |
| Isolamento de dados | Não | Volumes por projeto | 🟥 nenhum |
| Simplicidade para o avaliador | Alta | Alta (padrões funcionam sem `.env`) | — |

## Decisão

- Serviços: `db` (PostgreSQL), `api` (Spring Boot, build multi-stage Maven → JRE), `web` (build Vite → Nginx com proxy `/api`); perfil `test` adiciona `db-test` (`tmpfs`), `backend-tests` (Maven) e `e2e` (Playwright).
- Sem `container_name`; nome do projeto = `catraca-<nome-da-pasta-do-worktree>` (calculado pelo script).
- Única porta publicada: `web` em `${CATRACA_HTTP_PORT:-8080}`; banco sem porta publicada por padrão.
- Gates rodam em projeto próprio efêmero (`catraca-gates-<worktree>`), sem portas publicadas, e terminam com `down -v`.
- Migrações Flyway na subida do `api`; seed idempotente na subida (perfil `seed`) e por comando.
- Health checks: `pg_isready` no `db`; `/actuator/health` no `api`; `depends_on: condition: service_healthy`.
- Comandos via scripts `npm` na raiz (Node LTS garantido).

## Justificativa

O isolamento vem de recursos nativos do Compose (nome do projeto), sem ferramenta extra; o avaliador usa os padrões sem configurar nada.

## Consequências

- ➕ N worktrees com gates simultâneos sem colisão.
- ➖ Cada worktree com ambiente interativo próprio precisa de porta diferente (`.env` local não versionado).

## Riscos

Consumo de memória com muitos ambientes simultâneos; imagens grandes no primeiro build (cache compartilhado entre worktrees ajuda).

## Estratégia de validação

Gate G6: clone limpo → `up` → health → seed 2× → `down` sem containers/volumes remanescentes; dois worktrees rodando gates ao mesmo tempo.

## Referências

Docker Compose — *Project name*, *Profiles*, *Healthcheck / depends_on*. https://docs.docker.com/compose/

## Condições para revisar

Brief fixar nomes de comandos ou portas; necessidade de HTTPS local.
