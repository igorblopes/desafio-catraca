# Catraca — Relatório de fundação (Passo 05)

| Campo | Valor |
|---|---|
| Etapa | Passo 05 — Inicialização do repositório e estrutura do projeto |
| Data | 2026-11-28 |
| Repositório | https://github.com/igorblopes/desafio-catraca (público) |
| Branch de trabalho | `chore/project-bootstrap` (integrada à `main` por merge `--no-ff`) |
| Baseline técnica publicada | `main` @ `28e9a8ebf421c7db80512bbe0180651cf141e7cf` (push em 2026-11-28T21:35:38Z) |
| Natureza | Relatório de **fundação**. Não é relatório de avaliação independente de feature; nenhuma feature foi implementada ou marcada como concluída |

> [!WARNING]
> **Suposição principal (DEC-P05-01):** a baseline segue os ADRs 001–012, que ainda estão `Proposed`. O brief original não está no repositório (OPEN-P-01). Se a revisão humana rejeitar ADR-002 ou ADR-012, ou o brief impuser outra stack, esta baseline deve ser revista antes da W0.

## 1. Estado inicial

| Item | Encontrado |
|---|---|
| Repositório Git | Existente, branch `main`, 1 commit (`e377a73` — documentos dos Passos 01–04), árvore limpa, nenhum arquivo não rastreado |
| Remote | `origin` → `https://github.com/igorblopes/desafio-catraca.git`, público, branch padrão `main`, sincronizado com o local (`e377a73`) |
| Identidade Git | Já configurada pelo usuário (não alterada; nenhuma identidade inventada) |
| Código | Nenhum (`backend/` e `frontend/` inexistentes) |
| Documentação | `docs/requirements.md`, `docs/architecture.md`, `docs/architecture/` (10 arquivos), `docs/adrs/` (12 ADRs + índice), `docs/PRD.md`, `docs/features/` (FND, F01–F07, HML, README, procedimentos), `docs/product/` (7 arquivos, inclui `handoff-p05.md`), `docs/templates/` (6 templates) |
| Ausentes | Brief original (`docs/brief.md`); `AGENTS.md`; `docs/project-state.md`; arquivos de configuração do repositório |
| Arquivos sensíveis | Nenhum encontrado (varredura de padrões de chave/token no histórico e nos arquivos novos) |

**Estratégia adotada:** preservar o histórico e o remote existentes (sem novo `git init`, sem novo repositório no GitHub), trabalhar na branch `chore/project-bootstrap`, validar builds em containers Linux a partir de um clone limpo, revisar o conteúdo staged e integrar à `main` por merge sem squash.

## 2. Ferramentas e versões

| Ferramenta | Versão encontrada | Versão esperada | Situação |
|---|---|---|---|
| Git | 2.55.0.windows.2 | qualquer recente | ✅ |
| GitHub CLI (`gh`) | **ausente** | opcional | ⚠️ Repositório já existia; push feito com o Git (credential manager). Proteção de branch e PR não configurados por CLI |
| Docker Engine | 29.9.2 (Docker Desktop, Linux) | com Compose v2 | ✅ |
| Docker Compose | v5.6.1 | v2+ | ✅ (não usado neste passo) |
| Node.js | 26.13.0 (local); 24.22.3 (container de validação) | LTS | ✅ ambas são LTS; `engines.node >=24` |
| npm | 11.20.0 | o do Node | ✅ |
| Yarn / pnpm | ausentes | não usar | ✅ |
| Java (JDK) | **ausente no host** | 21 em container | ✅ build em `eclipse-temurin:21-jdk` |
| Maven / Gradle global | ausentes | não usar | ✅ Maven Wrapper (Maven 3.9.16 baixado pelo wrapper) |
| WSL | 2 (distro `docker-desktop`) | WSL no Windows | ✅ |
| SO de desenvolvimento | Windows 11 | Linux/macOS para o avaliador | ⚠️ validação final feita em containers Linux |

Nenhuma ferramenta foi instalada globalmente e nenhuma configuração global foi alterada. Imagens Docker baixadas: `maven:3.9.16-eclipse-temurin-21` (só para gerar o wrapper), `eclipse-temurin:21-jdk`, `node:24-bookworm-slim`.

## 3. Stack efetivamente utilizada (PEND-STACK-01)

Versões verificadas em 2026-11-28 no Maven Central e no registry do npm.

| Componente | Versão | Fonte da decisão |
|---|---|---|
| Java | 21 (LTS) | ADR-002 ("Java 21 LTS ou 25 LTS") |
| Spring Boot | 4.1.3 (Spring Framework 7.0.11, Tomcat 11.0.27, Jackson 3.1.8) | ADR-002 ("linha estável 4.x") |
| Maven Wrapper / Maven | 3.3.4 (`only-script`) / 3.9.16 | ADR-002, ADR-012 (Maven) |
| JUnit Jupiter / AssertJ / Mockito | 6.0.3 / 3.27.7 / 5.23.0 (gerenciados pelo Boot) | ADR-011 |
| React / React DOM | 19.3.1 | ADR-002 ("19.x") |
| TypeScript | 7.0.2 | scaffold do Vite (ver DIV-P05-02) |
| Vite / @vitejs/plugin-react | 8.4.0 / 6.3.0 | ADR-002 ("Vite estável corrente") |
| oxlint | 1.94.0 | scaffold do Vite (ver DEC-P05-07) |
| Gerenciador de pacotes | npm (lockfile v3) | DEC-P05-09 |

Versões já gerenciadas pelo Boot 4.1.3 para o Passo 06 (não adicionadas): Flyway 12.4.0, driver PostgreSQL 42.7.14.

## 4. Estrutura criada (real)

```text
.
├── .editorconfig
├── .env.example
├── .gitattributes
├── .gitignore
├── .github/
│   └── pull_request_template.md
├── README.md
├── backend/
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── mvnw                       (100755, LF)
│   ├── mvnw.cmd                   (CRLF)
│   ├── pom.xml
│   └── src/
│       ├── main/java/br/com/catraca/
│       │   ├── CatracaApplication.java
│       │   ├── shared/package-info.java
│       │   ├── identity/package-info.java
│       │   ├── events/package-info.java
│       │   ├── tickets/package-info.java
│       │   ├── payments/package-info.java
│       │   ├── partnerapi/package-info.java
│       │   ├── checkin/package-info.java
│       │   ├── cancellation/package-info.java
│       │   └── dashboard/package-info.java
│       ├── main/resources/application.yml
│       └── test/java/br/com/catraca/CatracaApplicationSmokeTest.java
├── frontend/
│   ├── .oxlintrc.json
│   ├── index.html
│   ├── package.json
│   ├── package-lock.json
│   ├── tsconfig.json  tsconfig.app.json  tsconfig.node.json
│   ├── vite.config.ts
│   └── src/
│       ├── App.tsx               (página neutra)
│       ├── index.css
│       └── main.tsx
└── docs/
    ├── (Passos 01–04, preservados sem alteração)
    └── development/
        ├── conventions.md
        ├── git-workflow.md
        └── bootstrap-report.md   (este arquivo)
```

Não criados de propósito (sem conteúdo útil ainda): `scripts/`, `tests/`, `reports/`, `frontend/public/`, `frontend/src/{shared,features}/`, subpacotes `api/application/domain/persistence/web`, `docker-compose.yml`, Dockerfiles, `package.json` na raiz, `AGENTS.md`, `docs/project-state.md`. Quem cria cada um: [conventions.md §3](conventions.md#3-estrutura-do-repositório).

## 5. Arquivos preservados e reorganização

- Todos os 66 arquivos de `docs/` dos Passos 01–04 foram preservados **sem nenhuma alteração** (`git diff e377a73 HEAD -- docs ':!docs/development'` vazio). Identificadores, critérios e decisões intactos.
- Nenhum documento foi movido; nenhum link relativo existente mudou. Links dos documentos novos verificados por script (todos resolvem).
- Nenhuma duplicação de fonte de verdade: `conventions.md` resume a tabela de módulos e aponta para `architecture.md §10` como autoridade.
- O template de relatório de avaliação (`docs/templates/evaluation-report-template.md`) foi preservado; nenhum relatório de avaliação foi criado.

## 6. Decisões complementares e suposições

| ID | Decisão | Justificativa |
|---|---|---|
| DEC-P05-01 | Seguir os ADRs `Proposed` como stack aprovada | Orientação recebida para este passo; é **suposição** até a revisão humana (handoff-p05 pede aceite de ADR-002 e ADR-012) |
| DEC-P05-02 | Java 21 em vez de 25 | Primeira opção do ADR-002; suporte mais amplo das ferramentas planejadas |
| DEC-P05-03 | Spring Boot 4.1.3 em vez de 4.2.0 | 4.2.0 saiu em 2026-11-19 (9 dias); 4.1.x é a linha estável com patches. Upgrade em PR próprio quando houver motivo |
| DEC-P05-04 | Maven + Wrapper (`only-script`), groupId `br.com.catraca`, artifactId `catraca-backend`, versão `0.1.0-SNAPSHOT`, pacote raiz `br.com.catraca` | Valores candidatos do prompt e de architecture.md §10, sem divergência anterior |
| DEC-P05-05 | Dependências mínimas: `webmvc`, `actuator` (só `health`), `webmvc-test` | JDBC, Flyway, PostgreSQL, Security, Validation e ArchUnit exigem banco ou pertencem à FND/Passo 07; adicioná-las agora quebraria o smoke test sem infraestrutura |
| DEC-P05-06 | Fronteiras de módulo por `package-info.java` sem classes | Fixa nomes e responsabilidades sem código especulativo |
| DEC-P05-07 | Manter `oxlint` (padrão do scaffold) | ADR-002 não define linter; escolha final do Passo 07 |
| DEC-P05-08 | React Router **não** instalado | Não há rotas; entra com o agregador de rotas na TASK-FND-011 (ADR-002 o prevê) |
| DEC-P05-09 | npm, versões exatas no `package.json`, `package-lock.json` versionado | Reprodutibilidade; um único gerenciador |
| DEC-P05-10 | `.env.example` com só `SERVER_PORT` ativo e demais variáveis marcadas `[PLANEJADO]` | Referência de nomes de architecture.md §24 sem fingir que já são lidas |
| DEC-P05-11 | Integração da baseline por merge local `--no-ff` + push | Sem `gh` e sem proteção configurada; preserva os commits individuais (DEC-08) |
| DEC-P05-12 | Repositório remoto mantido como `desafio-catraca` | Já existia, público, do mesmo proprietário; criar `catraca` duplicaria o projeto |

**Divergências registradas** (nenhum documento anterior foi alterado):

| ID | Divergência | Tratamento |
|---|---|---|
| DIV-P05-01 | `handoff-p05.md §10` sugere que o Passo 05 crie "Compose mínimo, `package.json` com scripts esqueleto e `AGENTS.md` iniciais"; o prompt do Passo 05 delega Compose ao Passo 06 e `AGENTS.md` ao Passo 08, e proíbe comandos inexistentes | Seguido o prompt do Passo 05; itens listados no handoff abaixo |
| DIV-P05-02 | ADR-002 cita "TS 5.x" (versões declaradas não verificadas); o scaffold corrente do Vite usa TypeScript 7.0.2 | Mantido 7.0.2 (build e lint verdes). **Revisão humana**: se preferir a linha anterior, fixar `typescript` 5.x/6.x em PR `build(deps)` |
| DIV-P05-03 | Pastas do frontend: o prompt exemplifica `features/{identity,events,…}`; architecture.md §21 define `features/{auth,storefront,tickets,organizer-events,checkin,dashboard}` e handoff-p05 acrescenta `cancellation` | Documentado o da arquitetura (+`cancellation`); pastas criadas pelas features |
| DIV-P05-04 | Módulos backend: o prompt exemplifica `partner`; architecture.md §10 usa `partnerapi` | Usado `partnerapi` |
| DIV-P05-05 | Tabela do prompt lista Testcontainers; ADR-002 escolhe banco `db-test` do Compose | Segue ADR-002 (Passo 07) |
| DIV-P05-06 | ADR-011 fala em "JUnit 5"; Spring Boot 4.1.3 gerencia JUnit Jupiter 6.0.3 | Aceito o gerenciado pelo Boot (mesma API Jupiter) |

## 7. Dependências

| Dependência | Versão | Finalidade | Decisão relacionada |
|---|---|---|---|
| `spring-boot-starter-parent` | 4.1.3 | Gestão de versões e plugins | ADR-002, DEC-P05-03 |
| `spring-boot-starter-webmvc` | 4.1.3 | Servidor HTTP / Spring MVC | ADR-002 |
| `spring-boot-starter-actuator` | 4.1.3 | `/actuator/health` para o Compose | ADR-012, architecture.md §23 |
| `spring-boot-starter-webmvc-test` (test) | 4.1.3 | JUnit Jupiter, AssertJ, MockMvc | ADR-011 |
| `spring-boot-maven-plugin` | 4.1.3 | Jar executável | ADR-012 |
| `react`, `react-dom` | 19.3.1 | UI | ADR-002 |
| `vite`, `@vitejs/plugin-react` | 8.4.0, 6.3.0 | Build/dev server | ADR-002 |
| `typescript` | 7.0.2 | Tipagem | ADR-002, DIV-P05-02 |
| `@types/react`, `@types/react-dom`, `@types/node` | 19.3.0, 19.3.0, 26.6.6 | Tipos | scaffold |
| `oxlint` | 1.94.0 | Lint mínimo | DEC-P05-07 |

**Adiadas:** `spring-boot-starter-jdbc`, `flyway-core` + `flyway-database-postgresql`, `postgresql` (Passo 06 / TASK-FND-003); `spring-boot-starter-security` (TASK-FND-007); `spring-boot-starter-validation` (F01+); `archunit-junit5` (Passo 07 / TASK-FND-010); `react-router` (TASK-FND-011); Playwright (Passo 07).

**Vulnerabilidades:** `npm audit` → 0 vulnerabilidades (produção e desenvolvimento). Backend sem verificação automatizada disponível neste passo (OWASP/Dependabot ficam para o Passo 07).

## 8. Validações executadas

| Validação | Comando (diretório) | Resultado | Evidência |
|---|---|---|---|
| Geração do Maven Wrapper | `mvn org.apache.maven.plugins:maven-wrapper-plugin:3.3.4:wrapper -Dmaven=3.9.16` em `maven:3.9.16-eclipse-temurin-21` (`backend/`) | ✅ exit 0 | `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` |
| Build + testes backend (cache vazio) | `./mvnw -B -ntp clean verify` em `eclipse-temurin:21-jdk` (`backend/`) | ✅ exit 0, ~120 s; `Tests run: 1, Failures: 0, Errors: 0`; BUILD SUCCESS | Aviso esperado do JDK sobre agente dinâmico (Mockito/Byte Buddy); sem erros |
| Smoke test | `CatracaApplicationSmokeTest`: contexto sobe e `GET /actuator/health` → 200 `{"status":"UP"}` | ✅ | Saída do Surefire |
| Instalação limpa frontend | `npm ci` (`frontend/`, Node 26.13.0) | ✅ exit 0, 29 pacotes, ~2 s | — |
| Build frontend | `npm run build` (`tsc -b && vite build`) | ✅ exit 0, ~1 s; `dist/assets/index-*.js` 219 kB (68 kB gzip) | — |
| Lint frontend | `npm run lint` | ✅ 0 avisos, 0 erros | — |
| Auditoria npm | `npm audit` / `npm audit --omit=dev` | ✅ 0 vulnerabilidades | — |
| **Clone limpo — backend** | `git clone --no-local` → `./mvnw -B -ntp clean verify` em `eclipse-temurin:21-jdk` | ✅ BUILD SUCCESS, 1 teste, ~25 s; `mvnw` com modo `-rwxr-xr-x` | Comprova wrapper executável no Linux |
| **Clone limpo — frontend** | `npm ci && npm run build && npm run lint` em `node:24-bookworm-slim` | ✅ exit 0, ~12 s | Comprova Node 24 LTS |
| Higiene Git | `git diff --check e377a73 HEAD` | ✅ sem problemas | — |
| Finais de linha | `git ls-files --eol` | ✅ `mvnw` LF, `mvnw.cmd` CRLF, demais LF | — |
| Documentos preservados | `git diff e377a73 HEAD -- docs ':!docs/development'` | ✅ vazio | 35 arquivos adicionados, 0 modificados |
| Segredos | varredura por padrões (`api key`, `token`, `password`, chaves privadas, `ghp_`, `AKIA…`) nos arquivos novos e no histórico | ✅ só ocorrências esperadas (comentários, variáveis vazias, valor `catraca-dev-only` de desenvolvimento, variáveis do wrapper) | — |
| Arquivos ignorados | `git check-ignore` em `backend/target`, `frontend/node_modules`, `frontend/dist` | ✅ ignorados; `.env.example` versionado | — |
| Remote | `git ls-remote origin main` e API pública do GitHub | ✅ `main` = `28e9a8e`, `visibility: public`, `default_branch: main` | — |
| Arquivos publicados | `raw.githubusercontent.com/.../28e9a8e/<arquivo>` para README, `pom.xml`, `mvnw`, lockfile, PRD, conventions, template de PR | ✅ HTTP 200 | — |

Não executado: `./mvnw spring-boot:run` interativo (o smoke test já sobe o contexto); `npm run dev` interativo; Docker Compose (Passo 06).

## 9. Commits produzidos

| Hash | Mensagem |
|---|---|
| `baf145c` | chore: initialize repository conventions |
| `cb8355f` | build: bootstrap backend application |
| `ad84b33` | build: bootstrap frontend application |
| `f31eb9d` | build: mark Maven Wrapper script as executable |
| `128c4ec` | docs: establish development conventions, git workflow and PR template |
| `6e352e6` | docs: add initial README for the foundation stage |
| `28e9a8e` | Merge branch 'chore/project-bootstrap': technical baseline (Passo 05) |

Este relatório entra num commit seguinte (`docs: add bootstrap report for Passo 05`), integrado à `main` pelo mesmo fluxo. Autor dos commits: a identidade Git já configurada na máquina. Nenhum commit artificial, nenhuma data alterada, nenhum force push.

## 10. Repositório remoto

| Item | Situação |
|---|---|
| URL | https://github.com/igorblopes/desafio-catraca |
| Visibilidade | Pública (verificada pela API) |
| Branch principal | `main` (padrão do repositório) |
| Baseline | `28e9a8e` publicada em 2026-11-28T21:35:38Z (fast-forward de `e377a73`, sem reescrita) |
| Branch `chore/project-bootstrap` | Local; não publicada (já integrada) |
| Proteção da `main` | **Não configurada** (sem `gh`; ver [git-workflow.md §7](git-workflow.md#7-proteção-da-main)) |

## 11. Riscos

| Risco | Impacto | Mitigação |
|---|---|---|
| ADRs `Proposed` e brief ausente | Stack ou nomes podem mudar | Revisão humana antes da W0; baseline pequena, fácil de ajustar |
| TypeScript 7 é major recente (DIV-P05-02) | Incompatibilidade com ferramentas futuras (ex.: plugins de lint, Playwright TS) | Build verde hoje; voltar à linha anterior em PR próprio se o Passo 07 encontrar problema |
| Spring Boot 4 / Jakarta / JUnit 6 | Bibliotecas futuras (ArchUnit, Flyway) precisam ser compatíveis | Boot 4.1.3 já gerencia Flyway 12.4.0 e driver PG 42.7.14; verificar ArchUnit no Passo 07 |
| Primeiro build baixa Maven e dependências (~2 min sem cache) | Tempo do G6 | Cache de camadas Docker no Passo 06 |
| `main` sem proteção | Push direto acidental | Configurar regra no GitHub (sem status checks até o Passo 07) |
| Desenvolvimento em Windows | Modo executável e CRLF | `.gitattributes` + modo 100755 no índice, validados em clone Linux |

## 12. Impedimentos

| Impedimento | Efeito | Como resolver |
|---|---|---|
| GitHub CLI ausente | Proteção da `main` não configurada; PR da baseline não aberto (merge local) | Configurar no GitHub: Settings → Rules → Rulesets → `main`: bloquear force push e exclusão; não exigir aprovações nem status checks ainda |
| Brief ausente (OPEN-P-01) | Stack/nomes de comandos baseados em propostas | Adicionar `docs/brief.md` e reconciliar |
| JDK ausente no host | Build do backend só via Docker | Já contornado; no Passo 06 o build é sempre em container |

## 13. Critérios de aceite desta tarefa

| Grupo | Critério | Resultado |
|---|---|---|
| Repositório | Estado inicial inspecionado | PASS |
| Repositório | Git inicializado ou validado | PASS (validado; sem novo `init`) |
| Repositório | Histórico preservado | PASS (`e377a73` ancestral da `main`) |
| Repositório | Branch `main` disponível | PASS |
| Repositório | Remote configurado | PASS |
| Repositório | Visibilidade pública verificada | PASS |
| Repositório | Baseline versionada | PASS |
| Repositório | Sem alterações inesperadas no ambiente | PASS (`git status` limpo; artefatos ignorados; log de build movido para fora do repositório) |
| Documentação | Requisitos, arquitetura, ADRs, PRD, specs, planos, contratos preservados | PASS (diff vazio) |
| Documentação | Links relativos relevantes corretos | PASS |
| Documentação | README inicial | PASS |
| Backend | Tecnologia aprovada (ADR-002) | PASS (com DEC-P05-01) |
| Backend | Projeto inicializado; build configurado; wrapper; dependências iniciais | PASS |
| Backend | Organização arquitetural documentada | PASS (conventions.md §5 + `package-info.java`) |
| Backend | Compilação validada; testes mínimos executados | PASS |
| Frontend | Tecnologia aprovada; projeto inicializado | PASS (TS 7: DIV-P05-02) |
| Frontend | Gerenciador definido; lockfile versionado | PASS |
| Frontend | Estrutura inicial disponível | PASS |
| Frontend | Instalação validada; build com sucesso | PASS |
| Convenções | `.gitignore`, `.gitattributes`, `.editorconfig` | PASS |
| Convenções | Convenções de desenvolvimento, commits, branches | PASS |
| Convenções | Template de PR | PASS |
| Convenções | Desenvolvimento paralelo conceitualmente preparado | PASS (git-workflow.md §8) |
| Segurança | Nenhuma credencial real publicada; arquivos revisados | PASS |
| Segurança | Artefatos de build não versionados; temporários tratados; configurações sensíveis protegidas | PASS |
| Escopo | Sem funcionalidade de negócio; sem decisão alterada silenciosamente; sem relatório fictício; nenhuma feature concluída; próximas etapas delimitadas | PASS |
| Entrega | Commits de fundação registrados | PASS |
| Entrega | Baseline publicada na `main` | PASS |
| Entrega | Relatório de fundação, impedimentos e handoff | PASS |

**Resultado: CONCLUÍDO** — baseline técnica disponível. Pendências que não bloqueiam este passo, mas precisam de decisão humana: aceite dos ADRs (DEC-P05-01), TypeScript 7 (DIV-P05-02), proteção da `main` no GitHub.

---

## 14. Handoff para o Passo 06 — Infraestrutura e harness mínimo

> Autossuficiente: leia este bloco, [conventions.md](conventions.md), [git-workflow.md](git-workflow.md), [architecture.md §24](../architecture.md#24-infraestrutura-local), [ADR-012](../adrs/ADR-012-local-infrastructure.md) e [FND plan TASK-FND-009](../features/FND-foundation/plan.md#10-sequência-de-tarefas).

### 14.1 Ponto de partida

| Item | Valor |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca (público) |
| Branch principal / partida | `main`, a partir do commit que contém este relatório (baseline técnica `28e9a8e`) |
| Branch sugerida | `chore/local-harness` |
| Stack | Java 21, Spring Boot 4.1.3, Maven Wrapper 3.3.4 (Maven 3.9.16); React 19.3.1, TypeScript 7.0.2, Vite 8.4.0, npm; PostgreSQL 17 (a adicionar) |
| Wrappers | `backend/mvnw` (Linux/macOS/WSL), `backend/mvnw.cmd` |
| Gerenciador de pacotes | npm com `frontend/package-lock.json` (`npm ci`) |

### 14.2 Estado do código

- **Backend:** `br.com.catraca.CatracaApplication`; módulos `shared`, `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` só com `package-info.java`. Dependências: `webmvc`, `actuator`, `webmvc-test`. `application.yml`: `server.port=${SERVER_PORT:8080}`, Actuator expõe só `health` (`show-details: never`).
- **Frontend:** scaffold Vite `react-ts` limpo; página neutra (`data-testid="bootstrap-page"`); scripts `dev`, `build` (`tsc -b && vite build`), `lint` (oxlint), `preview`. Saída em `frontend/dist/`.
- **Testes existentes:** `CatracaApplicationSmokeTest` (contexto + health). Frontend: build + lint.
- **Comandos de build:** `cd backend && ./mvnw -B clean verify` (gera `target/catraca-backend-0.1.0-SNAPSHOT.jar`); `cd frontend && npm ci && npm run build`.

### 14.3 O que o Passo 06 precisa entregar (ADR-012, architecture.md §24)

| Necessidade | Detalhe |
|---|---|
| Dockerfiles | `backend`: multi-stage `eclipse-temurin:21-jdk` (+ `./mvnw`) → JRE 21; `frontend`: Node LTS → Nginx servindo `dist/` com proxy `/api` → `api:8080` |
| Compose | Serviços `db` (`postgres:17`, sem porta publicada, volume nomeado, `pg_isready`), `api` (sem porta publicada, health `/actuator/health`, `depends_on: db healthy`), `web` (`${CATRACA_HTTP_PORT:-8080}:80`, `depends_on: api healthy`); **sem `container_name`** |
| Persistência | Adicionar `spring-boot-starter-jdbc`, `flyway-core`, `flyway-database-postgresql`, `postgresql` (versões do Boot) **junto** com o banco do Compose; o smoke test atual não pode passar a exigir banco fora do Compose sem ajuste explícito (ex.: perfil de teste) |
| Migrações | Flyway na subida do `api`; pasta `backend/src/main/resources/db/migration/`; nomes `V<faixa>_<seq>__*.sql` (FND `V1_*`). O **esquema** é da TASK-FND-003, não do Passo 06 |
| Seed | Mecanismo idempotente (`ON CONFLICT DO NOTHING` por chave natural) executado na subida e por comando; conteúdo das contas é da F01 |
| Comandos | `package.json` na raiz com `up`, `down`, `down:clean`, `logs`, `seed`, `db:sql` chamando `docker compose -p catraca-<pasta>` |
| Gateway simulado | Sem credenciais reais; tempos oficiais por padrão (`CATRACA_GATEWAY_FAST_RANGE=2s..5s`, `CATRACA_GATEWAY_SLOW_RANGE=30s..40s`); perfil `test` reduz atrasos |
| Isolamento de worktrees | Projeto Compose derivado da pasta; única porta publicada configurável por `.env` local; volumes e rede prefixados; gates (Passo 07) em projeto efêmero sem portas e `tmpfs` |
| Variáveis | Já nomeadas em [`.env.example`](../../.env.example); trocar `[PLANEJADO]` por ativo à medida que forem lidas |

O próximo agente deve garantir:

1. **Subida por um único comando** a partir de um clone limpo (`git clone` → `npm run up`), sem `.env` obrigatório.
2. **Runtimes adicionais só em containers** (o avaliador tem Docker, Git e Node LTS; nada de Java/Maven no host).
3. **Infraestrutura inicializada automaticamente** (banco saudável antes do `api`; migrações na subida).
4. **Seed idempotente** (rodar duas vezes não muda nada).
5. **Encerramento completo** (`npm run down` / `down:clean` sem containers, redes ou volumes remanescentes).
6. **Isolamento entre ambientes paralelos** (dois worktrees sem colisão de nomes, portas, volumes, redes ou dados).
7. **Gateway simulado sem credenciais reais.**

### 14.4 Portas planejadas

| Serviço | Porta | Publicada |
|---|---|---|
| `web` (Nginx) | 80 no container → `${CATRACA_HTTP_PORT:-8080}` no host | Sim (única) |
| `api` (Spring Boot) | 8080 (`SERVER_PORT`) | Não |
| `db` (PostgreSQL) | 5432 | Não |
| Vite dev (fora do Compose) | 5173 | Local |

### 14.5 Convenções e ADRs relevantes

Convenções: [conventions.md](conventions.md) (§7 configuração, §8 dependências, §9 segredos). Branches/commits/PRs: [git-workflow.md](git-workflow.md). ADRs: [ADR-002](../adrs/ADR-002-technology-stack.md), [ADR-003](../adrs/ADR-003-data-persistence.md), [ADR-005](../adrs/ADR-005-async-payments.md), [ADR-011](../adrs/ADR-011-testing-strategy.md), [ADR-012](../adrs/ADR-012-local-infrastructure.md).

### 14.6 Riscos, impedimentos e pendências para o Passo 06

- ADRs ainda `Proposed`; brief ausente (nomes de comandos e portas podem mudar, OPEN-014).
- Proteção da `main` não configurada; o Passo 06 deve entrar por **PR** (`.github/pull_request_template.md`, tipo fundação: sem relatório de avaliação).
- Compatibilidade PostgreSQL 17 × Flyway 12.4.0 × driver 42.7.14 a confirmar no primeiro `up`.
- DIV-P05-01: `AGENTS.md` e `docs/project-state.md` continuam pendentes (Passo 08 / TASK-FND-011); quality gates e CI no Passo 07.
- Não antecipar: esquema de negócio (TASK-FND-003), segurança (TASK-FND-007), gates (Passo 07).
