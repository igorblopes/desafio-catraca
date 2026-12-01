# Validação do harness em clone limpo — HARNESS-EVAL-001 (Passo 21)

> Relatório **novo e imutável** da validação operacional do harness do Catraca a partir de um clone real da `main`. Não substitui os relatórios `EVAL-*` das features, a validação integrada [XFV-001](../cross-feature/evaluation-001.md) nem a homologação (Passo 22). Evidências em [evaluation-001/](evaluation-001/). **Este relatório não declara o produto homologado.**

## 1. Identificação da avaliação

| Campo | Informação |
|---|---|
| Identificador | HARNESS-EVAL-001 |
| Projeto / etapa | Catraca / Passo 21 — validação do harness a partir de um clone limpo |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch | `main` |
| **SHA avaliado (produto)** | `43709e3a68844cf9c8715d3ddaaa414c2712e317` (merge do PR #37, `docs/chg-009-parallel-wave-w7`, 2026-12-01T06:51:34-03:00) |
| SHA que registra este relatório | commit seguinte na branch `docs/harness-eval-001` (base `43709e3`); distinto do SHA avaliado (§26) |
| Data | 2026-12-01, 09:52Z – 10:20Z |
| Ferramenta | Claude Code (app desktop, sessão Remote Control na máquina do mantenedor) |
| Modelo | `claude-opus-5-5` (modelo configurado da sessão) |
| Contexto | avaliador independente do harness: sessão nova, sem participação na implementação; nenhum arquivo do clone avaliado foi alterado |
| Ambiente | novo diretório `D:\Projetos\Fullcycle\catraca-p21-eval\` fora do diretório de desenvolvimento, clone real do remoto; ver nível de isolamento (§4) |
| Sistema operacional | Windows 11 Pro 10.0.26300 (build 26300.9974); shell Git Bash (MSYS2, `GNU bash 5.3.15`, `MINGW64_NT-10.0-26300`) |
| Docker | Docker Desktop 4.96.3, Engine 29.9.2 (servidor `linux/amd64`, kernel `6.18.58.1-microsoft-standard-WSL2`), Compose v5.6.1 |
| Git | 2.55.0.windows.2 |
| Node.js | v26.13.0 |

## 2. Resumo executivo

- **Objetivo:** comprovar que uma pessoa ou agente sem conhecimento prévio consegue clonar, subir, testar, encerrar e subir de novo o Catraca só com as instruções do repositório.
- **Ambiente:** Windows 11 + Git Bash + Docker Desktop (backend WSL 2), máquina já usada no desenvolvimento, diretório e clone novos, projeto Compose novo (`catraca-catraca-clean`).
- **Resultado geral:** clone, subida (26 s, `READY`), migrations, seed, web, API, autenticação, gateway simulado nos tempos oficiais, smoke de compra pelos dois canais, encerramento (0 containers, porta sem resposta), segunda subida (24 s), idempotência da seed e preservação dos dados **funcionaram sem nenhuma intervenção manual**. A **primeira execução oficial dos gates falhou** (`./scripts/gates.sh` saída 1: GATE-13 E2E 28/29). A causa foi isolada: uma requisição autenticada à API de parceiros que carrega o cookie de sessão de uma pessoa troca o id da sessão e derruba o login dela; o teste CT-F07-017 faz 30 dessas requisições simultâneas com o contexto do organizador, e o resultado depende da corrida. A segunda execução passou (17/17) e a CI da `main` em `43709e3` passou, o que comprova que o gate **não é determinístico**.
- **Principais impedimentos:** F-H21-01 (gate não determinístico por defeito do produto); validação em Linux/macOS/WSL 2 de usuário não executada (a máquina só tem Windows e nenhuma distribuição WSL de usuário, e instalar uma é proibido nesta etapa).
- **Veredito:** **HARNESS REPROVADO — CORREÇÕES NECESSÁRIAS** (§30).

## 3. Ambiente avaliado

| Componente | Versão | Obrigatório | Situação |
|---|---|---|---|
| Sistema operacional | Windows 11 Pro 10.0.26300, Git Bash | brief: Linux ou macOS; no Windows, WSL | **divergente**: sem distribuição WSL 2 de usuário (`wsl -l -v` lista só `docker-desktop`); usado Git Bash, previsto no AGENTS.md §9 |
| Docker | Engine 29.9.2, Desktop 4.96.3 | sim | atende |
| Docker Compose | v5.6.1 | sim (v2+) | atende |
| Git | 2.55.0.windows.2 (`core.autocrlf=true` global) | sim | atende; `.gitattributes` força LF em `*.sh` e `mvnw` (scripts executaram sem erro de CRLF) |
| Node.js | v26.13.0 | sim (LTS; `engines` `>=24`) | atende |
| Bash | 5.3.15 | sim (README §2) | atende |
| Java, Maven, Gradle, psql, MongoDB, Redis | ausentes no host | não | ausentes; nada foi instalado |
| Python | presente no host (`/c/Users/User/AppData/Local/Python/bin/python`) | não | **não usado**: nenhum script versionado invoca Python (busca em `scripts/`, `tests/infrastructure`, Compose) |

## 4. Nível de isolamento

| Aspecto | Alcançado |
|---|---|
| Máquina | **mesma máquina do desenvolvimento** (não é máquina limpa nem VM) |
| Diretório | novo e vazio: `D:\Projetos\Fullcycle\catraca-p21-eval\` (fora de `D:\Projetos\Fullcycle\desafio-catraca`) |
| Código | `git clone` real do GitHub, não worktree nem cópia |
| Projeto Compose / volume | novos (`catraca-catraca-clean`, volume `catraca-catraca-clean_db-data` inexistente antes; inventário §7) |
| Banco | criado do zero (Flyway sobre esquema vazio, log §12) |
| Variáveis de ambiente | nenhuma `CATRACA_*`, `POSTGRES_*`, `SPRING_*`, `COMPOSE_*`, `DOCKER_*` no shell (verificado); nenhum `.env` |
| Cache de build | **aquecido**: imagens base e camadas do BuildKit dos builds do desenvolvimento estavam no Docker (61 imagens, 17 passos `CACHED` na 1ª subida). Rodada complementar sem cache de camadas no 2º clone (§26.3); os cache mounts de Maven/npm (`catraca-m2`, `catraca-npm`) continuaram aquecidos |
| Rede | acesso à internet disponível (GitHub, Docker Hub, Maven Central) |

Conclusão: **novo diretório e clone real numa máquina previamente usada**, com recursos Docker de projeto isolados; não equivale a máquina limpa.

## 5. Prontidão (8.1)

| Item | Situação | Evidência |
|---|---|---|
| Repositório acessível / `main` disponível | sim, clone anônimo por HTTPS | [clone/clone.txt](evaluation-001/clone/clone.txt) |
| PR de NC-A01 (CHG-009) | **integrado**: `43709e3` é o merge do PR #37 (`docs/chg-009-parallel-wave-w7`) | `git log` |
| Features integradas | FND, F01–F07 `COMPLETED` no estado; `validate-state.mjs --summary` = 0 | conferido no clone |
| README e AGENTS.md | presentes e consolidados (Passo 19/20) | §8, §26.5 |
| Auditoria do Passo 20 | `docs/audit/audit-001.md` (REPROVADA, NC-A01) e `remediation-001.md` (CORREÇÕES PARCIAIS) | repositório |
| CI da `main` em `43709e3` | `completed / success` (run 46620734363) | [ci/main-runs.txt](evaluation-001/ci/main-runs.txt) |

**Pendências relevantes (registradas, não bloquearam a execução por decisão do mantenedor de executar o Passo 21):**

1. `remediation-001.md` (conclusão) e `HO-REMEDIATION-001-handoff.md` determinam que o Passo 21 só comece **depois** da nova auditoria independente (`audit-002`), que **não existe** em `docs/audit/` no SHA avaliado. O tratamento formal de NC-A01 já existe (CHG-009).
2. Impedimentos abertos no estado: BLK-003 (proteção da `main`; a API pública do GitHub informa `protected=false`) e BLK-006 (paralelismo da W4, crítico).
3. Checkpoints IC-W4 (`FAILED`) e HML (`PLANNED`).

## 6. Pré-requisitos (8.3) e comando de clone (8.5)

```bash
mkdir catraca-p21-eval && cd catraca-p21-eval      # diretório novo e vazio
git clone --branch main https://github.com/igorblopes/desafio-catraca.git catraca-clean
cd catraca-clean && git rev-parse HEAD && git branch --show-current && git status --short
```

Resultado: saída 0 em ~3 s (09:52:58Z → 09:53:01Z); `HEAD` = `43709e3a…`; branch `main`; `git status --short` vazio; remoto `origin` = GitHub; histórico completo (necessário ao GATE-15). Nada foi copiado de outra pasta.

## 7. Inventário inicial (8.4)

[inventory/](evaluation-001/inventory/): nenhum container em execução; 6 containers parados do projeto alheio `desafio-arquitetura-era-ia-1`; volumes `catraca-desafio-catraca_db-data`, `catraca-f04/f05/f07_db-data`, `catraca-eval-icw4-f04/f05_db-data` e do outro projeto; redes padrão + `desafio-arquitetura-era-ia-1_default`; **porta 8080 livre** (`netstat`); nenhum recurso `catraca-catraca-clean*`.

## 8. Configurações necessárias (8.6–8.8)

### 8.1 Dependências ocultas

| Dependência | Origem | Disponível no clone | Preparação manual necessária | Resultado |
|---|---|---|---|---|
| Imagens base (`postgres:17.12-alpine`, `eclipse-temurin:21.0.13_9-jdk-noble`/`-jre-alpine`, `node:24.22.3-bookworm-slim`, `nginxinc/nginx-unprivileged:1.30.6-alpine`) | Docker Hub, versões fixas | referenciadas em Compose/Dockerfiles | não (pull automático) | OK |
| Dependências Maven | Maven Central via `mvnw` no build | `pom.xml`, `.mvn/wrapper` versionados | não | OK |
| Dependências npm | registro npm, `npm ci` no build | `package-lock.json` versionado | não | OK |
| Imagens dos gates (Playwright, ShellCheck, `catraca-gates/*`) | Docker Hub / build pelos gates | Dockerfiles versionados | não | OK |
| `.env` | opcional (`.env.example` versionado) | todos os valores têm padrão no Compose | não | OK |
| Caminhos absolutos / diretórios pessoais | busca em `scripts/`, `tests/`, Compose, Dockerfiles, CI | nenhum encontrado | — | OK |
| Redes e volumes externos | `external: true` ausente; redes e volume criados pelo Compose | — | não | OK |
| Runtimes no host | só `bash`, `docker`, `git`, `node`/`curl` (`scripts/lib/common.sh` linha 6) | — | não | OK |
| Artefatos compilados / ignorados | build sempre dentro do Docker; `artifacts/quality-gates/2026112…` versionados são evidências antigas, não usados pela execução | — | não | OK |
| Credenciais externas / chave de pagamento | inexistentes (gateway só `simulated`) | — | não | OK |

### 8.2 Variáveis de ambiente

Nenhuma obrigatória. Padrões no `docker-compose.yml`: banco `catraca/catraca/catraca-dev-only` (só local, rede interna), `SPRING_PROFILES_ACTIVE=default,seed`, `CATRACA_PAYMENTS_GATEWAY_MODE=simulated`, `CATRACA_SEED_PASSWORD`, `CATRACA_SEED_PARTNER_KEY` (valores do README §5), porta `CATRACA_HTTP_PORT=8080` em `127.0.0.1`. Ambiente do container `api` conferido ([db/api-env.txt](evaluation-001/db/api-env.txt), valores sensíveis mascarados): nenhuma variável de atraso do gateway. Gates: perfil `test` só no `db-test` e testes do backend; o ambiente efêmero dos gates usa os tempos oficiais (`scripts/gates.sh` linhas 193–196). O shell do avaliador não tinha nenhuma variável do projeto.

### 8.3 README como entrada operacional

| Item | README | Observado |
|---|---|---|
| Pré-requisitos | §2: Linux/macOS + Docker, Git, Bash; Windows: WSL 2; Node LTS para gates | coerente; §16 já declara que WSL 2 de usuário e macOS não foram validados |
| Subida | §3 `./scripts/up.sh` (ou `npm run up`) | idêntico ao AGENTS.md §9 e ao `package.json` |
| Gates | §6 `./scripts/gates.sh` (ou `npm run gates`) | idem; CI usa o mesmo comando |
| Encerramento | §7 `./scripts/down.sh` (ou `npm run down`) | idem |
| Web / API | §4 `http://localhost:8080/` e `$API=http://localhost:8080` | conferidos |
| Credenciais e chave | §5 | funcionaram (§14) |
| Gateway | §8 `simulated`, 2–4 s / 30–40 s | conferido (§17) |

Ambiguidade (OBS-H21-01): o comando de clone do README cria a pasta `desafio-catraca`, e o identificador do ambiente é o nome da pasta (`scripts/lib/common.sh` linhas 60–77). Numa máquina que já tenha um ambiente com esse nome (caso desta máquina: volume `catraca-desafio-catraca_db-data`), `assert_environment_owner` só compara containers; depois de um `down.sh` não há containers, e a nova subida **reaproveitaria o volume de outro diretório**. Verificado só por leitura do código (não executado para não tocar dados do implementador). Não afeta a máquina limpa do avaliador oficial. Por isso o clone desta avaliação usou a pasta `catraca-clean`, como pede o prompt do Passo 21.

## 9. Primeira subida (8.9)

| Campo | Valor |
|---|---|
| Comando | `./scripts/up.sh` (no clone, sem nenhum passo antes) |
| Início / fim | 2026-12-01T09:53:19Z / 09:53:45Z |
| Duração | 26 s (resumo do script: 21 s após o build) |
| Código de saída | 0 |
| Resumo | `Environment status: READY`; Frontend READY (HTTP 200), Backend READY (readiness 200 via proxy), Database READY, `Migrations: OK`, `Seed: OK — status=OK env=catraca-clean contributors=1`, `Gateway: simulated (tempos oficiais; perfis: default,seed)` |
| Saídas | [up-1/stdout.txt](evaluation-001/up-1/stdout.txt), [up-1/stderr.txt](evaluation-001/up-1/stderr.txt) (progresso do Compose; nenhum erro) |

Nenhum `npm install`, build Maven, `.env`, banco, migration, seed, imagem ou rede foi preparado à mão.

## 10. Build (8.10)

Dois Dockerfiles multi-estágio: `backend/Dockerfile` (temurin JDK → `mvnw dependency:go-offline` com 5 tentativas → `mvnw package -DskipTests` → JRE alpine, usuário 10001) e `frontend/Dockerfile` (`npm ci` com lockfile → `npm run build` → nginx sem privilégios). Imagens `catraca-catraca-clean-api` e `-web` construídas no próprio comando. Na 1ª subida todos os passos vieram do cache de camadas (máquina já usada); por isso houve uma rodada complementar no 2º clone com `CATRACA_BUILD_NO_CACHE=1` (opção documentada em `up.sh`/`.env.example`): build completo de camadas, `READY` em 69 s (§26.3). Nenhum artefato pré-compilado do host é usado (contextos de build são `./backend` e `./frontend`, com `.dockerignore`).

## 11. Infraestrutura (8.11) e ordem de inicialização (8.12)

| Componente | Container | Estado | Porta | Finalidade |
|---|---|---|---|---|
| web | `catraca-catraca-clean-web-1` | Up (healthy), restarts 0 | `127.0.0.1:8080->8080` | Nginx + SPA, proxy `/api` |
| api | `catraca-catraca-clean-api-1` | Up (healthy), restarts 0 | 8080 interna | Spring Boot + worker de pagamentos |
| db | `catraca-catraca-clean-db-1` | Up (healthy), restarts 0 | 5432 interna | PostgreSQL 17.12 |
| redes | `catraca-catraca-clean_backend` (internal), `_frontend` | criadas pelo Compose | — | isolamento db/api |
| volume | `catraca-catraca-clean_db-data` | criado | — | dados persistentes |

Ordem garantida por `depends_on: condition: service_healthy` (db → api → web) e healthchecks reais: `pg_isready` no db, `/actuator/health/readiness` no api (grupo que inclui Flyway e seed concluídos), `index.html` no web. O `up.sh` só declara `READY` depois de testar web, readiness via proxy, banco, migrations e seed ([up-1/stderr.txt](evaluation-001/up-1/stderr.txt): db Healthy → api Started → api Healthy → web Started → web Healthy). Nenhum `ERROR`/`WARN` no log do api ([up-1/api-log.txt](evaluation-001/up-1/api-log.txt)). Condição de corrida não observada.

## 12. Persistência e 13. Migrations (8.14)

[db/schema.txt](evaluation-001/db/schema.txt): Flyway sobre esquema vazio (`Schema history table … does not exist yet` → `Successfully applied 1 migration … v1.001`); `flyway_schema_history` com `1.001 base schema, success=t` (única migration do repositório, `V1_001__base_schema.sql`); tabelas `users`, `events`, `tickets`, `payment_jobs`, `partner_credentials`; 31 constraints (PK, FK `tickets→events/users/partner_credentials`, `payment_jobs→tickets`, `events→users`, UNIQUE de e-mail, código do ingresso, hash da chave, CHECKs de status, preço, lotação, canal, check-in) e 16 índices. Nenhuma criação manual. Consultas só de leitura via `./scripts/db-sql.sh`.

## 14. Seed (8.15)

| Conta | Perfil esperado | Perfil observado | Login | Resultado |
|---|---|---|---|---|
| Organizador A `organizador.a@catraca.test` | organizer | `organizer` (`/api/auth/me` e banco) | 200 | PASS |
| Organizador B `organizador.b@catraca.test` | organizer | `organizer` | 200 | PASS |
| Participante `participante@catraca.test` | participant | `participant` | 200 | PASS |
| Parceiro Demo (chave `X-Api-Key` do README) | partner ativo | `partner_credentials`: 1 linha, `active=t`, hash de 64 hex | `GET /api/partner/events` 200 | PASS |
| Senha errada (controle) | 401 | 401 | — | PASS |

Separação entre organizadores: B recebe 404 no evento e no painel de A e sua lista não contém o evento de A (API e interface). Log: `users_created=3 users_expected=3 partner_created=true`. Evidência: [seed/seed-up1.json](evaluation-001/seed/seed-up1.json) (sem senhas).

## 15. Disponibilidade web (8.13, 8.16)

`curl -i $WEB` → 200 `text/html` com `id="root"` ([seed/curl-web.txt](evaluation-001/seed/curl-web.txt)). Navegação real (navegador embutido do Claude desktop), [ui/](evaluation-001/ui/):

- visitante: vitrine "Eventos" carregada (tela 01);
- Organizador A: login → "Meus eventos" → página de gestão com Painel, Check-in e Cancelar evento na mesma página (tela 02);
- Organizador B: login → "Você ainda não criou eventos."; gestão do evento de A → "Evento não encontrado";
- Participante: login → "Meus ingressos" com o ingresso Confirmado, código e preço (tela 03; após reinício, tela 04).

## 16. Disponibilidade da API (8.17)

`curl -i -H "X-Api-Key: $KEY" $API/api/partner/events` → **200**; sem chave → **401 `{"error":"unauthorized"}`**; chave inválida → 401 idem ([seed/curl-with-key.txt](evaluation-001/seed/curl-with-key.txt), [seed/curl-no-key.txt](evaluation-001/seed/curl-no-key.txt)). `/api/health` → 200 `UP`.

## 17. Gateway simulado (8.18)

Configuração carregada: `CATRACA_PAYMENTS_GATEWAY_MODE=simulated`, perfis `default,seed`, `application.yml` com `fast-range 2s..4s`, `slow-range 30s..40s`, worker 500 ms; sem variáveis de atraso no container; nenhuma chave de pagamento existe no projeto. Observação no modo padrão ([smoke/gateway.json](evaluation-001/smoke/gateway.json), [smoke/payment-jobs.txt](evaluation-001/smoke/payment-jobs.txt)):

| Final | Esperado | Atraso agendado (`due_at − created_at`) | Estado final observado pela API | Resultado |
|---|---|---|---|---|
| 0001 (3 compras) | aprovado, 2–5 s | 2,88 / 2,07 / 2,02 s | confirmed (2,5–3,2 s) | PASS |
| 0002 | recusado, 2–5 s | 3,28 s | declined (3,5 s) | PASS |
| 0003 | aprovado, 30–40 s | 37,73 s | confirmed (38,3 s) | PASS |
| 0004 | recusado, 30–40 s | 39,29 s | declined (39,6 s) | PASS |
| 0009 (outro) | recusado, 2–5 s | 3,97 s | declined (4,6 s) | PASS |
| 9 dígitos | 422 | — | 422 `invalid_request` | PASS |

## 18. Smoke tests (8.19, 8.20)

[smoke/smoke-up1.json](evaluation-001/smoke/smoke-up1.json), executado às 09:55:16Z:

| Passo | Observado |
|---|---|
| Organizador A cria evento (data +30 dias, lotação 2, R$ 100,00) | 201, `draft` |
| Publica | 200, `published` |
| Vitrine / API | presente nas duas, `availableSeats=2`, `priceCents=10000` |
| Compra do participante, cartão final 0001 | 202, `pending`, código presente |
| Confirmação | `confirmed` em 3,18 s |
| Meus ingressos | `confirmed`, código presente |
| Compra pela API, 0001 | **202**, `pending` |
| Confirmação | `confirmed` em 2,63 s; `GET /api/partner/tickets/{id}` 200 `checkedIn=false` |
| Painel (API e página de gestão) | **Confirmados 2, Pendentes 0, Vagas disponíveis 0, Receita R$ 200,00**, Estornados 0 |
| 3ª compra (controle) | 409 `sold_out` |

## 19. Quality gates (8.21–8.23)

### 19.1 Execução oficial

| Campo | Valor |
|---|---|
| SHA | `43709e3…` (resumo: "main, árvore limpa") |
| Comando | `./scripts/gates.sh` (perfil `full`), com o produto no ar |
| Execução | `20261201t095734z-704ebe` |
| Início / fim | 09:57:33Z / 10:04:58Z (445 s) |
| **Código de saída** | **1** — `Resultado: FAIL — 1 gate(s) reprovado(s)` |
| Testes | backend 277 unit + 35 ArchUnit + 248 integração (inclui 35 de concorrência/assíncrono) = 560, 0 falhas; frontend 99/99; **E2E 29: 28 aprovados, 1 falha**, 0 ignorados |
| Evidências | [gates-1/](evaluation-001/gates-1/) (`summary.txt`, `summary.json`, `e2e-junit.xml`, logs) |

### 19.2 Auditoria por gate (8.22)

| Gate | Verificação prevista (catálogo) | Executada | Código | Evidência |
|---|---|---|---|---|
| GATE-01 | 13 verificações de config/Compose/scripts | sim | PASS | summary |
| GATE-02 | ShellCheck | sim | PASS | summary |
| GATE-03 | build backend `-Xlint -Werror` | sim | PASS | summary |
| GATE-04 | unitários ≥1, 0 falhas | sim, 277 | PASS | summary.json |
| GATE-05 | ArchUnit | sim, 35 | PASS | summary.json |
| GATE-06 | integração PostgreSQL `db-test` | sim, 248 | PASS | summary.json |
| GATE-07/08 | `tsc`, oxlint | sim | PASS | summary |
| GATE-09 | Vitest | sim, 99 | PASS | summary.json |
| GATE-10 | build Vite | sim | PASS | summary |
| GATE-11 | ambiente efêmero, smoke 19, seed 2× | sim | PASS (19/19, seed sem linhas novas) | [gates-1/seed-twice.txt](evaluation-001/gates-1/seed-twice.txt) |
| GATE-12 | autoteste http-burst | sim | PASS 30×200 | summary |
| **GATE-13** | E2E Playwright | sim, 29 | **FAIL** (CT-F07-017 rodada 2) | [gates-1/e2e-junit.xml](evaluation-001/gates-1/e2e-junit.xml), [diagnosis/](evaluation-001/diagnosis/) |
| GATE-14 | higiene | sim | PASS | summary |
| GATE-15 | governança (testes, estado, imutabilidade em histórico completo) | sim | PASS | summary |
| GATE-16 | concorrência/assíncrono | sim, 35 | PASS | summary.json |
| GATE-17 | tempos oficiais | sim | PASS 10/10 | [gates-1/async-07-official-timings.json](evaluation-001/gates-1/async-07-official-timings.json) |

Nenhuma verificação obrigatória omitida, nenhum teste desabilitado (`retries: 0`, `workers: 1` no Playwright), nenhuma falha ocultada: o script usa `set -uo pipefail`, propaga o código dos containers por pipes (`… ; exit $rc | tar`), e a falha apareceu no resumo e no código 1. **Teste negativo complementar** (2º clone descartável, um teste Vitest com falha controlada, `./scripts/gates.sh --profile fast`): saída **1**, GATE-09 `100 testes, 1 falha`, alteração desfeita depois ([gates-negative/](evaluation-001/gates-negative/)).

### 19.3 Isolamento dos testes (8.23)

Os gates criam projeto Compose próprio por execução (`gates-<id>`, sem porta publicada), banco `db-test` efêmero e containers temporários, e removeram tudo no fim (`Cleanup: OK`; nenhum volume/rede `gates` restante; a imagem `catraca-gates/backend-tests:dev-f05` já existia antes). Com o produto no ar durante os gates: os mesmos 3 containers antes e depois, o produto continuou respondendo, as 3 contas logaram e o banco do produto manteve `3 users / 2 events / 7 tickets / 1 partner` ([gates-1/main-db-after-gates.txt](evaluation-001/gates-1/main-db-after-gates.txt)). Perfil `test` (gateway acelerado) só no `db-test`; GATE-11/13/17 usam os tempos oficiais.

## 20. Inventário dos recursos (8.24)

| Recurso | Tipo | Identificador | Criado pelo projeto | Estado (antes do down) |
|---|---|---|---|---|
| web | container | `catraca-catraca-clean-web-1` | sim (label `com.docker.compose.project=catraca-catraca-clean`, `br.com.catraca.root`) | Up 12 min (healthy) |
| api | container | `catraca-catraca-clean-api-1` | sim | Up 13 min (healthy) |
| db | container | `catraca-catraca-clean-db-1` | sim | Up 13 min (healthy) |
| `_backend`, `_frontend` | redes | idem | sim | existentes |
| `_db-data` | volume | `catraca-catraca-clean_db-data` | sim | existente (persistente por design) |
| 127.0.0.1:8080 | porta | `com.docker.backend` (PID 35612) | sim (publicação do web) | LISTENING |
| recursos dos gates | containers/rede/volume/imagens | `gates-<id>` | sim | removidos pelos gates |
| processos locais | — | nenhum processo do projeto fora do Docker | — | — |

[down/inventory-before-down.txt](evaluation-001/down/inventory-before-down.txt).

## 21. Encerramento (8.25)

| Campo | Valor |
|---|---|
| Comando | `./scripts/down.sh` |
| Início | 2026-12-01T10:06:36Z |
| Duração / código | 7 s / **0** |
| Saída | `OK Ambiente 'catraca-clean' encerrado: 0 containers, 0 redes, porta 8080 livre.`; `Dados preservados no(s) volume(s): catraca-catraca-clean_db-data` |
| Recursos encerrados | 3 containers parados e removidos, 2 redes removidas |

Nenhum `docker stop/rm` manual.

## 22. Verificação das portas (8.27)

`netstat`: nada em `LISTENING` na 8080. `curl --connect-timeout 2 --max-time 5` em `$WEB`, `$API/api/partner/events` e `/api/health`: sem resposta (`000`, curl 28). Controle: neste Windows uma porta nunca usada (`127.0.0.1:65000`) também dá curl 28 (o host descarta a conexão em vez de recusá-la), então o código 28 significa "nada atendendo", não lentidão. Nenhuma resposta HTTP 404/503. [down/after-down.txt](evaluation-001/down/after-down.txt).

## 23. Verificação dos containers (8.26, 8.28)

`docker ps` vazio; `docker ps -a` sem nenhum container do projeto (nem parado); redes do projeto removidas. Containers parados do projeto alheio `desafio-arquitetura-era-ia-1` inalterados; volumes alheios inalterados. Residuais classificados: volume `catraca-catraca-clean_db-data` = recurso persistente intencional (README §7); imagens `catraca-catraca-clean-api/web` e base = imagens reutilizáveis; cache BuildKit = cache de build. Nenhum recurso ativo indevido.

## 24. Nova subida (8.29)

| Campo | Valor |
|---|---|
| Comando | `./scripts/up.sh`, mesmo clone, sem intervenção entre down e up |
| Início | 2026-12-01T10:07:03Z |
| Duração / código | 24 s / **0**, `Environment status: READY` |
| Migrations | `Schema "public" is up to date. No migration necessary.` (versão 1.001) |
| Seed | `users_created=0 users_expected=3 partner_created=false`, `status=OK` |
| Logs | sem `ERROR`/`WARN` ([up-2/api-log.txt](evaluation-001/up-2/api-log.txt)) |

Novo smoke (8.32, [smoke/smoke-up2.json](evaluation-001/smoke/smoke-up2.json)): logins 200; evento novo criado (201) e publicado (200); vitrine e API com o evento; compra na vitrine 0001 → `confirmed` em 3,75 s; compra pela API 202 → `confirmed` em 2,65 s; painel 2/0/0/R$ 200,00; 409 na 3ª. Interface: login do participante e "Meus ingressos" com os ingressos dos dois ciclos (tela 04).

## 25. Idempotência da seed (8.30) e política de persistência (8.31)

| Conta | Login inicial | Login após reinicialização | Duplicações | Resultado |
|---|---|---|---|---|
| Organizador A | 200 organizer | 200 organizer | 1 linha | PASS |
| Organizador B | 200 organizer | 200 organizer | 1 linha | PASS |
| Participante | 200 participant | 200 participant | 1 linha | PASS |
| Chave do parceiro | 200 | 200 (sem chave 401) | 1 credencial | PASS |

O down preserva o banco; a 2ª subida rodou a seed sobre o **mesmo** volume (`users_created=0`, `partner_created=false`), sem erro de unicidade. Repetição extra pelo comando documentado no AGENTS.md: `./scripts/seed.sh` → saída 0, `status=OK`, contagens `3 users / 1 partner` inalteradas ([seed-idempotency/](evaluation-001/seed-idempotency/)). O GATE-11 também rodou a seed 2× sem linhas novas. Política: **dados preservados** (README §7); após a reinicialização existiam os 2 eventos e 7 ingressos do 1º ciclo (4 confirmados), e o ingresso do 1º ciclo continuou em "Meus ingressos".

## 26. Verificações complementares

### 26.1 Repetição dos gates (8.33)

Execução `20261201t100809z-1476af`, 10:08:09Z–10:15:26Z (437 s), com o produto no ar: **saída 0, 17/17 PASS**, `Resultado: PASS — BASELINE ATUAL`; 560 testes backend, 99 frontend, **29/29 E2E**; CT-F07-017 convergiu em 3885 ms e 3851 ms nas duas rodadas ([gates-2/](evaluation-001/gates-2/)). Não altera o veredito da execução oficial: comprova que a falha é intermitente.

### 26.2 Encerramento repetido (8.34)

`./scripts/down.sh` duas vezes seguidas (10:19:29Z e 10:19:35Z): ambas saída 0; a segunda informa `Ambiente 'catraca-clean' já está encerrado` ([final/](evaluation-001/final/)). Comportamento documentado no cabeçalho do script.

### 26.3 Segundo clone, multi-instância e build sem cache de camadas (8.10, 8.35)

Clone novo `catraca-clean-2` (mesmo SHA), `CATRACA_HTTP_PORT=8090 CATRACA_BUILD_NO_CACHE=1 ./scripts/up.sh` com o 1º ambiente no ar: saída 0, `READY` em 69 s, projeto `catraca-catraca-clean-2` com volume próprio; smoke de compra na 8090 confirmado em 2,1 s; a 8080 continuou com 3 eventos e a 8090 com 1 (sem interferência); `down.sh` do 2º clone (saída 0) não afetou a 8080 ([clone-2/](evaluation-001/clone-2/)). Limitação: os cache mounts de Maven e npm do BuildKit continuaram aquecidos (não há opção documentada para descartá-los sem limpeza global, que é proibida).

### 26.4 CI

GitHub Actions `ci` na `main` @ `43709e3`: `completed / success` (run 46620734363); runs anteriores da `main` também verdes. Proteção da `main`: `protected=false` (BLK-003).

### 26.5 AGENTS.md (8.36)

Na raiz; identifica o projeto (§1), PRD e fontes por hierarquia (§4), arquitetura implementada (`as-built.md`) e planejada (§3–§6), specs/planos/contratos (`docs/features/`, §8), relatórios (§8, §15), `project-state.json` (§8, §19), comandos de subida, encerramento e gates (§9, idênticos ao README e ao `package.json`), regras e invariantes (§10–§11, §23). `CLAUDE.md` aponta para o AGENTS.md; não há outros arquivos de ferramentas (`GEMINI.md`, `.cursor/`, `copilot-instructions`). Desatualização menor: o AGENTS.md §1 diz "Situação em 2026-11-30 (Passo 19)" e cita o Passo 20/21–22 como futuros; coerente com o estado do SHA.

### 26.6 Diretório de trabalho (8.37)

`git status --short` vazio nos dois clones ao final. Gerados e ignorados pelo `.gitignore`: `artifacts/quality-gates/<execução>/` (evidências dos gates) e `reports/latest/`. Nenhum arquivo versionado modificado, nenhum `.env`, nenhuma dependência gerada no host.

## 27. Matriz de resultados (8.38–8.40)

Obrigatórias (brief §5 e Passos 1 e 17 do avaliador):

| ID | Critério | Procedimento | Esperado | Observado | Veredito | Evidência |
|---|---|---|---|---|---|---|
| HARNESS-001 | clone limpo | `git clone --branch main` em pasta nova | main, SHA, árvore limpa | `43709e3`, limpa | PASS | clone/ |
| HARNESS-002 | subida em um comando, sem passo manual | `./scripts/up.sh` | READY, saída 0 | 26 s, 0 | PASS | up-1/ |
| HARNESS-003 | persistência e migrations | Flyway, `db-sql.sh` | esquema criado | 1.001 aplicada, 6 tabelas, 31 constraints | PASS | db/ |
| HARNESS-004 | seed (A, B, participante, parceiro) | login HTTP, banco | 3 contas + chave | perfis corretos, 200 | PASS | seed/ |
| HARNESS-005 | aplicação web | curl + navegador | vitrine e áreas | carregadas | PASS | ui/ |
| HARNESS-006 | API e autenticação | `$API/api/partner/events` com/sem chave | 200 / 401 unauthorized | 200 / 401 | PASS | seed/ |
| HARNESS-007 | gateway simulado padrão | config + 5 finais | tempos oficiais | dentro das faixas | PASS | smoke/ |
| HARNESS-008 | gates em um comando, passando na `main` | `./scripts/gates.sh` | saída 0 | **saída 1** (GATE-13 28/29) | **FAIL** | gates-1/, diagnosis/ |
| HARNESS-009 | nenhum container do projeto após o down | `down.sh`, `docker ps -a` | 0 | 0 | PASS | down/ |
| HARNESS-010 | nenhuma porta do produto respondendo | curl, netstat | sem resposta | sem resposta | PASS | down/ |
| HARNESS-011 | nova subida sem erros | `up.sh` | READY | 24 s, 0 | PASS | up-2/ |
| HARNESS-012 | idempotência da seed / credenciais após reinício | logins, contagens, `seed.sh` | sem duplicação | 0 criadas, 200 | PASS | seed-idempotency/ |
| HARNESS-013 | AGENTS.md | leitura como agente novo | comandos, regras, mapa | presentes | PASS | §26.5 |
| HARNESS-014 | nenhum runtime adicional no host | inspeção dos scripts e execução | só Docker, Git, Node, Bash | atendido | PASS | §3, §8.1 |
| HARNESS-015 | execução na plataforma do avaliador (Linux/macOS; Windows via WSL) | — | executar em Linux/macOS/WSL 2 | só Windows + Git Bash disponível; instalar WSL é proibido | **BLOCKED** | §3, §4 |
| HARNESS-016 | smoke de compra (8.19) | vitrine 0001 | pending → confirmed | 3,18 s | PASS | smoke/ |
| HARNESS-017 | smoke de integração (8.20) | API 0001 + painel | 202, painel 2/0/0/R$ 200 | idem | PASS | smoke/ |
| HARNESS-018 | README coerente com os comandos | comparação | mesmos comandos | idênticos; OBS-H21-01 | PASS | §8.3 |
| HARNESS-019 | isolamento dos gates | gates com produto no ar | produto intacto | intacto, cleanup OK | PASS | gates-1/ |

Complementares:

| ID | Verificação | Veredito | Evidência |
|---|---|---|---|
| C-01 | repetição dos gates | PASS (17/17) | gates-2/ |
| C-02 | down repetido | PASS | final/ |
| C-03 | 2º clone, porta própria, sem interferência | PASS | clone-2/ |
| C-04 | build sem cache de camadas | PASS (parcial: cache mounts aquecidos) | clone-2/ |
| C-05 | teste negativo dos gates | PASS (saída 1) | gates-negative/ |
| C-06 | `git status` ao final | PASS | §26.6 |
| C-07 | CI da `main` no SHA | PASS (success) | ci/ |

Riscos operacionais (8.38):

| # | Risco | Proteção observada | Resultado |
|---|---|---|---|
| 1 | só funciona na máquina do implementador | clone novo + projeto Compose novo + 2º clone | não observado (limitação: mesma máquina) |
| 2 | `.env` não versionado | padrões no Compose | não observado |
| 3 | runtime local | build e testes em containers | não observado |
| 4 | banco pré-criado | volume novo, Flyway do zero | não observado (OBS-H21-01 em máquina com pasta homônima) |
| 5 | imagens só locais | imagens públicas versionadas + build | não observado |
| 6 | migrations não executadas | Flyway na subida + readiness | não observado |
| 7 | seed não executada | seed na subida + resumo | não observado |
| 8 | seed duplica | upsert idempotente, UNIQUE | não observado |
| 9–10 | ordem de subida | `service_healthy` + readiness | não observado |
| 11 | gateway real | só `simulated` | não observado |
| 12 | modo acelerado por padrão | perfil `test` só nos testes | não observado |
| 13 | gates sem testes | contagens ≥1 exigidas | não observado (560+99+29 testes) |
| 14 | gates ocultam erro | `pipefail`, teste negativo | não observado |
| 15 | testes corrompem demo | projeto e banco efêmeros | não observado |
| 16–17 | containers/portas após down | verificação no próprio `down.sh` | não observado |
| 18 | nova subida falha | — | não observado |
| 19 | credenciais não funcionam | — | não observado |
| 20 | caminhos absolutos | `CATRACA_ROOT` derivado do script | não observado |
| 21 | conhecimento informal | README/AGENTS suficientes | não observado |
| 22 | afeta outros projetos | filtros por projeto/label | não observado |
| — | gate não determinístico | — | **observado** (F-H21-01) |

## 28. Falhas

### F-H21-01 — GATE-13 falha de forma intermitente (CT-F07-017) por perda da sessão do organizador

| Campo | Registro |
|---|---|
| Critério afetado | HARNESS-008 (brief: "um comando roda os gates… deve passar na `main`"); passo 17 do avaliador |
| SHA / ambiente | `43709e3`; Windows 11 + Git Bash + Docker Desktop, clone `catraca-clean` |
| Comando | `./scripts/gates.sh` (execução `20261201t095734z-704ebe`) |
| Pré-condições | clone limpo, produto no ar (os gates não dependem dele) |
| Esperado | saída 0, 17/17 |
| Observado | saída 1; GATE-13 28/29; `f07-dashboard.spec.ts:204` rodada 2: `getByTestId('dashboard-metrics')` não encontrado; a página mostra o formulário "Entrar"; nginx: `GET /api/auth/me` 200 às 10:03:40.86Z e 401 às 10:03:41.03Z, logo depois das 30 compras pela API de parceiros |
| Logs / evidência | [gates-1/gate-13-e2e-log.txt](evaluation-001/gates-1/gate-13-e2e-log.txt), [diagnosis/gate-13-error-context.md](evaluation-001/diagnosis/gate-13-error-context.md), [diagnosis/gate-13-test-failed.png](evaluation-001/diagnosis/gate-13-test-failed.png), [diagnosis/nginx-auth-window.txt](evaluation-001/diagnosis/nginx-auth-window.txt), [diagnosis/diagnosis.md](evaluation-001/diagnosis/diagnosis.md) |
| Reprodução (diagnóstica, separada) | com o produto no ar: login do Organizador A por curl; `GET /api/partner/events` com `X-Api-Key` válida **e** o cookie `JSESSIONID` da pessoa → 200 com `Set-Cookie: JSESSIONID=<novo>`; `GET /api/auth/me` com o cookie antigo → **401** (3/3). Sem chave, a sessão não muda (3/3) |
| Causa provável | a cadeia de parceiros (`SecurityConfiguration.partnerChain`, `STATELESS`) troca o id de uma sessão HTTP já existente ao autenticar pela chave (proteção de fixação de sessão), invalidando o id antigo. O teste envia 30 requisições concorrentes com o contexto do organizador; cada resposta traz um id diferente e o id final no navegador pode já ter sido trocado. Mecanismo exato no código não comprovado |
| Classificação | **defeito do produto** (F01/F04: chamada à API de parceiros altera sessão de pessoa) que torna um **gate não determinístico** (defeito no harness como resultado); não é problema de ambiente: a reprodução por curl é determinística |
| Impacto | o comando oficial de gates pode falhar na `main` sem mudança de código (1 de 2 execuções locais; CI passou); risco direto no passo 17 do Passo 22. Impacto funcional baixo (clientes da API de parceiros não enviam cookie de navegador; a SPA não chama `/api/partner`) |
| Próxima ação | correção pelo fluxo de correção (implementador, branch `fix/…`): impedir que a cadeia de parceiros crie, use ou troque a sessão HTTP (ou isolar o teste para não compartilhar cookies), com teste de regressão que faça uma chamada autenticada de parceiro com cookie de sessão e verifique que `/api/auth/me` continua 200; gates completos repetidos; nova avaliação independente da feature afetada; depois, nova execução deste Passo 21 (`evaluation-002`) |

Observações (não são falhas):

- **OBS-H21-01** (documentação/harness, melhoria): identificador de ambiente derivado do nome da pasta + verificação de dono só por containers → um clone novo com o mesmo nome de pasta reaproveita o volume de outro diretório depois de um `down.sh` (§8.3).
- **OBS-H21-02** (harness, texto): a lista "Validações planejadas" do resumo dos gates ainda mostra suítes que já existem (H-P19-01, conhecida).
- **OBS-H21-03** (texto): o resumo do `up.sh` diz "1 migration(s) aplicada(s)" também quando nenhuma foi aplicada naquela subida (conta o total).
- **OBS-H21-04** (governança): o Passo 21 foi executado antes da `audit-002` prevista em `remediation-001`; BLK-003 e BLK-006 abertos.

## 29. Limitações

1. Mesma máquina do desenvolvimento, Windows + Git Bash; Linux, macOS e WSL 2 de usuário não executados (HARNESS-015 BLOCKED).
2. Cache aquecido na rodada oficial; build sem cache só de camadas (cache mounts aquecidos).
3. Interface verificada por navegação pontual e capturas, não pela suíte E2E completa do avaliador (Passo 22).
4. A causa de F-H21-01 é sustentada por reprodução e logs, não por depuração do código.
5. Duração dos comandos registrada sem limite contratual (exceto o 300 s do próprio `up.sh`).

## 30. Veredito

| Veredito | Quantidade (obrigatórias) |
|---|---:|
| PASS | 17 |
| FAIL | 1 (HARNESS-008) |
| BLOCKED | 1 (HARNESS-015) |
| NOT_RUN | 0 |

Complementares: 7 PASS.

**HARNESS REPROVADO — CORREÇÕES NECESSÁRIAS.** Subida, seed, gateway, encerramento, reinicialização e idempotência estão comprovados em clone limpo sem intervenção manual, mas a execução oficial dos gates falhou (F-H21-01, intermitente) e a plataforma do avaliador (Linux/macOS/WSL 2) não pôde ser exercitada. O produto **não** está homologado.

## 31. Handoff

[HO-HARNESS-001-handoff.md](HO-HARNESS-001-handoff.md) — para o responsável pelas correções (F-H21-01) e, depois, nova execução do Passo 21 antes do Passo 22.

### Registro deste relatório (8.43)

SHA do produto avaliado: `43709e3`. Evidências produzidas fora do clone avaliado (`catraca-p21-eval/evidence/`) e integradas por branch de documentação `docs/harness-eval-001` a partir de `43709e3`, com PR e merge commit, como as validações anteriores. Nenhum relatório anterior foi alterado; nenhum código, script, Dockerfile, migration, seed ou teste foi modificado.
