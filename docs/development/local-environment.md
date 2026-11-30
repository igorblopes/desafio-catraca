# Catraca — Ambiente local e harness operacional

| Campo | Valor |
|---|---|
| Etapa | Passo 06 — Infraestrutura local e harness mínimo |
| Data | 2026-11-28 |
| Decisões | [ADR-012](../adrs/ADR-012-local-infrastructure.md) (infra local), [ADR-002](../adrs/ADR-002-technology-stack.md) (stack), [ADR-003](../adrs/ADR-003-data-persistence.md) (persistência), [ADR-005](../adrs/ADR-005-async-payments.md) (pagamentos), [ADR-011](../adrs/ADR-011-testing-strategy.md) (testes) — todos `Proposed` |
| Fonte conceitual | [architecture.md §23–§25](../architecture.md#24-infraestrutura-local) |
| Evidências | [infrastructure-report.md](infrastructure-report.md) |

> [!NOTE]
> Este documento basta para subir, operar e investigar o ambiente sem depender de quem o implementou. Tudo o que está aqui foi executado no Passo 06; o que ainda é futuro está marcado como **[F01]**, **[F03]**, **[FND]** ou **[Passo 07]**.

## 1. Objetivo

Subir o Catraca com **um comando** a partir de um clone limpo, usando só Docker, Git e (opcionalmente) Node.js LTS no host; derrubar tudo com **um comando**; permitir que vários agentes rodem ambientes **simultâneos e isolados** em clones/worktrees diferentes; e dar a agentes e avaliadores comandos objetivos (código de saída) para verificar saúde, logs, migrações e seed.

## 2. Visão geral

Três serviços Docker Compose, uma única porta publicada:

- **`web`** — Nginx servindo a SPA React e fazendo proxy *same-origin* de `/api/*` e `/actuator/health*` para o `api`.
- **`api`** — Spring Boot (monólito modular). Na subida roda Flyway e a seed; só então fica *ready*.
- **`db`** — PostgreSQL 17, sem porta publicada, numa rede interna sem saída.

O gateway de pagamento simulado **não** é um container: será um componente interno do `api` (F03, [ADR-005](../adrs/ADR-005-async-payments.md)). Módulos do monólito também não viram containers.

## 3. Diagrama dos serviços

```mermaid
flowchart LR
    classDef host fill:#e8f1fb,stroke:#2f6fb0,color:#0b2540
    classDef web fill:#e6f4ea,stroke:#2e7d32,color:#0d2b12
    classDef api fill:#fff4e0,stroke:#c77700,color:#3d2400
    classDef db fill:#f3e8fb,stroke:#7b3fb0,color:#2a0f40
    classDef vol fill:#f5f5f5,stroke:#757575,color:#212121,stroke-dasharray: 4 3

    B["Navegador / avaliador / agente<br/>http://127.0.0.1:${CATRACA_HTTP_PORT:-8080}"]:::host

    subgraph P["Projeto Compose catraca-&lt;CATRACA_ENV&gt;"]
        direction LR
        subgraph FN["rede frontend"]
            W["web<br/>nginx-unprivileged 1.30.6<br/>:8080"]:::web
        end
        A["api<br/>Spring Boot 4.1.3 / JRE 21<br/>:8080 (não publicada)"]:::api
        subgraph BN["rede backend (internal: true)"]
            D["db<br/>postgres 17.12<br/>:5432 (não publicada)"]:::db
        end
        V[("volume db-data")]:::vol
    end

    B -- "/ (SPA)" --> W
    B -- "/api/*, /actuator/health*" --> W
    W -- "proxy http://api:8080" --> A
    A -- "JDBC jdbc:postgresql://db:5432" --> D
    D --- V
```

O `api` participa das duas redes; o `db` só da `backend`, que é `internal` (sem rota para fora do Docker e inacessível pelo `web`).

## 4. Tecnologias

| Item | Tecnologia | Papel |
|---|---|---|
| Orquestração | Docker Compose v2+ (validado com 5.6.1 e 2.36.2) | Serviços, redes, volume, health checks, ordem de subida |
| Build | BuildKit (Dockerfiles multi-stage) | Compila backend e frontend dentro de containers |
| Banco | PostgreSQL 17 | Persistência ([ADR-003](../adrs/ADR-003-data-persistence.md)) |
| Migrações | Flyway 12.4.0 (gerenciado pelo Spring Boot 4.1.3) | Executado na subida do `api` |
| Backend | Java 21, Spring Boot 4.1.3, Spring JDBC, Actuator | Health/readiness, Flyway, seed |
| Frontend | Node.js 24 (build), Nginx (runtime) | SPA + proxy same-origin |
| Scripts | Bash (compatível com 3.2 do macOS, 5.x do Linux e Git Bash) | `scripts/*.sh` |

## 5. Imagens e versões

Todas fixadas (sem `latest`) e publicadas para `linux/amd64` e `linux/arm64` (verificado com `docker buildx imagetools inspect`).

| Uso | Imagem | Onde |
|---|---|---|
| Build do backend | `eclipse-temurin:21.0.13_9-jdk-noble` | [backend/Dockerfile](../../backend/Dockerfile) |
| Runtime do backend | `eclipse-temurin:21.0.13_9-jre-alpine` (usuário `catraca`, uid 10001) | idem |
| Build do frontend | `node:24.22.3-bookworm-slim` | [frontend/Dockerfile](../../frontend/Dockerfile) |
| Runtime do frontend | `nginxinc/nginx-unprivileged:1.30.6-alpine` (usuário `nginx`, uid 101) | idem |
| Banco | `postgres:17.12-alpine` | [docker-compose.yml](../../docker-compose.yml) |

Imagens construídas: `catraca-<CATRACA_ENV>-api` e `catraca-<CATRACA_ENV>-web` (as camadas são compartilhadas entre ambientes; o disco não é duplicado). O cache do Maven e do npm fica em *cache mounts* do BuildKit (`catraca-m2`, `catraca-npm`), fora das imagens finais.

## 6. Portas

| Serviço | Porta interna | Porta no host | Configuração |
|---|---|---|---|
| `web` | 8080 | `${CATRACA_HTTP_BIND:-127.0.0.1}:${CATRACA_HTTP_PORT:-8080}` | única publicada |
| `api` | 8080 | não publicada | acesso via `web` (`/api`, `/actuator/health*`) |
| `db` | 5432 | não publicada | opcional: `CATRACA_DB_PORT` → `127.0.0.1:<porta>` ([override](../../docker-compose.db-port.yml)) |
| Gates | — | nenhuma | `CATRACA_HTTP_PUBLISH=no` aplica [docker-compose.no-ports.yml](../../docker-compose.no-ports.yml); verificações de dentro do container `web` |
| Vite dev (fora do Compose) | 5173 | local | `cd frontend && npm run dev` (sem proxy para o `api` nesta etapa) |

> [!NOTE]
> O nginx usa a porta **interna 8080** (imagem sem root) em vez da 80 citada em architecture.md §24; a porta publicada e o comportamento não mudam. Registrado como DIV-P06-02 no [relatório](infrastructure-report.md#10-decisões-e-divergências).

## 7. Redes

| Rede (nome real) | Membros | Características |
|---|---|---|
| `catraca-<env>_backend` | `db`, `api` | `internal: true`: sem saída para a internet, invisível ao `web` |
| `catraca-<env>_frontend` | `api`, `web` | rede do proxy; o `web` publica a porta |

Criadas pelo `up.sh`, removidas pelo `down.sh`. Nenhuma rede externa ou compartilhada.

## 8. Volumes

| Volume (nome real) | Conteúdo | Ciclo de vida |
|---|---|---|
| `catraca-<env>_db-data` | Dados do PostgreSQL | **Persistente**: sobrevive a `down.sh`; removido só por `reset.sh --yes` |

Temporário (some no `down.sh`): containers, redes, logs dos containers. Imagens permanecem (cache de build).

## 9. Variáveis de ambiente

Nenhum `.env` é necessário. Precedência: variável exportada no shell > `.env` da raiz (não versionado) > padrão. Referência comentada: [`.env.example`](../../.env.example).

| Variável | Finalidade | Padrão | Obrigatória | Sensível |
|---|---|---|---|---|
| `CATRACA_ENV` | Identificador do ambiente; projeto Compose = `catraca-<valor>` | nome da pasta, normalizado | Não | Não |
| `CATRACA_HTTP_PORT` | Porta publicada do `web` | `8080` | Não | Não |
| `CATRACA_HTTP_BIND` | IP do host onde a porta é publicada | `127.0.0.1` | Não | Não |
| `CATRACA_DB_PORT` | Publica o banco em `127.0.0.1:<porta>` | (vazio = não publica) | Não | Não |
| `CATRACA_WAIT_TIMEOUT` | Limite (s) para os serviços ficarem saudáveis | `300` | Não | Não |
| `CATRACA_BUILD_NO_CACHE` | `1` = build sem cache de camadas | `0` | Não | Não |
| `CATRACA_PROBE_HOST` | Host usado pelos scripts nas verificações HTTP | `127.0.0.1` | Não | Não |
| `CATRACA_LOG_TAIL` | Linhas por serviço em `logs.sh` | `200` | Não | Não |
| `POSTGRES_DB` | Nome do banco | `catraca` | Não | Não |
| `POSTGRES_USER` | Usuário do banco | `catraca` | Não | Não |
| `POSTGRES_PASSWORD` | Senha **local** do banco (ambiente simulado) | `catraca-dev-only` | Não | Sim (local; nunca logada) |
| `SPRING_PROFILES_ACTIVE` | Perfis do Spring | `default,seed` | Não | Não |
| `CATRACA_LOG_LEVEL` | Nível de log de `br.com.catraca` | `INFO` | Não | Não |
| `CATRACA_PAYMENTS_GATEWAY_MODE` | Modo do gateway; só `simulated` é aceito | `simulated` | Não | Não |
| `CATRACA_GATEWAY_FAST_RANGE` / `_SLOW_RANGE` | **[F03]** Tempos do gateway; **não** repassados pela subida padrão | `2s..4s` / `30s..40s` | Não | Não |
| `CATRACA_PAYMENTS_POLL_INTERVAL` | **[F03]** Varredura do worker | `500ms` | Não | Não |
| `CATRACA_SEED_PASSWORD`, `CATRACA_SEED_PARTNER_KEY` | **[F01]** Senha simulada das contas e chave do parceiro de demonstração | — | — | Sim (locais) |
| `SERVER_PORT` | Porta interna do `api` | `8080` | Não | Não |

Variáveis lidas pelo `api` (dentro do container): `SPRING_PROFILES_ACTIVE`, `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` (montadas pelo Compose a partir de `POSTGRES_*`), `CATRACA_ENV`, `CATRACA_LOG_LEVEL`, `CATRACA_PAYMENTS_GATEWAY_MODE`.

**Validação** (`up.sh`, antes de qualquer ação; todos os erros são listados juntos, saída 1): porta numérica 1–65535, `CATRACA_DB_PORT` ≠ `CATRACA_HTTP_PORT`, `CATRACA_HTTP_BIND` IPv4, `CATRACA_WAIT_TIMEOUT` inteiro > 0, `POSTGRES_DB/USER` em `[A-Za-z0-9_]`, `CATRACA_PAYMENTS_GATEWAY_MODE = simulated`, `CATRACA_ENV` em `[a-z0-9][a-z0-9_-]{0,39}`. Avisos: perfil `test` ativo; variáveis de atraso do gateway definidas (ignoradas). Variáveis vazias recebem o padrão (mesma regra `${VAR:-padrão}` do Compose).

## 10. Ordem de inicialização

```mermaid
sequenceDiagram
    autonumber
    participant U as up.sh
    participant C as Docker Compose
    participant D as db
    participant A as api
    participant W as web
    U->>U: valida Docker, .env, variáveis, dono do ambiente, porta livre
    U->>C: docker compose config --quiet
    U->>C: docker compose build (falha = erro de build, nada sobe)
    U->>C: up --no-build --detach --wait (limite CATRACA_WAIT_TIMEOUT)
    C->>D: cria redes, volume e inicia db
    D-->>C: healthy (pg_isready)
    C->>A: inicia api (depends_on db healthy)
    A->>D: Flyway migrate
    A->>A: SeedRunner (perfil seed)
    A-->>C: healthy (/actuator/health/readiness = UP)
    C->>W: inicia web (depends_on api healthy)
    W-->>C: healthy (GET /index.html)
    U->>D: pg_isready + flyway_schema_history
    U->>W: GET / e GET /actuator/health/readiness (via proxy)
    U-->>U: READY (saída 0) ou NOT READY (saída 1)
```

Sem `sleep` arbitrário: a espera é feita pelos health checks (`depends_on: condition: service_healthy` + `--wait`) com limite próprio do script (o `--wait-timeout` do Compose não cobre a espera das dependências; ver DEC-P06-06).

| Falha | Comportamento | Saída |
|---|---|---|
| Configuração inválida | Lista os erros e para antes de tocar no Docker | 1 |
| Porta ocupada | Mensagem com a porta e como trocar; o processo dono da porta não é tocado | 1 |
| Falha de build | Saída do BuildKit + "Falha no build"; nenhum serviço iniciado | 1 |
| Banco indisponível / credencial errada | `api` encerra (Hikari/Flyway); diagnóstico com `docker compose ps` e as 40 últimas linhas de cada serviço não saudável | 1 |
| Migration inválida | Flyway lança exceção → `api` encerra → mesmo diagnóstico | 1 (comportamento do Flyway; sem migration de teste neste passo) |
| Falha de seed | `SeedRunner` lança exceção → `api` encerra → mesmo diagnóstico | 1 (coberto por teste unitário; não provocado no ambiente) |
| Timeout | "Tempo esgotado" + estado e logs dos serviços que não ficaram saudáveis | 1 |
| Interrupção (Ctrl+C/SIGTERM) | Para o cliente do Compose; orienta rodar `down.sh` | 130 |

## 11. Health checks

| Serviço | Tipo | Verificação | Parâmetros |
|---|---|---|---|
| `db` | prontidão | `pg_isready -h 127.0.0.1 -U $POSTGRES_USER -d $POSTGRES_DB` | intervalo 10 s, timeout 3 s, 3 tentativas, `start_period` 30 s (sonda a cada 2 s) |
| `api` | **readiness** | `wget http://127.0.0.1:8080/actuator/health/readiness` (grupo = `readinessState` + `db`) | intervalo 10 s, timeout 5 s, 3 tentativas, `start_period` 120 s (sonda a cada 2 s) |
| `web` | disponibilidade | `wget http://127.0.0.1:8080/index.html` | intervalo 10 s, timeout 5 s, 3 tentativas, `start_period` 20 s |

- **Liveness** (`/actuator/health/liveness`): o processo está vivo. **Readiness** (`/actuator/health/readiness`): a aplicação terminou Flyway e seed **e** o banco responde. Com o banco parado, readiness = `503 {"status":"DOWN"}` e liveness continua 200 (verificado).
- Publicados pelo `web`: `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`. Qualquer outro `/actuator/*` → 404. `show-details: never` (sem versões, hosts ou mensagens de erro).
- Verificação manual: `curl -s http://127.0.0.1:8080/actuator/health/readiness` ou `./scripts/status.sh`.

## 12. Comandos operacionais

Todos aceitam `-h`/`--help`, identificam o ambiente da mesma forma (§17) e devolvem códigos objetivos. Atalhos `npm run …` na raiz chamam os mesmos scripts (só exigem Node; sem dependências npm).

| Comando | npm | Faz | Saída |
|---|---|---|---|
| `./scripts/up.sh` | `npm run up` | Valida, constrói, sobe, espera saúde, verifica e imprime o resumo | 0 = READY |
| `./scripts/down.sh` | `npm run down` | Remove containers e redes **deste** ambiente; preserva o volume; verifica porta livre | 0 (também se já parado) |
| `./scripts/status.sh` | `npm run status` | Containers, health, portas, HTTP, migrações, seed, volumes | 0 = READY, 1 = parado/não saudável |
| `./scripts/logs.sh [-f] [db\|api\|web]` | `npm run logs -- -f api` | Logs com timestamp (`CATRACA_LOG_TAIL`, padrão 200) | 0 |
| `./scripts/seed.sh` | `npm run seed` | Reaplica a seed (container temporário, sem web) | código do processo |
| `./scripts/reset.sh --yes` | `npm run down:clean` | Remove containers, redes **e volume** deste ambiente (sem `--yes`: só mostra e sai 2) | 0 |
| `./scripts/db-sql.sh "<SQL>"` | `npm run db:sql -- "<SQL>"` | `psql` dentro do container `db` | código do psql |
| `./tests/infrastructure/smoke.sh` | `npm run test:infra` | 19 verificações operacionais do ambiente em execução | nº de falhas |
| `./tests/infrastructure/lifecycle.sh [--reset]` | — | Ciclo up → down → up → down com persistência e reexecuções | nº de falhas |
| `./tests/infrastructure/isolation.sh …` | — | Dois ambientes simultâneos em diretórios diferentes | nº de falhas |

No Windows, rode os scripts no **WSL 2** (recomendado pelo desafio) ou no Git Bash.

## 13. Migrações

| Item | Regra |
|---|---|
| Ferramenta | Flyway (`spring-boot-starter-flyway` + `flyway-database-postgresql`) |
| Diretório | [`backend/src/main/resources/db/migration/`](../../backend/src/main/resources/db/migration/README.md) (`classpath:db/migration`) |
| Execução | Automática na subida do `api`, antes da seed e da readiness. `validate-on-migrate=true`, `out-of-order=false` |
| Nome | `V<faixa>_<seq>__<descricao_snake_case>.sql` — FND `V1_0NN`, F01 `V1_1NN`, demais conforme o plano de cada feature ([architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes)) |
| Criar | Adicione o arquivo `.sql` na faixa da sua feature; nunca edite uma migration já integrada à `main` (corrija com nova versão) |
| Validar | `./scripts/up.sh` (falha se a migration falhar) e `./scripts/db-sql.sh "select version, description, success from flyway_schema_history order by installed_rank"` |
| Agentes paralelos | Cada feature usa só a sua faixa, então duas waves não geram a mesma versão. Mudança de esquema compartilhado = aditiva e registrada no PR |
| Conflito | Mesma versão em dois PRs: o segundo renumera antes do merge. Ambiente local com histórico divergente: `./scripts/reset.sh --yes` e subir de novo (dados locais são descartáveis) |

**Situação atual (FND):** a migration `V1_001__base_schema.sql` cria `users`, `events`, `partner_credentials`, `tickets` e `payment_jobs`. Os logs do `api` são JSON (formato logstash) com `requestId` e dados sensíveis mascarados.

**Registro do Passo 06:** configuração comprovada (Flyway conecta, cria `flyway_schema_history`, valida 0 migrations e não registra falhas; aviso esperado "No migrations found"). **Nenhuma** migration existe: o esquema base é da TASK-FND-003. Comportamento com uma migration inválida é do próprio Flyway (encerra o `api`) e ainda não foi exercitado com uma migration real.

## 14. Seed

| Item | Regra |
|---|---|
| Local | `br.com.catraca.shared.seed`: [`SeedContributor`](../../backend/src/main/java/br/com/catraca/shared/seed/SeedContributor.java) (contrato) e [`SeedRunner`](../../backend/src/main/java/br/com/catraca/shared/seed/SeedRunner.java) (executor) |
| Quando roda | Na subida, com o perfil `seed` (padrão), **depois** do Flyway e **antes** da readiness; e por `./scripts/seed.sh` |
| Ordem | Contribuições ordenadas por `@Order`; cada uma em transação própria |
| Falha | Exceção → log `catraca.seed status=FAILED contributor=<nome>` → a aplicação não sobe → `up.sh` sai 1 |
| Reexecução | `./scripts/seed.sh` (idempotente por contrato) |
| Registro | Linha `catraca.seed status=NO_CONTRIBUTORS|OK|FAILED …` no log do `api`, lida por `up.sh`/`status.sh` |

**Contrato para a F01 (e demais contribuições):** `INSERT … ON CONFLICT (<chave natural>) DO NOTHING` (e-mail, nome do parceiro, título+organizador); nada de `UPDATE`, `DELETE` ou `TRUNCATE` sobre dados existentes (eventos e ingressos nunca são tocados); credenciais simuladas vindas de `CATRACA_SEED_*` e nunca logadas; senhas utilizáveis após reexecução porque a linha existente não é sobrescrita.

**Situação no Passo 06:** mecanismo executado, **sem contribuições** (`NO_CONTRIBUTORS`). As contas obrigatórias — Organizador A, Organizador B e Participante — e a chave do parceiro são da **F01** (TASK-F01-007). A idempotência da seed de negócio **não** está comprovada; só foi verificado que rodar a seed 2× não altera nada num banco sem contribuições.

## 15. Gateway simulado

| Final do cartão | Resultado | Intervalo padrão |
|---|---|---|
| 0001 | Aprovado | 2–5 s |
| 0002 | Recusado | 2–5 s |
| 0003 | Aprovado | 30–40 s |
| 0004 | Recusado | 30–40 s |
| Outros | Recusado | 2–5 s |

| Configuração | Onde | Valor |
|---|---|---|
| Modo | `catraca.payments.gateway.mode` ← `CATRACA_PAYMENTS_GATEWAY_MODE` | `simulated` (único aceito; validado pelo `up.sh`) |
| Tempos oficiais | `application.yml`: `fast-range` / `slow-range` | `2s..4s` / `30s..40s` |
| Tempos de teste | `application-test.yml` (perfil `test`) | `100ms..300ms` / `1s..2s` (provisórios; a F03 pode ajustar) |
| Separação | O Compose **não** repassa `CATRACA_GATEWAY_*`; a subida padrão usa `default,seed`; o perfil `test` só deve ser usado pelos gates (Passo 07), e o `up.sh` avisa se ele for ativado | — |
| Credenciais | Nenhuma; não existe modo real | — |

**[F03]** implementa o gateway, o worker e os comportamentos acima. Nada disso está comprovado neste passo.

## 16. Persistência

| Ação | Comando | Dados do banco |
|---|---|---|
| Parar | `./scripts/down.sh` | preservados |
| Subir de novo | `./scripts/up.sh` | reaproveitados (mesmo volume) |
| Reinicialização limpa | `./scripts/reset.sh --yes` e `./scripts/up.sh` | apagados e recriados |
| Remover um ambiente específico | `CATRACA_ENV=<id> ./scripts/reset.sh --yes` (no diretório dono) | apagados só desse ambiente |

## 17. Isolamento de worktrees

- **Identificador único:** `CATRACA_ENV` (padrão = nome da pasta do clone/worktree, minúsculo, `[a-z0-9_-]`, até 40 caracteres). Projeto Compose = `catraca-<CATRACA_ENV>`; containers `catraca-<env>-<serviço>-1`, redes `catraca-<env>_backend|frontend`, volume `catraca-<env>_db-data`. Sem `container_name`.
- **Porta:** cada ambiente interativo precisa de `CATRACA_HTTP_PORT` própria (exporte, ou grave no `.env` da worktree).
- **Mesma identificação em todos os comandos:** `up`, `down`, `status`, `logs`, `seed`, `reset`, `db-sql` calculam o projeto do mesmo jeito. `status.sh` descobre a porta real pelo Docker; `down.sh` só precisa do identificador.
- **Proteção:** cada container recebe o rótulo `br.com.catraca.root` (checksum do caminho do diretório). Se outro diretório tentar `up`/`down`/`seed`/`reset` com o mesmo `CATRACA_ENV`, o script recusa e nada é alterado (verificado).
- **Por que não o nome da branch:** muda com `git switch` e pode colidir; a pasta da worktree é estável.

Dois agentes ao mesmo tempo:

```bash
# worktree da F04
cd ../wt-f04 && CATRACA_ENV=f04 CATRACA_HTTP_PORT=8101 ./scripts/up.sh
# worktree da F05
cd ../wt-f05 && CATRACA_ENV=f05 CATRACA_HTTP_PORT=8102 ./scripts/up.sh
# encerrar só a F04 (a F05 continua no ar)
cd ../wt-f04 && CATRACA_ENV=f04 ./scripts/down.sh
```

Para não repetir variáveis, crie em cada worktree um `.env` (não versionado) com `CATRACA_ENV=f04` e `CATRACA_HTTP_PORT=8101`.

## 18. Diagnóstico de falhas

| Sintoma | Como investigar |
|---|---|
| `up.sh` diz que a porta está em uso | Escolha outra: `CATRACA_HTTP_PORT=8090 ./scripts/up.sh`; veja quem usa: `lsof -i :8080` (macOS/Linux) |
| `NOT READY` / tempo esgotado | O próprio `up.sh` imprime `docker compose ps` e as últimas linhas dos serviços não saudáveis; depois `./scripts/logs.sh api` |
| `api` reinicia/sai com `password authentication failed` | O volume foi criado com outra `POSTGRES_PASSWORD`. Use a senha original ou `./scripts/reset.sh --yes` |
| Readiness 503 | Banco fora do ar: `./scripts/status.sh` (mostra `db: exited/unhealthy`), `./scripts/logs.sh db` |
| Migration falhou | `./scripts/logs.sh api` (exceção do Flyway) e `./scripts/db-sql.sh "select * from flyway_schema_history where not success"` |
| Seed falhou | `./scripts/logs.sh api \| grep catraca.seed` |
| Build falhou | Saída do BuildKit no próprio `up.sh` (ex.: erro de compilação) |
| "pertence a outro diretório" | Dois diretórios com o mesmo `CATRACA_ENV`; defina um identificador próprio |
| Subida interrompida | `./scripts/down.sh` remove o que foi criado |

**Coleta de evidências por agentes:** `./scripts/status.sh` (saída 0/1), `./tests/infrastructure/smoke.sh` (PASS/FAIL por linha), `CATRACA_LOG_TAIL=all ./scripts/logs.sh api > evidencia.log`, `./scripts/db-sql.sh "<consulta>"`. Os logs são texto do Spring Boot (JSON estruturado de architecture.md §23 fica para a FND).

## 19. Restrições de segurança

- Nenhuma credencial real; `POSTGRES_PASSWORD` padrão é local e só existe no ambiente simulado. `.env` nunca é versionado (`.gitignore`) e nunca entra nos contextos de build (`.dockerignore`).
- Containers da aplicação sem root (`api` uid 10001, `web` uid 101); nenhum container privilegiado; socket do Docker não é montado em containers do produto.
- Única porta publicada, em `127.0.0.1` por padrão; banco e `api` não publicados; banco numa rede `internal`.
- Actuator expõe só `health`, sem detalhes. A senha do banco não aparece nos logs (verificado pelo smoke test).
- Nenhum comando global destrutivo (`docker system prune`, `docker rm $(docker ps -aq)` etc.). Todos os comandos filtram pelo projeto `catraca-<env>`.

## 20. Limitações atuais

> [!NOTE]
> **Passo 19 (2026-11-30):** lista do Passo 06. Hoje o esquema de negócio, as contas da seed e o gateway simulado existem, e os logs do `api` são JSON estruturado (`logging.structured.format.console: logstash`). Situação atual: [as-built.md](../architecture/as-built.md).

- Sem esquema de negócio, sem contas da seed, sem gateway: o ambiente sobe uma aplicação vazia (por design deste passo).
- Logs em texto, não JSON estruturado (FND).
- O frontend em `npm run dev` (Vite 5173) não tem proxy para o `api`; desenvolvimento de telas com backend real usa o ambiente do Compose.
- Os scripts foram validados no Windows (Git Bash) e em Linux (container Alpine com Bash 3.2.57 e 5.x indiretamente). **Não** foram executados num macOS real nem numa distribuição WSL de usuário (a máquina não tem uma).
- `--no-cache` não descarta os *cache mounts* do Maven/npm; uma "máquina limpa" de verdade não foi simulada (sem limpeza global do Docker, por regra).
- Perfil `test`, `db-test`, `backend-tests` e `e2e` (architecture.md §24) não existem ainda: são do Passo 07.

## 21. Responsabilidades das próximas etapas

| Etapa | Entrega que depende deste ambiente |
|---|---|
| **Passo 07** | `npm run gates` em projeto efêmero `catraca-gates-<env>` sem portas publicadas, `db-test` com `tmpfs`, perfil `test`, testes de integração/E2E/concorrência/arquitetura, CI |
| **Passo 08** | `AGENTS.md` apontando para estes comandos; estado do projeto |
| **FND** | Esquema base (`V1_0NN`), logs JSON, convenções transversais; registrar a seed na subida pelos módulos |
| **F01** | `IdentitySeedContributor`: Organizador A, Organizador B, Participante, Parceiro Demo; prova de idempotência com dados reais; README com credenciais simuladas |
| **F03** | Gateway simulado e worker lendo `catraca.payments.*`; prova dos tempos oficiais e dos reduzidos no perfil `test` |
