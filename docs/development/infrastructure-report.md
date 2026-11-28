# Catraca — Relatório de infraestrutura (Passo 06)

| Campo | Valor |
|---|---|
| Etapa | Passo 06 — Infraestrutura local e harness mínimo |
| Data | 2026-11-28 |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch de origem / commit | `main` @ `2ff08ba93a4351a1d964377b3c422efb0401ea7b` (baseline do Passo 05) |
| Branch de trabalho | `chore/local-harness` (publicada no GitHub) |
| Commit de referência da implementação validada | `cb655a0ce2167dac6cbed38c5655c978ef877103` (clone limpo, Linux e isolamento rodaram neste commit) |
| Natureza | Relatório de **implementação e evidências da infraestrutura**. Não é relatório de avaliação independente de feature; nenhuma feature foi implementada ou marcada como concluída |
| Operação | [local-environment.md](local-environment.md) |

> [!WARNING]
> A stack segue os ADRs 001–012, todos ainda `Proposed`, e o brief original continua ausente do repositório (OPEN-P-01; ver [bootstrap-report.md](bootstrap-report.md)). Nomes de comandos e portas seguem ADR-012 e o prompt deste passo; se o brief fixar outros, ajuste antes da W0.

## 1. Resumo executivo

| Item | Resultado |
|---|---|
| Estado inicial | `main` limpa em `2ff08ba`; backend Spring Boot só com `webmvc` + `actuator`; frontend Vite neutro; sem Dockerfile, Compose ou scripts |
| Infraestrutura implementada | Dockerfiles multi-stage (backend e frontend), `.dockerignore`, `docker-compose.yml` (db, api, web), override opcional da porta do banco, PostgreSQL + Flyway + readiness no backend, mecanismo de seed, 7 scripts operacionais, 3 scripts de teste de infraestrutura, atalhos `npm` |
| Serviços | `db` (postgres 17.12), `api` (Spring Boot 4.1.3 / JRE 21), `web` (nginx 1.30.6 sem root + SPA + proxy) |
| Containerização | Build 100% em containers a partir dos arquivos versionados; runtime sem root; imagens fixadas e multi-arquitetura |
| Configuração | Padrões embutidos no Compose e nos scripts (nenhum `.env` necessário); `.env` opcional; validação no `up.sh` |
| Resultado geral | **CONCLUÍDO** no escopo do Passo 06: todas as validações obrigatórias executadas com evidência real e aprovadas (§4). Seed de negócio (F01), gateway (F03) e gates (Passo 07) seguem pendentes por definição |

## 2. Estado inicial e ferramentas

| Item | Encontrado |
|---|---|
| Git | `main`, árvore limpa, último commit `2ff08ba` (merge do relatório do Passo 05) |
| Docker | Client/Server 29.9.2 (Docker Desktop 4.96.3, engine Linux em WSL 2) |
| Docker Compose | v5.6.1 |
| Node.js / npm | 26.13.0 / 11.20.0 (host) |
| Java / Maven / psql no host | ausentes (confirmado) |
| WSL | só a distribuição interna `docker-desktop`; **sem** distribuição de usuário. Scripts rodados no Git Bash e em container Linux |
| GitHub CLI | ausente |
| Recursos Docker de outros projetos | existentes (`desafio-arquitetura-era-ia-1_*`, imagens `helpdesk-*` etc.); **não** foram tocados |

## 3. Topologia implementada

| Serviço | Imagem | Porta interna | Porta externa | Health check | Estado validado |
|---|---|---|---|---|---|
| `db` | `postgres:17.12-alpine` | 5432 | não publicada (opcional `CATRACA_DB_PORT`) | `pg_isready` | healthy |
| `api` | build `backend/Dockerfile` → `eclipse-temurin:21.0.13_9-jre-alpine` (335 MB) | 8080 | não publicada | `GET /actuator/health/readiness` (readinessState + db) | healthy |
| `web` | build `frontend/Dockerfile` → `nginxinc/nginx-unprivileged:1.30.6-alpine` (90 MB) | 8080 | `127.0.0.1:${CATRACA_HTTP_PORT:-8080}` | `GET /index.html` | healthy |

Redes `catraca-<env>_backend` (`internal`) e `catraca-<env>_frontend`; volume `catraca-<env>_db-data`. Diagrama e detalhes: [local-environment.md §3](local-environment.md#3-diagrama-dos-serviços).

## 4. Matriz de validação da infraestrutura

Ambiente de execução: Windows 11 + Docker Desktop (engine Linux). "Git Bash" = scripts rodando no host Windows; "Linux" = container `bash:3.2.57-alpine3.22` com Docker CLI 28.3.3, Compose 2.36.2 e o socket do Docker do host (§5.3).

| ID | Cenário | Procedimento | Resultado esperado | Resultado real | Evidência |
|---|---|---|---|---|---|
| INF-001 | Validação do Compose | `docker compose config --quiet` (dentro de `up.sh` e SMK-01) | saída 0 | **PASS** | SMK-01 em todas as execuções |
| INF-002 | Build containerizado do backend | `compose build` (Maven Wrapper no JDK 21) | jar gerado, imagem criada | **PASS** | build em todas as subidas; sem cache (`CATRACA_BUILD_NO_CACHE=1`) no Linux; `./mvnw verify` em container: 6 testes, 0 falhas |
| INF-003 | Build containerizado do frontend | `npm ci` + `npm run build` no Node 24 → Nginx | imagem criada | **PASS** | idem |
| INF-004 | Inicialização do banco | health `pg_isready`; `pg_isready` pelo `up.sh` | healthy / accepting connections | **PASS** | SMK-04: `127.0.0.1:5432 - accepting connections` |
| INF-005 | Comunicação backend ↔ banco | readiness inclui `db`; `pg_stat_activity` | conexões JDBC do api presentes | **PASS** | SMK-05: 10 conexões `PostgreSQL JDBC Driver`; log `Database: jdbc:postgresql://db:5432/catraca (PostgreSQL 17.12)` |
| INF-006 | Disponibilidade do backend | `GET /actuator/health/readiness` via proxy | 200 `{"status":"UP"}` | **PASS** | SMK-10/11; proxy `/api/__infra_probe` → 404 JSON do Spring (SMK-09) |
| INF-007 | Disponibilidade do frontend | `GET /` e rota SPA | 200 com `id="root"` | **PASS** | SMK-07/08 |
| INF-008 | Inicialização por comando único | `./scripts/up.sh` sem `.env` | `READY`, saída 0 | **PASS** | primeira subida (cache frio de JVM/npm) 92 s; clone limpo 24 s; Linux sem cache 67 s |
| INF-009 | Encerramento por comando único | `./scripts/down.sh` | saída 0 | **PASS** | LC-06, LC-12, ISO-09, ISO-11, clone limpo |
| INF-010 | Sem containers após encerramento | `docker ps -aq --filter label=com.docker.compose.project=<proj>` | 0 | **PASS** | LC-06: `containers=0 redes=0`; ISO-12 |
| INF-011 | Portas indisponíveis após encerramento | conexão TCP / `curl` na porta | recusada | **PASS** | LC-06 (porta 18080 livre); clone limpo: `GET http://127.0.0.1:8080/` → `000` |
| INF-012 | Reinicialização do ambiente | `up` → `down` → `up` | READY de novo | **PASS** | LC-08/09 |
| INF-013 | Preservação dos volumes | marcador `COMMENT ON DATABASE` antes do `down`, lido após o novo `up` | marcador presente, 1 volume | **PASS** | LC-08: `marcador='lifecycle-1795902812-4544' containers=3 redes=2 volumes=1` |
| INF-014 | Execução repetida dos comandos | `up` com ambiente ativo; `down` com ambiente parado; `seed` 2× | sem duplicação, saída 0 | **PASS** | LC-05: mesmos IDs de container antes/depois; LC-07; LC-11 |
| INF-015 | Isolamento entre ambientes | `isolation.sh` com dois clones (`wt-f04-partner-api`, `wt-f05-check-in`) | nomes, redes, volumes e dados distintos | **PASS** | ISO-01..08 (§6) |
| INF-016 | Encerramento independente | `down` de A com B ativo | B continua pronto e com seus dados | **PASS** | ISO-09/10 |
| INF-017 | Inicialização a partir de clone limpo | `git clone` do GitHub em pasta nova → `./scripts/up.sh` → status/smoke/seed/logs → `down.sh` | READY, sem resíduos | **PASS** | §5.2 (Git Bash) e §5.3 (Linux, Bash 3.2, sem cache) |
| INF-018 | Sem runtimes adicionais no host | `command -v java mvn psql` | ausentes | **PASS** | §5.2: `java no host: ausente; mvn: ausente; psql: ausente`; no Linux também sem Node |
| INF-019 | Sem credenciais externas | subida sem `.env`, sem chaves | READY | **PASS** | §5.2; nenhum segredo lido além da senha local padrão |
| INF-020 | Infraestrutura de migrações | Flyway na subida; `flyway_schema_history` | criada, 0 falhas | **PASS** (configuração) | log `Successfully validated 0 migrations`, `Creating Schema History table`; SMK-06. **Execução de migration real: NOT_RUN** (não existe migration; TASK-FND-003) |
| INF-021 | Preparação do mecanismo de seed | perfil `seed` na subida + `seed.sh` 2× | executa e registra resultado | **PASS** (mecanismo) | `catraca.seed status=NO_CONTRIBUTORS`; LC-11; `SeedRunnerTest` (3 testes). **Seed de negócio e idempotência com dados: NOT_RUN** (F01) |
| INF-022 | Modo simulado por padrão | env no container; validação do `up.sh` | `simulated`, perfis `default,seed` | **PASS** (configuração) | SMK-17; `CATRACA_PAYMENTS_GATEWAY_MODE=real` rejeitado (cenário D). **Comportamento do gateway: NOT_RUN** (F03) |
| INF-023 | Tratamento de falhas de inicialização | cenários A–G (§7) | erro claro, saída ≠ 0, sem efeitos colaterais | **PASS** (A, B, C, D, E, F, G executados) | §7 |
| INF-024 | Documentação operacional | README, local-environment.md, este relatório | presentes e coerentes com o código | **PASS** | arquivos versionados no PR |

Testes complementares executados:

| Verificação | Resultado |
|---|---|
| `./tests/infrastructure/smoke.sh` (18 verificações: serviços, health, banco, api↔db, Flyway, SPA, proxy, readiness/liveness, Actuator restrito, portas, usuários não root, rede do banco, seed, gateway, senha fora dos logs) | 18/18 PASS em 4 ambientes (dev, lifecycle, clone limpo, Linux) |
| `./tests/infrastructure/lifecycle.sh --reset` | 13/13 PASS |
| `./tests/infrastructure/isolation.sh … --reset` | 13/13 PASS |
| `./mvnw -B -ntp clean verify` em `eclipse-temurin:21-jdk` | BUILD SUCCESS, 6 testes (3 smoke + 3 `SeedRunnerTest`), 0 falhas |
| `bash -n` em todos os scripts | OK |
| Proteção de dono (mesmo `CATRACA_ENV` em dois diretórios) | `up`/`down`/`reset` recusados com saída 1; ambiente do dono continuou com readiness 200 |

## 5. Evidências

### 5.1 Primeira subida (diretório de desenvolvimento)

```text
Environment:  desafio-catraca (projeto catraca-desafio-catraca)
Frontend:     http://127.0.0.1:8080/  — READY (HTTP 200, SPA servida)
Backend/API:  http://127.0.0.1:8080/api  — READY (readiness 200 via proxy)
Database:     READY (accepting connections) (rede interna, porta não publicada)
Migrations:   OK — Flyway executado; 0 migrations (esquema de negócio pendente: TASK-FND-003)
Seed:         NO_CONTRIBUTORS — mecanismo executado; sem dados de negócio (contas da seed: F01)
Gateway:      simulated (tempos oficiais; perfis: default,seed)
Tempo:        92s
Environment status: READY
```

Ordem observada nos logs do `api`: Hikari conecta → Flyway (`Database: … PostgreSQL 17.12`, `Creating Schema History table`) → Tomcat → `Started CatracaApplication` → `catraca.seed status=NO_CONTRIBUTORS` → readiness.

### 5.2 Clone limpo — host Windows (Git Bash)

| Item | Valor |
|---|---|
| Origem | `git clone --branch chore/local-harness https://github.com/igorblopes/desafio-catraca.git clean-clone` (pasta nova no diretório temporário da sessão) |
| Commit | `d716a943131636a5bf7c4adb911b22163782d824` |
| Antes da subida | `git status --porcelain --ignored` vazio; `.env`, `backend/target`, `frontend/node_modules`, `frontend/dist` ausentes; `java`, `mvn`, `psql` ausentes |
| Comando | `./scripts/up.sh` (sem variáveis) → saída 0 em 24 s, `READY` na porta 8080 |
| Diagnóstico | `status.sh` saída 0; `smoke.sh` 18/18; `seed.sh` 2× `NO_CONTRIBUTORS`; `logs.sh db`; `npm run status` saída 0 |
| Encerramento | `down.sh` saída 0; containers 0, redes 0; `GET :8080` → `000`; `git status` do clone vazio após o ciclo |
| Limitação | O daemon tinha cache de camadas e imagens base de execuções anteriores (não é máquina nova) |

### 5.3 Clone limpo — Linux com Bash 3.2 e build sem cache

| Item | Valor |
|---|---|
| Executor | container `bash:3.2.57-alpine3.22` (`uname: Linux x86_64`, `BASH_VERSION=3.2.57(1)-release`, mesma versão de Bash do macOS), Docker CLI 28.3.3, Compose 2.36.2, socket do Docker do host montado **só no container de validação** |
| Origem | `git clone` do GitHub dentro do container (sistema de arquivos Linux), commit `cb655a0` |
| Modos | `100755` em `scripts/up.sh` e `backend/mvnw`; shebang `#!/usr/bin/env bash` resolve para o Bash 3.2 |
| Comando | `CATRACA_BUILD_NO_CACHE=1 ./scripts/up.sh` com `CATRACA_HTTP_PORT=18090`, `CATRACA_HTTP_BIND=0.0.0.0`, `CATRACA_PROBE_HOST=host.docker.internal` (necessários só porque os scripts rodavam dentro de um container) |
| Resultado | saída 0 em 67 s, `READY`; `status.sh` 0; `smoke.sh` 18/18; `seed.sh` 0; `down.sh` 0 (0 containers, 0 redes); `down.sh` repetido 0; `reset.sh --yes` 0 |
| Limitação | `--no-cache` não descarta os *cache mounts* do Maven/npm nem as imagens base já baixadas (6 etapas marcadas `CACHED` no log do BuildKit); não é um macOS real |

### 5.4 Ciclo de vida (`CATRACA_ENV=inf-lifecycle`, porta 18080)

```text
LC-01 primeira subida                                   PASS
LC-02 status.sh com o ambiente ativo                    PASS
LC-03 smoke tests (18/18)                               PASS
LC-04 gravar marcador de persistência                   PASS  marcador gravado: lifecycle-1795902812-4544
LC-05 up.sh com o ambiente ativo                        PASS  containers antes = depois: 0d3a5a498dd4 b3978ca0d439 bcd88ff9777c
LC-06 primeiro encerramento                             PASS  containers=0 redes=0 volumes=1 porta=18080 (fechada)
LC-07 down.sh com o ambiente encerrado                  PASS
LC-08 segunda subida reaproveita o volume               PASS  marcador='lifecycle-1795902812-4544' containers=3 redes=2 volumes=1
LC-09 status.sh após a segunda subida                   PASS
LC-10 migrações previsíveis                             PASS  0 migrations, 0 falhas
LC-11 seed 2× sem alterar dados                         PASS  flyway_schema_history=0 antes/depois (sem tabelas de negócio)
LC-12 encerramento final                                PASS
LC-13 reset.sh --yes remove o volume                    PASS
Resultado do ciclo de vida: 13 PASS, 0 FAIL
```

## 6. Evidências de isolamento

| Item | Ambiente A | Ambiente B |
|---|---|---|
| Diretório (clone do GitHub @ `cb655a0`) | `…/scratchpad/wt-f04-partner-api` | `…/scratchpad/wt-f05-check-in` |
| Identificador / projeto | `iso-f04` / `catraca-iso-f04` | `iso-f05` / `catraca-iso-f05` |
| Porta | 18101 | 18102 |
| Containers | `catraca-iso-f04-{api,db,web}-1` | `catraca-iso-f05-{api,db,web}-1` |
| Redes | `catraca-iso-f04_backend`, `catraca-iso-f04_frontend` | `catraca-iso-f05_backend`, `catraca-iso-f05_frontend` |
| Volume | `catraca-iso-f04_db-data` | `catraca-iso-f05_db-data` |
| Dados (marcador no banco) | `marker-A-8340` | `marker-B-8340` |

```text
ISO-01 subir A ................................ PASS
ISO-02 A disponível ........................... PASS  readiness 200
ISO-03 subir B com A ativo .................... PASS
ISO-04 A e B ao mesmo tempo ................... PASS  A -> 200, B -> 200
ISO-05 containers distintos ................... PASS
ISO-06 redes distintas ........................ PASS  api de A só nas redes de A
ISO-07 volumes distintos ...................... PASS
ISO-08 dados separados ........................ PASS
ISO-09 encerrar A ............................. PASS  0 containers de A, porta 18101 livre
ISO-10 B continua disponível e com seus dados . PASS  readiness 200, marcador B intacto
ISO-11 encerrar B ............................. PASS
ISO-12 nada ativo dos dois .................... PASS
ISO-13 remover volumes de validação ........... PASS
Resultado do isolamento: 13 PASS, 0 FAIL
```

Também verificado: os mesmos dois clones **sem** `CATRACA_ENV` (identificador = nome da pasta) subiram juntos como `catraca-wt-f04-partner-api` (porta 18121) e `catraca-wt-f05-check-in` (porta 18122). E um segundo diretório usando o identificador de outro foi recusado em `up`, `down` e `reset` ("pertence a outro diretório … Nada foi alterado"), com o ambiente do dono intacto.

Isto comprova o isolamento da **infraestrutura**; a execução paralela das features exigida pelo desafio ocorre nos Passos 12–15.

## 7. Cenários de falha

| Cenário | Procedimento | Resultado | Situação |
|---|---|---|---|
| A — Porta ocupada | listener Node em 127.0.0.1:18300; `CATRACA_HTTP_PORT=18300 up.sh` | `ERRO A porta 18300 já está em uso por outro processo. Nada foi encerrado.` saída 1; processo dono da porta vivo; 0 containers criados | **Executado — PASS** |
| B1 — Banco cai com o ambiente no ar | `docker compose stop db` | readiness `503 {"status":"DOWN"}`; `status.sh`: `db: exited`, `NOT READY`, saída 1 | **Executado — PASS** |
| B2 — Banco inacessível na subida (senha diferente da do volume) | `POSTGRES_PASSWORD=senha-errada up.sh` sobre volume existente | Flyway: `password authentication failed`; `api` encerra; `up.sh` mostra estado e logs; saída 1 em 47 s | **Executado — PASS** |
| C — Falha de build | arquivo Java inválido num clone descartável | `COMPILATION ERROR … Quebrado.java:[2,26]`, `Falha no build das imagens`; saída 1; 0 containers | **Executado — PASS** |
| D — Configuração inválida | `CATRACA_HTTP_PORT=abc CATRACA_PAYMENTS_GATEWAY_MODE=real`; `CATRACA_ENV="Nome Invalido"` | todos os erros listados, `Configuração inválida (2 erro(s))`; identificador inválido rejeitado; saída 1; Docker não tocado | **Executado — PASS** |
| E — Subida interrompida | `SIGTERM` no `up.sh` durante a espera | saída 130 e orientação; `down.sh` removeu os 3 containers e as 2 redes | **Executado — PASS** (após correção: a 1ª execução mostrou que o cliente do Compose seguia rodando; corrigido com `trap`) |
| F — Encerramento repetido | `down.sh` sem containers | mensagem "já está encerrado", saída 0, outros ambientes intactos | **Executado — PASS** (LC-07, Linux) |
| G — Timeout | `CATRACA_WAIT_TIMEOUT=8` | `Tempo esgotado … em 8s`, estado `api: starting`, `web: starting` com logs; saída 1 | **Executado — PASS** (após correção: a 1ª execução com `--wait-timeout 5` do Compose terminou `READY` em 19 s, ou seja, o limite não era respeitado; ver DEC-P06-06) |
| Migration inválida | — | Comportamento do Flyway (exceção encerra o `api`); sem migration para provocar | **Análise documental** (NOT_RUN) |
| Falha de seed | `SeedRunnerTest.failureStopsTheSeedAndNamesTheContributor` | exceção nomeia a contribuição e interrompe | **Teste unitário — PASS**; no ambiente: NOT_RUN (sem contribuições) |

## 8. Comandos disponíveis

| Comando | Finalidade | Resultado da validação |
|---|---|---|
| `./scripts/up.sh` / `npm run up` | Subida única com espera e verificação | PASS (dev, clone limpo, Linux, lifecycle, isolamento) |
| `./scripts/down.sh` / `npm run down` | Encerramento do ambiente, preservando dados | PASS |
| `./scripts/status.sh` / `npm run status` | Diagnóstico com código de saída | PASS (0 pronto, 1 parado/degradado) |
| `./scripts/logs.sh` / `npm run logs` | Logs por serviço | PASS |
| `./scripts/seed.sh` / `npm run seed` | Reexecutar a seed | PASS (`NO_CONTRIBUTORS`) |
| `./scripts/reset.sh --yes` / `npm run down:clean` | Apagar dados de um ambiente | PASS (sem `--yes`: saída 2, nada apagado) |
| `./scripts/db-sql.sh` / `npm run db:sql` | SQL no container do banco | PASS |
| `tests/infrastructure/{smoke,lifecycle,isolation}.sh` | Testes operacionais | PASS |

## 9. Artefatos produzidos

| Tipo | Arquivos |
|---|---|
| Criados — containers | `backend/Dockerfile`, `backend/.dockerignore`, `frontend/Dockerfile`, `frontend/.dockerignore`, `frontend/nginx.conf` |
| Criados — orquestração | `docker-compose.yml`, `docker-compose.db-port.yml`, `package.json` (raiz, sem dependências) |
| Criados — scripts | `scripts/{up,down,status,logs,seed,reset,db-sql}.sh`, `scripts/lib/common.sh` |
| Criados — backend | `application-test.yml`, `db/migration/README.md`, `shared/seed/{SeedContributor,SeedRunner,package-info}.java` |
| Criados — testes | `tests/infrastructure/{smoke,lifecycle,isolation}.sh`, `SeedRunnerTest.java` |
| Criados — documentação | `docs/development/local-environment.md`, este relatório |
| Alterados | `backend/pom.xml` (+ jdbc, flyway, flyway-database-postgresql, postgresql), `application.yml` (datasource, Flyway, probes, `catraca.*`), `CatracaApplicationSmokeTest.java` (roda sem banco; +liveness, +Actuator restrito), `.env.example`, `README.md` |
| Preservados | Todos os documentos dos Passos 01–05 (`git diff 2ff08ba -- docs ':!docs/development/local-environment.md' ':!docs/development/infrastructure-report.md'` vazio) |

## 10. Decisões e divergências

### Decisões complementares

| ID | Decisão | Justificativa |
|---|---|---|
| DEC-P06-01 | Imagens: Temurin 21.0.13 (JDK noble / JRE alpine), node 24.22.3-bookworm-slim, nginx-unprivileged 1.30.6-alpine, postgres 17.12-alpine | Versões fixas, oficiais/mantidas pelo fornecedor, amd64+arm64; Node 24 = mesma linha validada no Passo 05 |
| DEC-P06-02 | Testes não rodam no build da imagem (`-DskipTests`) | Imagem só precisa do artefato; testes são dos gates (Passo 07); build mais rápido |
| DEC-P06-03 | Smoke test do Maven exclui DataSource/Flyway e não valida o grupo de readiness | Mantém `./mvnw verify` sem banco; testes com banco real vêm com o `db-test` (Passo 07) |
| DEC-P06-04 | Readiness = `readinessState` + `db`; Hikari `connection-timeout` 5 s | Ambiente só fica pronto após Flyway e seed e com banco acessível; falha rápida |
| DEC-P06-05 | Porta publicada em `127.0.0.1` por padrão (`CATRACA_HTTP_BIND`) e rede `backend` interna | Menor exposição; banco inalcançável fora do `api` |
| DEC-P06-06 | `up.sh` separa build e subida e aplica limite próprio (`CATRACA_WAIT_TIMEOUT`, padrão 300 s) | Verificado que `--wait-timeout` do Compose 5.6.1 não limita a espera de `depends_on: service_healthy` |
| DEC-P06-07 | Identificador `CATRACA_ENV` (padrão: pasta) + rótulo `br.com.catraca.root` (checksum do caminho) | Estável entre mudanças de branch; impede que um diretório derrube o ambiente de outro; checksum evita a conversão de caminhos do Git Bash |
| DEC-P06-08 | Sem `restart` automático nos serviços | Falhas aparecem na hora para o `up.sh` em vez de reinícios em laço |
| DEC-P06-09 | Logs dos containers com rotação (`json-file`, 10 MB × 3) | Evita crescimento ilimitado em ambientes de longa duração dos agentes |
| DEC-P06-10 | `seed.sh` roda a seed num container temporário do `api` sem servidor web | Reusa o mesmo código e a mesma ordem (Flyway → seed) sem reiniciar o ambiente |
| DEC-P06-11 | Marcador de persistência/isolamento via `COMMENT ON DATABASE` | Prova dados por ambiente sem criar tabela nem entidade de negócio; removido ao final |
| DEC-P06-12 | `CATRACA_PROBE_HOST` (padrão `127.0.0.1`) | Permite rodar os scripts dentro de um container (validação Linux) sem mudar o comportamento padrão |

### Divergências

| ID | Divergência | Artefatos | Impacto | Resolução adotada |
|---|---|---|---|---|
| DIV-P06-01 | Prompt pede `./scripts/*.sh`; ADR-012 e o plano da FND pedem `npm run up/down/...` | prompt P06, ADR-012, FND plan | Nomes de comando | Ambos: scripts são a implementação; `package.json` da raiz expõe os mesmos nomes do ADR (`up`, `down`, `down:clean`, `seed`, `logs`, `db:sql`) |
| DIV-P06-02 | architecture.md §24 indica Nginx na porta 80 do container | architecture.md §24 | Nenhum para o usuário | Porta interna 8080 (imagem sem root); porta publicada inalterada |
| DIV-P06-03 | Prompt sugere `compose.yaml`; conventions.md §3 e FND usam `docker-compose.yml` | prompt, conventions | Nome de arquivo | `docker-compose.yml` (convenção do projeto) |
| DIV-P06-04 | Exemplo do prompt usa portas separadas para frontend e API | prompt §8.19, ADR-012 | Endereço da API | Mantida a porta única do ADR-012; API em `http://localhost:<porta>/api` (same-origin) |
| DIV-P06-05 | architecture.md §24 lista `CATRACA_GATEWAY_*_RANGE` como variáveis do ambiente | architecture §24, prompt §8.12 | Risco de atrasos reduzidos por engano | O Compose não repassa essas variáveis; atrasos reduzidos só no perfil `test`; `up.sh` avisa se forem definidas |
| DIV-P06-06 | `SeedContributor`/execução da seed são da TASK-FND-008 | FND plan, prompt §8.11 | Antecipação parcial | Entregue só o mecanismo vazio pedido pelo prompt; a FND revisa e mantém (não reimplementar) |
| DIV-P06-07 | architecture.md §23 prevê logs JSON estruturados | architecture §23 | Observabilidade | Mantido o formato texto do Spring; JSON + `requestId` ficam para a FND |
| DIV-P06-08 | Perfil `test` com `db-test`, `backend-tests`, `e2e` (architecture §24) | architecture §24 | Gates | Não criado: Passo 07 |

Nenhum documento anterior foi alterado; as divergências ficam registradas aqui para a revisão humana.

## 11. Segurança

| Verificação | Resultado |
|---|---|
| Credenciais reais | Nenhuma. Só `catraca-dev-only` (senha local documentada) |
| Segredos nas imagens / contextos de build | `.dockerignore` exclui `.env*`, chaves e artefatos; nenhum `ARG`/`ENV` com segredo; senha só em runtime via Compose |
| `.env` versionado | Não (`.gitignore`); `git ls-files` sem `.env` |
| Usuários | `api` uid 10001, `web` uid 101 (SMK-14) |
| Privilégios | Nenhum `privileged`, `cap_add` ou socket do Docker em containers do produto |
| Exposição | Só `web` publicado, em 127.0.0.1; `db` em rede interna; Actuator só `health` sem detalhes (SMK-12/13/15) |
| Logs | Senha do banco ausente dos logs (SMK-18) |
| Comandos destrutivos globais | Nenhum; todas as remoções filtram pelo projeto `catraca-<env>` |

## 12. Versionamento

| Hash | Mensagem |
|---|---|
| `569c244` | build(backend): configure PostgreSQL, Flyway and readiness probes |
| `e8e52c5` | build(backend): add idempotent seed mechanism without business data |
| `2837f44` | build: containerize backend application |
| `38d698b` | build: containerize frontend application |
| `e15afb8` | chore: configure local docker compose environment |
| `f84de4d` | chore: implement environment lifecycle scripts |
| `b50c41c` | test: add infrastructure smoke, lifecycle and isolation checks |
| `f468c47` | fix: enforce readiness timeout and report stopped services in harness |
| `3aaadcf` | fix: stop compose client when up.sh is interrupted |
| `d716a94` | chore: allow rebuilding images without layer cache |
| `cb655a0` | chore: quiet application logs in seed command output |

A documentação (README, `local-environment.md`, este relatório) entra num commit `docs` seguinte, sem mudança de código. Integração prevista: PR `chore/local-harness` → `main` com merge commit ([git-workflow.md](git-workflow.md)). O estado do PR é informado na mensagem de entrega.

## 13. Critérios de aceite desta tarefa

| Grupo | Critério | Resultado |
|---|---|---|
| Containerização | Dockerfiles funcionais (backend, frontend); build a partir dos versionados; contextos revisados; versões compatíveis com ADR-002; runtimes só em containers | PASS |
| Compose | Arquivo válido; serviços; dependências; redes; volumes; portas configuráveis; sem dependências externas desnecessárias | PASS |
| Persistência | Banco operacional; backend acessa o banco; dados persistem; Flyway configurado; convenções documentadas; nenhuma migration de negócio | PASS |
| Seed | Mecanismo preparado; ordem definida; idempotência documentada; seed de usuários atribuída à F01; nenhum resultado de negócio declarado | PASS |
| Gateway | Modo simulado padrão; sem credenciais; padrão × teste separados; intervalos oficiais preservados; implementação na F03 | PASS |
| Harness | Subida e encerramento únicos; sem preparação manual; espera real; códigos de saída; containers removidos; portas fechadas; outros ambientes intactos; repetível; dados não apagados implicitamente | PASS |
| Health checks e observabilidade | Health checks reais; dependências indisponíveis detectadas (B1/B2); status e logs; nada sensível exposto; diagnóstico documentado | PASS |
| Desenvolvimento paralelo | Estratégia de identificação; portas, redes e volumes isolados; dois ambientes simultâneos; encerramento independente; evidências | PASS |
| Reprodutibilidade | Clone limpo; nenhum arquivo privado copiado; sem build manual; subida e encerramento pelos comandos documentados; ciclo de reinicialização | PASS (máquina nova: não simulada, §5) |
| Segurança | Sem credencial real; sem exposição desnecessária; sem comando destrutivo global; contextos revisados; escopo local | PASS |
| Documentação e entrega | README; local-environment.md; matriz com evidências reais; relatório; commits; estado do PR; handoff | PASS |
| Controle de escopo | Nenhuma feature de negócio; nenhum critério alterado; nenhum relatório fictício; nenhuma feature concluída; dependências futuras identificadas | PASS |

**Classificação: CONCLUÍDO** — infraestrutura local e harness operacional disponíveis e validados no escopo do Passo 06. Isso **não** significa produto funcional, seed definitiva, gateway simulado ou gates completos.

---

## 14. Handoff para o Passo 07 — Quality gates e estratégia de testes

> Autossuficiente: leia este bloco, [local-environment.md](local-environment.md), [ADR-011](../adrs/ADR-011-testing-strategy.md), [ADR-012](../adrs/ADR-012-local-infrastructure.md), [architecture/testing-strategy.md](../architecture/testing-strategy.md) e o [plano da FND](../features/FND-foundation/plan.md).

### 14.1 Ponto de partida

| Item | Valor |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch / commit | `main` após o merge do PR `chore/local-harness` (código validado: `cb655a0`) |
| Stack | Java 21, Spring Boot 4.1.3 (JDBC, Flyway 12.4.0, driver PG 42.7.14, Actuator), Maven Wrapper 3.3.4/Maven 3.9.16; React 19.3.1, TS 7.0.2, Vite 8.4.0, npm; PostgreSQL 17.12 |
| Imagens | §3 e [local-environment.md §5](local-environment.md#5-imagens-e-versões) |
| Topologia | `db` + `api` + `web`; redes `backend` (internal) e `frontend`; volume `db-data`; só `web` publicado (`127.0.0.1:${CATRACA_HTTP_PORT:-8080}`) |
| Variáveis | [local-environment.md §9](local-environment.md#9-variáveis-de-ambiente) e [`.env.example`](../../.env.example) |
| Comandos | `up`, `down`, `status`, `logs`, `seed`, `reset --yes`, `db-sql` em `scripts/` (+ `npm run …`) |
| Health | readiness `/actuator/health/readiness` (inclui `db`), liveness, `pg_isready`, `GET /index.html` |
| Migrações | Flyway na subida; `db/migration` vazio; faixas por feature |
| Seed | `SeedRunner` + `SeedContributor`, perfil `seed`; hoje `NO_CONTRIBUTORS` (F01) |
| Gateway | `catraca.payments.gateway.*`: `simulated`, 2s..5s / 30s..40s; perfil `test` = 100ms..300ms / 1s..2s (F03 implementa) |
| Isolamento | `CATRACA_ENV` → projeto `catraca-<env>`; rótulo de dono; porta por ambiente |
| Smoke tests | `tests/infrastructure/smoke.sh` (18), `lifecycle.sh` (13), `isolation.sh` (13) |
| ADRs | 002, 003, 005, 011, 012 (todos `Proposed`) |

### 14.2 Requisitos para os gates

1. **Um comando** (`npm run gates`, já previsto no template de PR) que sai ≠ 0 se qualquer gate falhar.
2. **Nada além de Docker, Git e Node no host**: Maven e Playwright rodam em containers (ex.: serviço `backend-tests` com `./mvnw`, imagem oficial do Playwright).
3. **Banco de testes compatível**: `db-test` com a mesma imagem `postgres:17.12-alpine`, `tmpfs`, sem porta publicada; perfil Spring `test` (já existe `application-test.yml`).
4. **Isolamento**: projeto efêmero `catraca-gates-<CATRACA_ENV>` (reutilize `resolve_environment` de `scripts/lib/common.sh`), sem portas publicadas, terminando com `down -v` só desse projeto; nunca tocar no ambiente interativo do agente.
5. **CI**: o mesmo comando deve rodar num runner Linux (os scripts já rodam em Bash 3.2/5 e Compose 2.36+).
6. **Códigos de saída objetivos** e relatórios em `reports/` (já ignorado pelo Git).
7. **Limpeza garantida** dos recursos de teste, inclusive em falha (`trap`).
8. **Integração futura**: unitários (Maven), integração com `db-test`, E2E (Playwright contra `web`), concorrência (script oficial do contrato F03), arquitetura (ArchUnit), higiene de segredos/logs (G7).

### 14.3 Pontos de atenção

- `CatracaApplicationSmokeTest` exclui DataSource/Flyway para rodar sem banco; os testes de integração devem usar o `db-test`, não remover essa exclusão.
- `docker compose up --wait-timeout` não limita a espera de `depends_on`; use limite próprio (como `up.sh`).
- `docker compose port` devolve `:0` para portas não publicadas.
- No Git Bash, variáveis com caminhos são convertidas ao chamar `docker.exe`; por isso o rótulo de dono é um checksum.
- O `SeedRunner` roda também no `seed.sh`; o gate G6 (clone → up → seed 2× → down) pode usar os scripts diretamente.

### 14.4 Limitações, pendências e riscos

| Tipo | Item |
|---|---|
| Pendência F01 | Contas da seed e prova de idempotência com dados |
| Pendência F03 | Gateway, worker, tempos oficiais e reduzidos comprovados |
| Pendência FND | Esquema base `V1_0NN`; logs JSON com `requestId` |
| Pendência humana | Aceite dos ADRs; brief; proteção da `main` |
| Limitação | Sem macOS real e sem distribuição WSL de usuário na validação; "máquina nova" não simulada |
| Risco | Memória com muitos ambientes simultâneos (cada `api` usa até 75% do limite do container); primeiro build lento sem cache (~1–2 min) |
