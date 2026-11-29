# ADR-002 — Stack tecnológica

| Campo | Valor |
|---|---|
| Identificador | ADR-002 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-001](ADR-001-architecture-style.md) |
| Relacionados | [ADR-003](ADR-003-data-persistence.md), [ADR-011](ADR-011-testing-strategy.md), [ADR-012](ADR-012-local-infrastructure.md) |

## Contexto

O texto do Passo 02 propõe Java + Spring Boot, React + TypeScript, PostgreSQL, Flyway, JPA ou JDBC, Spring Security, JUnit, Testcontainers, Playwright, Docker Compose, GitHub Actions e Git Worktrees, **como ponto de partida**. Restrição do ambiente de avaliação (indicada no Passo 02): **Linux ou macOS, Docker, Git e Node.js LTS**; qualquer outro runtime deve rodar em container. A seção *Tecnologias e restrições* do brief **não foi lida** (OPEN-015).

## Problema

Selecionar tecnologias maduras, previsíveis e fáceis para agentes, que rodem inteiramente em containers e deem suporte direto a locks de linha, transações e testes contra o banco real.

## Direcionadores

ASR-001, ASR-004, ASR-012, ASR-013, ASR-014.

## Critérios

Maturidade e documentação; controle explícito de SQL/transações; suporte a concorrência no banco; execução 100% em containers; familiaridade de agentes de IA; custo de setup dentro de 8–12 h.

## Avaliação por componente

| Componente | Escolha | Linha de versão pretendida* | Alternativas | Justificativa | Limitações | Requisitos |
|---|---|---|---|---|---|---|
| Backend | **Java + Spring Boot** | Java 21 LTS (ou 25 LTS); Spring Boot linha estável corrente (4.x; 3.5.x se 4.x trouxer incompatibilidade) | Node/NestJS, Kotlin, Go | Transações declarativas maduras, Spring Security, ecossistema de testes; o desafio sugere essa stack | Startup e imagem maiores; verboso | ASR-001..005 |
| Persistência | **Spring JDBC (`JdbcClient`) com SQL explícito** | a do Spring Boot | Spring Data JPA/Hibernate, jOOQ | SQL visível é essencial para `FOR UPDATE`, `FOR SHARE`, `SKIP LOCKED`, UPDATE condicional com contagem de linhas e agregados com `FILTER`. JPA esconde o momento do flush, incentiva *read-modify-write* (lost update) e complica locks | Mapeamento manual de linhas (pouco código: 5 tabelas) | INV-001, INV-007, INV-010 |
| Banco | **PostgreSQL** | 17.x (18.x se verificada a compatibilidade do Flyway e do driver) | MySQL, SQLite | `FOR SHARE`/`SKIP LOCKED`, `READ COMMITTED` com snapshot por comando, `CHECK`, `FILTER`, `timestamptz` | — | ASR-001, ASR-010 |
| Migrações | **Flyway** | a gerenciada pelo Spring Boot | Liquibase | SQL puro versionado, simples para agentes | Conflito de número de versão em paralelo → convenção de nomes ([architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes)) | RE-009 |
| Autenticação | **Spring Security** (sessão + CSRF; filtro de API Key) | a do Spring Boot | Implementação própria, Keycloak | Padrões seguros prontos (fixação de sessão, CSRF, BCrypt) | Configuração de duas cadeias exige atenção | R13 |
| Assíncrono | **`@Scheduled` + tabela `payment_jobs`** | — | `@Async`, Quartz, RabbitMQ | Ver [ADR-005](ADR-005-async-payments.md) | Polling | ASR-004 |
| Frontend | **React + TypeScript + Vite**, React Router, `fetch` | React 19.x, TS 5.x, Vite estável corrente, React Router estável | Next.js, Angular, Thymeleaf (SSR no backend) | SPA simples, build estático servido por Nginx; sem SSR/servidor Node em produção | Duas bases de código | UI do brief |
| Servidor web | **Nginx** (build estático + proxy `/api`) | estável corrente | Spring servindo o build | Mesma origem (sem CORS); separa build do frontend | Um container a mais | — |
| Testes unitários | **JUnit 5 + AssertJ** | a do Spring Boot | — | Padrão | — | ADR-011 |
| Testes de integração | **Spring Boot Test + PostgreSQL do Compose (`db-test`)** | — | **Testcontainers** | Testcontainers dentro de um container de build exigiria montar o socket do Docker (`/var/run/docker.sock`), frágil entre Linux e macOS. Com o serviço `db-test` o mesmo comando roda local e em CI | Banco de teste compartilhado pela suíte → testes isolados por dados (evento novo por teste). Testcontainers continua opcional para quem roda testes fora de containers | ASR-001, ASR-014 |
| Arquitetura | **ArchUnit** | estável corrente | Spring Modulith | Regras explícitas | Manutenção das regras | ASR-013 |
| E2E | **Playwright (Node)** em container oficial | estável corrente | Cypress, Selenium | Node LTS já existe no avaliador; imagem oficial com navegadores | Imagem grande | E2E |
| Infra local | **Docker Compose** | Compose v2 | Makefile + docker run | Padrão, perfis, projetos isolados | — | RE-009, RE-010 |
| Orquestração de comandos | **Scripts `npm` na raiz** chamando `docker compose` | Node LTS | Makefile, shell | Node LTS é garantido no avaliador; `make` não é | — | RE-010 |
| CI | **GitHub Actions** executando os mesmos comandos | — | — | Paridade local/CI | — | RE-015 |
| Paralelismo | **Git worktrees** + projetos Compose isolados | — | clones múltiplos | Ver [ADR-012](ADR-012-local-infrastructure.md) | — | RE-013 |

\* **Versões não verificadas nesta sessão** (sem pesquisa externa). A confirmação das versões atuais e da compatibilidade (Spring Boot × Java × Flyway × driver PostgreSQL × Playwright × Node LTS) é **pendência obrigatória da inicialização do projeto**, registrada como PEND-STACK-01.

## Decisão

Manter a proposta do desafio com três ajustes: **(1)** JDBC explícito em vez de JPA; **(2)** banco de teste do Compose em vez de Testcontainers nos gates; **(3)** Nginx servindo o SPA e fazendo proxy da API, com scripts `npm` como interface de comandos.

## Consequências positivas

SQL de concorrência legível e revisável; nenhuma ferramenta além de Docker/Git/Node no host; mesma origem elimina CORS.

## Consequências negativas

Mais SQL manual; sem *dirty checking*; dois artefatos de build.

## Riscos

Incompatibilidade de versões na inicialização (PEND-STACK-01); imagem do Playwright pesada no primeiro `gates`.

## Estratégia de validação

Gate G6 em máquina limpa; build do CI; *smoke test* de compatibilidade na inicialização.

## Referências

- Spring Boot Reference — *Data Access / JdbcClient*. https://docs.spring.io/spring-framework/reference/data-access/jdbc/core.html
- Flyway Documentation. https://documentation.red-gate.com/flyway
- Playwright — *Docker*. https://playwright.dev/docs/docker

## Condições para revisar

O brief impor outra stack (OPEN-015); versões incompatíveis; avaliador sem acesso ao registry de imagens.
