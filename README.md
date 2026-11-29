# Catraca

Plataforma de venda de ingressos para pequenos eventos (shows, workshops, meetups): vitrine web e API de parceiros, pagamento assíncrono por gateway **simulado**, check-in de uso único, cancelamento de eventos com estornos e painel de indicadores.

> [!IMPORTANT]
> **Status: infraestrutura e quality gates (Passos 06 e 07).** O ambiente sobe por um comando (PostgreSQL + backend Spring Boot + frontend React atrás de Nginx) e `./scripts/gates.sh` valida a baseline, mas a aplicação ainda é **vazia**: **nenhuma funcionalidade de produto está implementada**, não há contas na seed (F01) nem gateway de pagamento (F03). Os testes de negócio entram com as features; gates verdes hoje **não** significam produto aprovado.

## Contexto do desafio

Uma tentativa anterior de construir o Catraca falhou na integração: venda acima da lotação, check-in em evento cancelado, estornos contados como receita, funcionalidades incompatíveis e agentes avaliando o próprio trabalho. Esta reconstrução usa **Spec-Driven Development** e **Harness Engineering**: requisitos, arquitetura, PRD e contratos escritos antes do código; implementação em waves por agentes; avaliação independente; integração por PR; critérios individuais e cross-feature; rastreabilidade entre requisito, código e evidência.

> [!WARNING]
> O brief original do desafio ("Catraca: do brief ao produto em modo agente") **não está no repositório**. Os documentos dos Passos 01–04 foram produzidos de forma parcial e todos os ADRs estão `Proposed`. Esta baseline segue os ADRs propostos (suposição registrada em [bootstrap-report.md](docs/development/bootstrap-report.md)).

## Objetivos

- Nunca vender acima da lotação, inclusive com compras simultâneas nos dois canais.
- Check-in só para ingresso válido de evento ativo, uma única vez.
- Cancelamento irreversível, com estornos que não contam como receita.
- Ambiente reproduzível por um comando a partir de um clone limpo (Docker, Git e Node.js LTS).

## Stack

| Camada | Tecnologia | Versão na baseline | Decisão |
|---|---|---|---|
| Backend | Java + Spring Boot (Maven Wrapper) | Java 21 LTS, Spring Boot 4.1.3, Maven 3.9.16 | [ADR-002](docs/adrs/ADR-002-technology-stack.md) |
| Frontend | React + TypeScript + Vite (npm) | React 19.3.1, TypeScript 7.0.2, Vite 8.4.0 | ADR-002 |
| Banco | PostgreSQL + Flyway + Spring JDBC | PostgreSQL 17.12, Flyway 12.4.0 (esquema de negócio: FND) | ADR-002, ADR-003 |
| Infra local | Docker Compose v2 + Nginx | Compose v2+, nginx 1.30.6 | [ADR-012](docs/adrs/ADR-012-local-infrastructure.md) |
| Testes | JUnit 5, AssertJ, ArchUnit, Playwright | JUnit/AssertJ via Boot; demais **Passo 07** | [ADR-011](docs/adrs/ADR-011-testing-strategy.md) |

## Arquitetura

Monólito modular ([ADR-001](docs/adrs/ADR-001-architecture-style.md)): um processo Spring Boot com módulos `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` e o núcleo `shared`, um PostgreSQL, SPA servida por Nginx com proxy `/api`. Visão completa: [docs/architecture.md](docs/architecture.md). Mapa dos módulos e fronteiras: [conventions.md §5](docs/development/conventions.md#5-módulos-do-backend).

## Estrutura do repositório

```text
.
├── .github/                 # pull_request_template.md, workflows/ci.yml (gates na CI)
├── backend/                 # Spring Boot (pom.xml, mvnw, Dockerfile, src/)
│   └── src/main/resources/db/migration/   # migrations Flyway (vazio até a FND)
├── frontend/                # React + Vite (package.json, lockfile, Dockerfile, nginx.conf, src/)
├── scripts/                 # up, down, status, logs, seed, reset, db-sql, gates (+ lib/)
├── tests/
│   ├── infrastructure/      # smoke, ciclo de vida e isolamento do ambiente
│   ├── concurrency/         # http-burst.mjs (rajadas HTTP simultâneas)
│   └── e2e/                 # Playwright (roda em container)
├── docs/                    # requisitos, arquitetura, ADRs, PRD, features, produto, templates, development
├── docker-compose.yml  docker-compose.db-port.yml  docker-compose.gates.yml  package.json (atalhos npm)
├── .editorconfig  .gitattributes  .gitignore  .env.example
└── README.md
```

Diretórios futuros (`AGENTS.md`, `docs/project-state.md`…) e quem os cria: [conventions.md §3](docs/development/conventions.md#3-estrutura-do-repositório).

## Pré-requisitos

| Uso | Necessário |
|---|---|
| Subir o ambiente (avaliador e agentes) | Linux ou macOS com **Docker** (Compose v2+), **Git** e Bash. No Windows: **WSL 2** (recomendado) ou Git Bash |
| Quality gates (`./scripts/gates.sh`) | Docker, Git, Bash e **Node.js LTS** (≥ 24) |
| Atalhos `npm run …` (opcional) | **Node.js LTS** (≥ 24); nenhuma dependência npm na raiz |
| Verificações HTTP dos scripts | `curl` **ou** Node.js |

Java, Maven, PostgreSQL, Nginx e navegadores **não** são necessários no host: tudo é construído e executado em containers.

## Como subir

```bash
git clone https://github.com/igorblopes/desafio-catraca.git
cd desafio-catraca
./scripts/up.sh          # ou: npm run up
```

O comando constrói as imagens, sobe `db` → `api` → `web` na ordem dos health checks, espera tudo ficar saudável (limite de 300 s) e imprime o resumo terminando em `Environment status: READY` (saída 0). Qualquer falha termina com erro ou `NOT READY` e saída diferente de 0. A primeira subida com cache vazio leva alguns minutos (download de imagens e dependências); as seguintes, cerca de 20 s. Não é preciso criar `.env`.

## Como derrubar

```bash
./scripts/down.sh        # ou: npm run down — remove containers e redes e PRESERVA os dados
./scripts/reset.sh --yes # ou: npm run down:clean — remove também o volume do banco
```

## Como verificar

```bash
./scripts/status.sh                  # containers, health, HTTP, migrações, seed (saída 0 = pronto)
./tests/infrastructure/smoke.sh      # 18 verificações operacionais (ou: npm run test:infra)
./scripts/logs.sh -f api             # logs (serviços: db, api, web)
./scripts/db-sql.sh "select now()"   # SQL dentro do container do banco
```

## Endereços

Com a porta padrão (`CATRACA_HTTP_PORT=8080`), publicada só em `127.0.0.1`:

| O quê | Endereço | Situação |
|---|---|---|
| Frontend (SPA) | http://localhost:8080/ | Página neutra da fundação |
| Base da API (mesma origem, proxy Nginx) | http://localhost:8080/api | Disponível, **sem rotas de negócio** (responde 404 JSON) |
| Saúde do backend | http://localhost:8080/actuator/health, `/actuator/health/liveness`, `/actuator/health/readiness` | Disponível |
| API de parceiros | — | **Não implementada** (F04) |

O backend e o banco não publicam portas: o navegador e o avaliador falam só com o Nginx.

## Configuração

Todos os valores têm padrão; mude-os exportando a variável ou criando `.env` (não versionado) a partir de [`.env.example`](.env.example). Principais: `CATRACA_HTTP_PORT` (porta), `CATRACA_ENV` (identificador do ambiente; padrão = nome da pasta), `CATRACA_DB_PORT` (publica o banco em 127.0.0.1, opcional), `CATRACA_WAIT_TIMEOUT`, `POSTGRES_*` (credenciais **locais**), `SPRING_PROFILES_ACTIVE` (padrão `default,seed`). Tabela completa: [local-environment.md §9](docs/development/local-environment.md#9-variáveis-de-ambiente).

```bash
CATRACA_HTTP_PORT=8090 ./scripts/up.sh
```

## Persistência

Os dados do PostgreSQL ficam no volume `catraca-<ambiente>_db-data`: sobrevivem a `down.sh` e a novas subidas; só `reset.sh --yes` os apaga. Para recomeçar do zero: `./scripts/reset.sh --yes && ./scripts/up.sh`.

## Desenvolvimento paralelo

Cada clone ou worktree é um ambiente isolado (containers, redes, volume e porta próprios). Basta um identificador e uma porta por worktree:

```bash
(cd ../wt-f04 && CATRACA_ENV=f04 CATRACA_HTTP_PORT=8101 ./scripts/up.sh)
(cd ../wt-f05 && CATRACA_ENV=f05 CATRACA_HTTP_PORT=8102 ./scripts/up.sh)
(cd ../wt-f04 && CATRACA_ENV=f04 ./scripts/down.sh)   # a F05 continua no ar
```

Detalhes e proteção contra identificadores repetidos: [local-environment.md §17](docs/development/local-environment.md#17-isolamento-de-worktrees).

## Seed e gateway de pagamento

| Item | Situação |
|---|---|
| Infraestrutura de seed | **Pronta**: roda na subida (após as migrações, antes de o ambiente ficar pronto) e por `./scripts/seed.sh`; hoje informa `NO_CONTRIBUTORS` |
| Contas da seed (Organizador A, Organizador B, Participante) | **Pendente (F01)** |
| Gateway simulado (finais 0001–0004) | **Pendente (F03)**. A configuração padrão já fixa o modo `simulated` com os tempos oficiais (2–5 s e 30–40 s). Nenhuma chave real é usada |

## Diagnóstico

| Problema | O que fazer |
|---|---|
| Porta em uso | `CATRACA_HTTP_PORT=<outra> ./scripts/up.sh` |
| `NOT READY` ou tempo esgotado | O `up.sh` mostra o estado e os logs do serviço com problema; depois `./scripts/logs.sh api` |
| `password authentication failed` | O volume foi criado com outra senha: use a original ou `./scripts/reset.sh --yes` |
| Subida interrompida | `./scripts/down.sh` |

Mais casos: [local-environment.md §18](docs/development/local-environment.md#18-diagnóstico-de-falhas).

## Quality gates

### Comandos principais

```bash
./scripts/up.sh      # sobe o ambiente interativo
./scripts/down.sh    # encerra o ambiente interativo
./scripts/gates.sh   # quality gates completos (ou: npm run gates) — não precisa do up antes
```

`./scripts/gates.sh` cria a própria infraestrutura **isolada por execução** (banco de testes PostgreSQL efêmero, ambiente completo com porta aleatória, containers de Maven, Node e Playwright), roda as verificações, remove tudo o que criou e sai com:

| Código | Significado |
|---|---|
| 0 | todos os gates obrigatórios passaram (`Result: PASS — BASELINE ATUAL`) |
| 1 | algum gate falhou |
| 2 | uso incorreto |
| 3 | impedimento (ex.: Docker indisponível) |
| 130 | interrompido (Ctrl+C) — recursos removidos mesmo assim |

| Gate | Verificação |
|---|---|
| GATE-01 | Configuração, Compose (sem `.env` local), scripts (sintaxe, modo, LF) |
| GATE-02 | ShellCheck |
| GATE-03 | Build do backend (`javac -Xlint:all -Werror`) |
| GATE-04 / 05 / 06 | Testes unitários, de arquitetura (ArchUnit) e de integração com PostgreSQL real |
| GATE-07 / 08 / 09 / 10 | Frontend: `tsc`, oxlint, Vitest + Testing Library, build |
| GATE-11 / 12 / 13 | Ambiente efêmero + smoke, autoteste de concorrência HTTP, E2E (Playwright) |
| GATE-14 | Higiene: segredos versionados e cartões/senhas em logs |

**Perfis:** `./scripts/gates.sh` (full, oficial: CI, avaliação e merge) e `npm run gates:fast` (sem banco nem ambiente, ~1 min; não substitui o full). **Evidências:** `artifacts/quality-gates/<execução>/` (`summary.txt`, `summary.json`, `logs/`, relatórios JUnit, cobertura, traces do Playwright). **Investigar falhas:** o `summary.txt` aponta a evidência de cada gate; ver [testing-guide.md §23](docs/development/testing-guide.md#23-diagnóstico), que também mostra como rodar um teste específico sem Java no host. **Worktrees:** cada execução usa identificadores próprios, então duas worktrees podem rodar os gates ao mesmo tempo sem configuração. **CI:** [`.github/workflows/ci.yml`](.github/workflows/ci.yml) roda o mesmo `./scripts/gates.sh` em PRs para `main`, em pushes e manualmente, e publica as evidências.

**Limitações atuais:** os testes de negócio (regras R01–R13, API de parceiros, compras simultâneas 30 × 5, pagamentos assíncronos, segurança, cross-feature, jornadas E2E) **ainda não existem** e serão incorporados pelas features; estão planejados em [test-strategy-matrix.md](docs/development/test-strategy-matrix.md). Gate aprovado ≠ feature aprovada (avaliação independente) ≠ produto homologado (fluxo oficial na `main`). Catálogo completo: [quality-gates.md](docs/development/quality-gates.md); guia: [testing-guide.md](docs/development/testing-guide.md).

## Desenvolvimento sem Docker (opcional)

```bash
cd frontend && npm ci && npm run dev   # http://localhost:5173 (sem proxy para o backend)
cd frontend && npm ci && npm test      # testes do frontend no host (Node LTS)
cd backend && ./mvnw test              # exige JDK 21 local; unitários e arquitetura (integração: só pelos gates)
```

## Credenciais

**PENDENTE (F01).** As contas da seed e a chave de parceiro serão locais e simuladas, documentadas aqui quando existirem. Nenhuma credencial real é usada.

## Mapa dos artefatos

| Artefato | Caminho |
|---|---|
| Requisitos | [docs/requirements.md](docs/requirements.md) |
| Arquitetura | [docs/architecture.md](docs/architecture.md) e [docs/architecture/](docs/architecture/) |
| ADRs | [docs/adrs/](docs/adrs/README.md) |
| PRD | [docs/PRD.md](docs/PRD.md) |
| Specs, planos e contratos | [docs/features/](docs/features/README.md) (`<feature>/spec.md`, `plan.md`, `contract.md`) |
| Rastreabilidade e grafo | [docs/product/](docs/product/) |
| Templates (spec, plano, contrato, avaliação, handoff, estado) | [docs/templates/](docs/templates/) |
| Convenções | [docs/development/conventions.md](docs/development/conventions.md) |
| Git workflow | [docs/development/git-workflow.md](docs/development/git-workflow.md) |
| Relatório da fundação | [docs/development/bootstrap-report.md](docs/development/bootstrap-report.md) |
| Ambiente local (operação) | [docs/development/local-environment.md](docs/development/local-environment.md) |
| Relatório de infraestrutura | [docs/development/infrastructure-report.md](docs/development/infrastructure-report.md) |
| Guia de testes | [docs/development/testing-guide.md](docs/development/testing-guide.md) |
| Quality gates (catálogo) | [docs/development/quality-gates.md](docs/development/quality-gates.md) |
| Matriz de testes por feature | [docs/development/test-strategy-matrix.md](docs/development/test-strategy-matrix.md) |
| Relatório dos quality gates | [docs/development/quality-gates-report.md](docs/development/quality-gates-report.md) |

## Decisões

ADRs 001–012, todos `Proposed`: índice em [docs/adrs/README.md](docs/adrs/README.md). Decisões complementares do Passo 05: [bootstrap-report.md §6](docs/development/bootstrap-report.md#6-decisões-complementares-e-suposições).

## Estratégia de desenvolvimento

Spec → plano → contrato → implementação na branch/worktree da feature → gates → avaliação independente em sessão própria → PR com merge commit → handoff. Detalhes: [features/README.md](docs/features/README.md) e [git-workflow.md](docs/development/git-workflow.md).

## Features e waves (planejadas)

| Wave | Feature | Situação |
|---|---|---|
| W0 | FND — Fundação e harness | Não iniciada |
| W1 | F01 — Identidade | Não iniciada |
| W2 | F02 — Eventos e vitrine | Não iniciada |
| W3 | F03 — Compras e pagamentos | Não iniciada |
| W4 (paralela) | F04 — API de parceiros ∥ F05 — Check-in | Não iniciadas |
| W5 | F06 — Cancelamento e estornos | Não iniciada |
| W6 | F07 — Painel | Não iniciada |
| — | HML — Homologação | Não iniciada |

## Contribuição

Branches `chore/`, `feature/<ID>-<slug>`, `fix/`; Conventional Commits; PR com o [template](.github/pull_request_template.md); merge sem squash. Ver [git-workflow.md](docs/development/git-workflow.md) e [conventions.md](docs/development/conventions.md).

## Próximos passos

1. ~~Passo 06 — Infraestrutura e harness mínimo~~: concluído (ver [local-environment.md](docs/development/local-environment.md) e [infrastructure-report.md](docs/development/infrastructure-report.md)).
2. ~~Passo 07 — Quality gates e estratégia de testes~~: implementado (ver [quality-gates-report.md](docs/development/quality-gates-report.md)).
3. **Passo 08** — Governança dos agentes (`AGENTS.md`, estado das features, protocolo de avaliação).
4. W0 (FND) e as waves de features.
