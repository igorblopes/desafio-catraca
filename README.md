# Catraca

Plataforma de venda de ingressos para pequenos eventos (shows, workshops, meetups): vitrine web e API de parceiros, pagamento assíncrono por gateway **simulado**, check-in de uso único, cancelamento de eventos com estornos e painel de indicadores.

> [!IMPORTANT]
> **Status: fundação (Passo 05).** Existe apenas a baseline técnica: um backend Spring Boot e um frontend React que compilam e sobem vazios. **Nenhuma funcionalidade de produto está implementada.** As features abaixo são planejadas.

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
| Banco | PostgreSQL + Flyway + Spring JDBC | 17 — **Passo 06 / FND** | ADR-002, ADR-003 |
| Infra local | Docker Compose v2 + Nginx | **Passo 06** | [ADR-012](docs/adrs/ADR-012-local-infrastructure.md) |
| Testes | JUnit 5, AssertJ, ArchUnit, Playwright | JUnit/AssertJ via Boot; demais **Passo 07** | [ADR-011](docs/adrs/ADR-011-testing-strategy.md) |

## Arquitetura

Monólito modular ([ADR-001](docs/adrs/ADR-001-architecture-style.md)): um processo Spring Boot com módulos `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` e o núcleo `shared`, um PostgreSQL, SPA servida por Nginx com proxy `/api`. Visão completa: [docs/architecture.md](docs/architecture.md). Mapa dos módulos e fronteiras: [conventions.md §5](docs/development/conventions.md#5-módulos-do-backend).

## Estrutura do repositório

```text
.
├── .github/pull_request_template.md
├── backend/                 # Spring Boot (pom.xml, mvnw, .mvn/wrapper, src/)
│   └── src/main/java/br/com/catraca/<modulo>/package-info.java
├── frontend/                # React + Vite (package.json, package-lock.json, src/)
├── docs/                    # requisitos, arquitetura, ADRs, PRD, features, produto, templates, development
├── .editorconfig  .gitattributes  .gitignore  .env.example
└── README.md
```

Diretórios futuros (`docker-compose.yml`, `scripts/`, `tests/e2e/`, `AGENTS.md`…) e quem os cria: [conventions.md §3](docs/development/conventions.md#3-estrutura-do-repositório).

## Pré-requisitos

| Uso | Necessário |
|---|---|
| Avaliador (ambiente final) | Linux ou macOS (no Windows, WSL 2), Docker com Compose v2, Git, Node.js LTS |
| Desenvolvimento do backend hoje | Docker (build em container) **ou** JDK 21 local |
| Desenvolvimento do frontend hoje | Node.js LTS (≥ 24) com npm |

Java e Maven **não** são exigidos do avaliador: no Passo 06 o backend passa a ser construído e executado em containers.

## Build e desenvolvimento (disponível hoje)

Backend, com JDK 21 local:

```bash
cd backend
./mvnw clean verify          # compila e roda o smoke test
./mvnw spring-boot:run       # sobe em http://localhost:8080 (health: /actuator/health)
```

Backend, sem Java local (só Docker):

```bash
cd backend
docker run --rm -v "$PWD":/work -w /work eclipse-temurin:21-jdk ./mvnw -B clean verify
```

Frontend:

```bash
cd frontend
npm ci
npm run build                # tsc -b && vite build
npm run lint                 # oxlint
npm run dev                  # http://localhost:5173 (página neutra)
```

## Como rodar

**PENDENTE (Passo 06).** O comando único de subida a partir de um clone limpo (`npm run up`, planejado), o encerramento (`npm run down`) e a seed ainda não existem.

## Endereços

**PENDENTE (Passo 06).** Planejado: aplicação em `http://localhost:${CATRACA_HTTP_PORT:-8080}`.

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

1. **Passo 06** — Infraestrutura e harness mínimo: Dockerfiles, Compose, PostgreSQL, Flyway, subida/encerramento por um comando, seed idempotente, isolamento por worktree.
2. **Passo 07** — Quality gates e estratégia de testes (`npm run gates`, ArchUnit, Playwright, CI).
3. **Passo 08** — Governança dos agentes (`AGENTS.md`, estado das features, protocolo de avaliação).
4. W0 (FND) e as waves de features.
