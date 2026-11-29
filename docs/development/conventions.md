# Catraca — Convenções de desenvolvimento

| Campo | Valor |
|---|---|
| Versão | 0.1.0 |
| Criado em | Passo 05 (2026-11-28) |
| Base | [architecture.md §10, §21, §25](../architecture.md#10-organização-dos-módulos), ADR-001, ADR-002, ADR-009, ADR-012 (todos `Proposed`) |
| Complementa | [git-workflow.md](git-workflow.md) (branches, commits, PRs) |

> [!NOTE]
> Este documento fixa convenções de **forma** (nomes, pastas, idioma, configuração). As regras de **comportamento** (invariantes, contratos, transições) vivem nas specs e na arquitetura e prevalecem sobre qualquer coisa escrita aqui. As verificações automáticas destas convenções (ArchUnit, lint nos gates, segredos) são do Passo 07 / TASK-FND-010.

## 1. Idioma

| Onde | Idioma | Exemplo |
|---|---|---|
| Código (classes, métodos, variáveis, pacotes, tabelas, colunas, rotas, JSON) | Inglês | `TicketLifecycle.markCheckedIn`, `/api/organizer/events` |
| Valores literais de status definidos pelos requisitos | Literal do requisito | `pending`, `confirmed`, `declined`, `cancelled`, `refunded` |
| Documentação (`docs/`, README, Javadoc, comentários) | Português do Brasil | — |
| Mensagens de commit | Inglês, imperativo, Conventional Commits | `build: bootstrap backend application` |
| Texto exibido ao usuário na interface | Português do Brasil | "Evento cancelado" |

## 2. Nomenclatura

| Elemento | Convenção | Exemplo |
|---|---|---|
| Pacote Java | minúsculas, sem `_`, raiz `br.com.catraca` | `br.com.catraca.partnerapi` |
| Classe / record / interface Java | `PascalCase`, substantivo; sem prefixo `I` | `EventLocks`, `TicketView` |
| Implementação única de interface | sufixo do mecanismo, não `Impl` genérico quando houver nome melhor | `TicketOccupancyQuery` (implementa `OccupancyQuery`) |
| Método Java | `camelCase`, verbo | `cancelAllForEvent` |
| Constante | `UPPER_SNAKE_CASE` | `DEFAULT_LOCK_TIMEOUT` |
| Teste Java | `<Classe>Test` (unitário), `<Classe>IT` (integração), `ArchitectureTest` | `TicketTransitionsTest` |
| Tabela / coluna SQL | `snake_case`, tabela no plural | `payment_jobs.ticket_id` |
| Migration Flyway | `V<faixa>_<seq>__<descricao>.sql` (FND usa `V1_0NN`, F01 `V1_1NN`, F02–F07 `VN_*`) | `V4_001__partner_buyer_fields.sql` |
| Propriedade Spring própria | prefixo `catraca.` em kebab-case | `catraca.gateway.fast-range` |
| Variável de ambiente própria | prefixo `CATRACA_`, `UPPER_SNAKE_CASE` | `CATRACA_HTTP_PORT` |
| Componente React | `PascalCase.tsx` | `TicketStatusBadge.tsx` |
| Hook / utilitário TS | `camelCase.ts`; hooks com prefixo `use` | `useCurrentActor.ts` |
| Pasta de feature no frontend | kebab-case | `src/features/organizer-events` |
| `data-testid` | kebab-case estável, prefixado pela feature | `checkin-code-input` |
| Documento Markdown | kebab-case, exceto os já estabelecidos (`PRD.md`, `README.md`, `ADR-0NN-*.md`) | `git-workflow.md` |

## 3. Estrutura do repositório

```text
/
├── .github/pull_request_template.md
├── backend/            # Spring Boot (Maven Wrapper); código de produção e testes do backend
├── frontend/           # React + TypeScript + Vite (npm)
├── docs/               # requisitos, arquitetura, ADRs, PRD, features, produto, templates, development
├── .editorconfig  .gitattributes  .gitignore  .env.example  README.md
```

**Diretórios futuros** (criados só quando tiverem conteúdo, pela etapa indicada):

| Caminho | Conteúdo | Quem cria |
|---|---|---|
| `docker-compose.yml`, `backend/Dockerfile`, `frontend/Dockerfile`, `frontend/nginx.conf` | Infraestrutura local | Passo 06 / TASK-FND-009 |
| `package.json` (raiz) | Scripts `npm run up/down/down:clean/seed/logs/db:sql` | Passo 06 / TASK-FND-009 |
| `scripts/` | Scripts operacionais (gates, seed, avaliação de concorrência) | Passo 06–07, F04 |
| `tests/e2e/` | Projeto Playwright | Passo 07 |
| `reports/` | Saída **temporária** dos gates (ignorada pelo Git) | Passo 07 |
| `backend/src/main/resources/db/migration/` | Migrations Flyway | TASK-FND-003 |
| `AGENTS.md`, `docs/project-state.md` | Governança dos agentes e estado | Passo 08 / TASK-FND-011 |
| `docs/features/<pasta>/evaluations/` | Relatórios **formais** de avaliação (versionados, imutáveis) | Avaliadores |

Separação: produção (`backend/src/main`, `frontend/src`), testes (`backend/src/test`, `tests/`), infraestrutura (raiz: Compose e Dockerfiles), scripts (`scripts/`), documentação e especificações (`docs/`), contratos (`docs/features/*/contract.md` e pacotes `api`/`spi`), evidências (`docs/features/*/evaluations/evidence/`).

## 4. Backend

- **Build:** sempre pelo wrapper (`./mvnw`), nunca por um Maven global. Versões gerenciadas pelo `spring-boot-starter-parent`; não declare versão de dependência que o Boot já gerencia.
- **Configuração:** `backend/src/main/resources/application.yml`; valores variáveis por ambiente via `${VARIAVEL:padrao}`. Perfis previstos: `default`, `seed`, `test` (architecture.md §24).
- **Testes:** `backend/src/test/java`, espelhando o pacote da classe testada. Testes de arquitetura em `br.com.catraca.architecture`.
- **Sem código especulativo:** nada de interfaces sem consumidor, services vazios, controllers fictícios ou entidades sem comportamento.

## 5. Módulos do backend

Pacote raiz `br.com.catraca` (confirmado no Passo 05). Cada módulo é um pacote filho; hoje só existe o `package-info.java` que marca a fronteira.

| Módulo | Responsabilidade | Feature | Pode depender de | Proibido depender de | Escreve | ADR |
|---|---|---|---|---|---|---|
| `shared` | `Money`, `Clock`, modelo de erro, utilitários de transação | FND | nada | qualquer módulo | — | ADR-001, 009 |
| `identity` | Cadastro, login/logout, papéis, autenticação de parceiro | F01 (interfaces na FND) | `shared` | todos os de negócio | `users`, `partner_credentials` | ADR-008 |
| `events` | Gestão de eventos, vitrine, lock do evento; declara `spi.OccupancyQuery` | F02 (primitivas na FND) | `identity`, `shared` | `tickets`, `payments`, `cancellation`, `checkin`, `dashboard`, `partnerapi` | `events` | ADR-004, 009 |
| `tickets` | Compra (ambos os canais), ciclo de vida, ocupação | F03 (primitivas na FND) | `events`, `identity`, `shared` | `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` | `tickets` (só via `TicketLifecycle`) | ADR-004, 006 |
| `payments` | Gateway simulado, agendamento, worker | F03 | `tickets`, `events`, `shared` | `partnerapi`, `checkin`, `cancellation`, `dashboard` | `payment_jobs` | ADR-005 |
| `partnerapi` | Adaptador HTTP do contrato fixo `/api/partner/*` | F04 | `identity`, `events`, `tickets`, `shared` | persistência de qualquer módulo; `payments` | — | ADR-009 |
| `checkin` | Validação de entrada (precedência R10) | F05 | `events`, `tickets`, `identity`, `shared` | `payments`, `cancellation`, `dashboard` | — (via `TicketLifecycle`) | ADR-006 |
| `cancellation` | Cancelamento de evento e lote de ingressos | F06 | `events`, `tickets`, `identity`, `shared` | `payments`, `checkin`, `dashboard` | — (via `EventCancellation`, `TicketLifecycle`) | ADR-007 |
| `dashboard` | Indicadores (somente leitura) | F07 | `events`, `identity`, `shared` | escrita em qualquer tabela | — | ADR-010 |

Fonte de verdade da tabela: [architecture.md §10](../architecture.md#10-organização-dos-módulos). Em caso de divergência, vale a arquitetura.

**Camadas internas** (criadas só quando houver código para elas):

```text
<modulo>/
├── api/            # único pacote visível a outros módulos (interfaces, records)
│   └── spi/        # portas que o módulo declara para outros implementarem
├── application/    # serviços de aplicação (transações)
├── domain/         # regras puras
├── persistence/    # SQL (JdbcClient) das tabelas do próprio módulo
└── web/            # controllers e DTOs HTTP
```

**Fronteiras:** outro módulo só importa `<modulo>.api` (e `api.spi`). `shared` não acumula código de negócio: só entra o que é técnico e usado por mais de um módulo. A configuração transversal (`SecurityConfig`) fica em `br.com.catraca.config`, fechada na FND por prefixo de rota.

## 6. Frontend

- **Gerenciador de pacotes:** npm, com `package-lock.json` versionado. Não use Yarn nem pnpm. Instale com `npm ci`.
- **Versões:** exatas no `package.json` (sem `^`/`~`); atualizações em commit próprio (`build(deps): ...`).
- **Estrutura alvo** (architecture.md §21; criada pelas features):

```text
frontend/src/
├── main.tsx, App.tsx, index.css
├── shared/{api,ui,routing}/      # FND: cliente HTTP, componentes base, agregador de rotas
└── features/<feature>/           # auth, storefront, tickets, organizer-events, checkin, cancellation, dashboard
```

- Cada feature registra suas rotas no próprio arquivo e adiciona **uma linha** de import no agregador (FND).
- Sem biblioteca de estado global ou de componentes pesada; React Router entra na FND (ADR-002), não antes.
- Lint: `oxlint` (padrão do scaffold do Vite). Formatação automática obrigatória é decisão do Passo 07.

## 7. Configuração e ambiente

- Referência de variáveis: [`.env.example`](../../.env.example). `.env` real nunca é versionado.
- Portas planejadas: `web` em `${CATRACA_HTTP_PORT:-8080}` (única publicada); `api` 8080 só na rede do Compose; `db` sem porta publicada; Vite dev 5173.
- Padrões devem funcionar sem `.env`: o avaliador não configura nada (ADR-012).

## 8. Dependências

- Toda dependência nova precisa de finalidade e referência (ADR, spec ou tarefa) no PR e no commit.
- Sem versões dinâmicas (`LATEST`, `+`, ranges), snapshots de terceiros ou repositórios Maven adicionais.
- Dependência que exige infraestrutura (banco, broker) só entra junto com a infraestrutura que a satisfaz e com testes que a usam.
- Upgrade de versão principal exige análise registrada (não aplicar `npm audit fix --force` às cegas).

## 9. Informações sensíveis

- Proibido versionar: `.env`, chaves privadas, tokens, senhas pessoais, credenciais de produção, dumps de banco.
- Credenciais da seed e chave de parceiro são **simuladas e locais**; documentadas no README quando existirem (F01).
- Nunca logar senha, número de cartão, chave de parceiro, sessão ou CSRF ([security.md §8](../architecture/security.md#8-dados-sensíveis-e-logs)).
- Revise `git diff --cached` antes de todo commit.

## 10. Contratos compartilhados

São contratos compartilhados: pacotes `api`/`spi`, esquema do banco, rotas e formato de erro ([features/README §3.4](../features/README.md#34-rotas)), `SecurityConfig`, agregador de rotas do frontend, mecanismo de seed e comandos `npm run`.

- Durante uma wave, mudança só **aditiva**, registrada no handoff da feature.
- Mudança incompatível exige ADR novo e atualização de todos os consumidores no mesmo PR, fora da wave paralela (architecture.md §25).
- Mudança em spec, plano ou contrato segue [features/README §7](../features/README.md#7-gestão-de-alterações), em commit próprio.
