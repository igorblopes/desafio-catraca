# Catraca

Plataforma de venda de ingressos para pequenos eventos (shows em bar, workshops, meetups): vitrine web e API de parceiros, pagamento assíncrono por gateway **simulado**, check-in de uso único, cancelamento de eventos com estornos e painel de indicadores. Construída do zero em **modo agente**, com especificações que se conectam e avaliação independente de cada feature.

> [!IMPORTANT]
> **Situação em 2026-12-09.** A fundação (FND) e as sete features (F01–F07) estão integradas na `main` por PRs, cada uma com relatório de avaliação independente mais recente **aprovado** e estado `COMPLETED` ([project-state.json](project-state.json)). **Todos os critérios de aceite do brief estão atendidos na `main` `886db84`:** a homologação independente mais recente ([EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md), clone limpo em Linux, tempos oficiais do gateway) passou nos **18 passos** do fluxo oficial do avaliador, com gates 17/17. O paralelismo exigido pelo brief foi comprovado pela wave **W7**, que executou **F04 ∥ F05** em paralelo com trabalho real (PRs [#46](https://github.com/igorblopes/desafio-catraca/pull/46) e [#47](https://github.com/igorblopes/desafio-catraca/pull/47), [§13](#13-wave-paralela)). O contrato **interno** de homologação (HML), mais rigoroso que o brief, ainda tem itens de governança não aprovados (CT-HML-001, 003 e 008 FAIL; CT-HML-002 BLOCKED), por isso o checkpoint HML do estado continua `FAILED`; nenhum deles é falha de produto ([§16](#16-limitações-conhecidas)). Referências consolidadas da entrega: [manifesto](docs/delivery/release-manifest.md). Agentes começam pelo [AGENTS.md](AGENTS.md).

## Sumário

1. [Visão geral](#1-visão-geral) · 2. [Pré-requisitos](#2-pré-requisitos) · 3. [Como executar](#3-como-executar) · 4. [Endereços](#4-endereços) · 5. [Credenciais de demonstração](#5-credenciais-de-demonstração) · 6. [Gates](#6-como-executar-os-gates) · 7. [Como encerrar](#7-como-encerrar) · 8. [Gateway simulado](#8-gateway-simulado) · 9. [API de parceiros](#9-api-de-parceiros) · 10. [Arquitetura](#10-arquitetura) · 11. [Decisões técnicas](#11-decisões-técnicas) · 12. [Mapa de artefatos](#12-mapa-de-artefatos) · 13. [Wave paralela](#13-wave-paralela) · 14. [Testes e avaliação](#14-testes-e-avaliação) · 15. [Fora de escopo](#15-fora-de-escopo) · 16. [Limitações conhecidas](#16-limitações-conhecidas)

## 1. Visão geral

**Problema.** Uma primeira tentativa do Catraca, também feita por agentes, entregou features que funcionavam sozinhas e quebravam juntas: evento cancelado deixava gente entrar, o painel somava estorno como receita e um show de 100 lugares vendeu 112 ingressos. Brief completo: [docs/brief.md](docs/brief.md).

**Produto.** Um monólito modular (Spring Boot + PostgreSQL) com SPA React, que garante as regras R01–R13 do brief no banco e no serviço, inclusive quando as features se encontram.

| Ator | O que faz |
|---|---|
| Visitante | vê a vitrine de eventos publicados |
| Participante | cria conta, entra, sai, compra um ingresso por vez, vê "Meus ingressos" (evento, status, código) |
| Organizador | conta da seed; cria, edita, publica e cancela os próprios eventos; faz check-in e vê o painel na página de gestão do evento |
| Parceiro | sistema externo que lista eventos, compra e consulta ingressos pela API, com `X-Api-Key` |

**Objetivo do MVP.** Nunca vender acima da lotação (inclusive com compras simultâneas pelos dois canais); check-in só de ingresso confirmado de evento ativo, uma vez; cancelamento irreversível com estornos que não contam como receita; ambiente reproduzível por um comando.

**Desenvolvimento em modo agente.** Requisitos, arquitetura, PRD, specs, planos e contratos foram escritos antes do código (Spec-Driven Development); cada feature foi implementada por um agente na própria branch, avaliada por outro agente em sessão separada contra o contrato, integrada por PR e registrada no arquivo de estado (Harness Engineering). Ver [§11.4](#114-como-a-avaliação-foi-isolada-do-implementador).

## 2. Pré-requisitos

| Uso | Necessário no host |
|---|---|
| Subir, derrubar e usar o produto | Linux ou macOS com **Docker** (Compose v2+), **Git** e Bash. No Windows: **WSL 2** |
| Quality gates | Docker, Git, Bash e **Node.js LTS**. As execuções completas registradas dos gates usaram Node 22 (ex.: XFV-001, `host.node` = `v22.23.5`); o `engines` do `package.json` declara `>=24`, mas nenhum script verifica a versão |
| Atalhos `npm run …` (opcionais) | Node.js LTS; nenhuma dependência npm na raiz |

Java, Maven, PostgreSQL, Nginx e navegadores **não** são necessários no host: tudo é construído e executado em containers. Nenhuma chave de pagamento é necessária.

## 3. Como executar

```bash
git clone https://github.com/igorblopes/desafio-catraca.git
cd desafio-catraca
./scripts/up.sh          # ou: npm run up
```

O comando constrói as imagens, sobe `db` → `api` → `web` na ordem dos health checks, aplica as migrações, **carrega a seed** e espera tudo ficar saudável (limite de 300 s). O produto está disponível quando o resumo termina em `Environment status: READY` (saída 0); ele mostra os endereços, o estado das migrações e da seed e o modo do gateway (`simulated`, tempos oficiais). A primeira subida com cache vazio leva alguns minutos (download de imagens e dependências); as seguintes, cerca de 20 s. Não é preciso criar `.env` nem executar nenhum outro passo.

```bash
./scripts/status.sh      # estado (saída 0 = pronto)
./scripts/logs.sh -f api # logs (serviços: db, api, web)
```

Porta ocupada? `CATRACA_HTTP_PORT=8090 ./scripts/up.sh`. Outras opções e diagnóstico: [guia operacional](docs/operations/feature-guide.md#configuração-do-ambiente) e [local-environment.md](docs/development/local-environment.md).

## 4. Endereços

Com a porta padrão (`CATRACA_HTTP_PORT=8080`), publicada só em `127.0.0.1`:

| Variável do fluxo do brief | Endereço | O quê |
|---|---|---|
| `$WEB` | http://localhost:8080/ | aplicação web (vitrine, login/cadastro, Meus ingressos, gestão de eventos com check-in, cancelamento e painel) |
| `$API` | http://localhost:8080 | base da API de parceiros: rotas em `$API/api/partner/...` |
| — | http://localhost:8080/api/health | saúde do produto (`{"status":"UP"}`) |

O backend e o banco não publicam portas: o navegador e o `curl` falam só com o Nginx, que encaminha `/api` ao backend.

## 5. Credenciais de demonstração

Criadas pela seed em toda subida, sem passo manual; a seed é idempotente (rodar de novo não duplica nem altera nada). **Valores simulados, válidos só neste ambiente local**; nenhuma credencial real é usada ou versionada.

| Perfil | E-mail ou identificador | Senha ou chave |
|---|---|---|
| Organizador A | `organizador.a@catraca.test` | `catraca-local-123` |
| Organizador B | `organizador.b@catraca.test` | `catraca-local-123` |
| Participante | `participante@catraca.test` | `catraca-local-123` |
| Parceiro ("Parceiro Demo", ativo) | cabeçalho `X-Api-Key` | `catraca-local-partner-key-2026` |

Organizadores não se cadastram pelo produto. Novos participantes se cadastram em `/register`. Os valores vêm de `CATRACA_SEED_PASSWORD` e `CATRACA_SEED_PARTNER_KEY` (padrões em `docker-compose.yml`); senhas são gravadas só como hash BCrypt e a chave só como SHA-256. Detalhes da seed: [guia operacional](docs/operations/feature-guide.md#seed).

## 6. Como executar os gates

```bash
./scripts/gates.sh       # ou: npm run gates — não precisa do up antes
```

Cria infraestrutura **isolada por execução** (banco de testes efêmero, ambiente completo com porta aleatória, containers de Maven, Node e Playwright), roda os 17 gates, remove tudo o que criou e sai com 0 (aprovado, `Result: PASS`), 1 (falha), 2 (uso), 3 (impedimento) ou 130 (interrompido).

| Gate | Verificação |
|---|---|
| GATE-01 / 02 | configuração, Compose e scripts; ShellCheck |
| GATE-03 | build do backend (`javac -Xlint:all -Werror`) |
| GATE-04 / 05 / 06 | testes unitários, de arquitetura (ArchUnit) e de integração com PostgreSQL real |
| GATE-07 / 08 / 09 / 10 | frontend: `tsc`, oxlint, Vitest + Testing Library, build |
| GATE-11 / 12 / 13 | ambiente efêmero + smoke, autoteste do disparador de concorrência, E2E (Playwright) |
| GATE-14 | higiene: segredos versionados, cartões e senhas em logs |
| GATE-15 | governança: `project-state.json` válido, relatórios de avaliação imutáveis no histórico |
| GATE-16 | concorrência e assíncrono no PostgreSQL real (30 compras × 5 vagas, respostas tardias) |
| GATE-17 | tempos **oficiais** do gateway no ambiente padrão |

Evidências em `artifacts/quality-gates/<execução>/` (`summary.txt`, `summary.json`, logs, JUnit, cobertura, traces). `--profile fast` (~1 min) e `--only=G2,G3` servem só para feedback. A CI ([ci.yml](.github/workflows/ci.yml)) roda o mesmo comando. Catálogo: [quality-gates.md](docs/development/quality-gates.md).

## 7. Como encerrar

```bash
./scripts/down.sh        # ou: npm run down
```

Remove containers e redes do projeto (`docker compose down --remove-orphans`); a porta do produto deixa de responder e nenhum container do projeto continua rodando. **Os dados são preservados** no volume `catraca-<ambiente>_db-data`: subir de novo reaproveita os dados e a seed continua funcionando. Para apagar também os dados: `./scripts/reset.sh --yes` (ou `npm run down:clean`).

## 8. Gateway simulado

O modo padrão (o do avaliador) usa sempre o gateway **simulado**: nenhuma chave, nenhuma rede, nenhum dinheiro real. O resultado depende do final do cartão de 16 dígitos:

| Final do cartão | Resultado | Atraso padrão (brief) | Faixa configurada |
|---|---|---|---|
| `0001` (ex.: `4000000000000001`) | aprovado → Confirmado | 2–5 segundos | 2–4 s |
| `0002` | recusado → Recusado (vaga liberada) | 2–5 segundos | 2–4 s |
| `0003` | aprovado → Confirmado | 30–40 segundos | 30–40 s |
| `0004` | recusado → Recusado (vaga liberada) | 30–40 segundos | 30–40 s |
| outros finais | recusado | 2–5 segundos | 2–4 s |
| fora de 16 dígitos | 422 `invalid_request`, nenhum ingresso criado | — | — |

A faixa rápida de 2–4 s fica dentro dos 2–5 s do brief e garante o `0001` confirmado em até 5 s mesmo com o intervalo de 500 ms do worker. A compra responde na hora (`pending`, a vaga já fica ocupada); o status muda em segundo plano: recarregue "Meus ingressos" ou consulte `GET /api/partner/tickets/{id}`. Os rótulos da interface são Pendente, Confirmado, Recusado, Cancelado e Estornado (`pending`, `confirmed`, `declined`, `cancelled`, `refunded` na API).

> [!WARNING]
> Atrasos reduzidos existem **só** no perfil `test`, usado pelos testes automatizados dos gates. `./scripts/up.sh` nunca o ativa e o `docker-compose.yml` não repassa variáveis de atraso. Use sempre o modo padrão para reproduzir o fluxo oficial.

Como funciona por dentro: [§11.3](#113-como-a-resposta-assíncrona-do-gateway-foi-implementada).

## 9. API de parceiros

Contrato **fixo** do brief. Toda rota exige `X-Api-Key`; sem ela, ou com chave inválida, a resposta é `401 {"error":"unauthorized"}`. IDs são strings (UUID). Detalhe: [as-built §17](docs/architecture/as-built.md#17-contrato-da-api-de-parceiros) e [spec da F04 §20](docs/features/F04-partner-api/spec.md#20-contratos-http).

| Rota | Sucesso | Erros (ordem de verificação) |
|---|---|---|
| `GET /api/partner/events` | 200, array `[{id, name, startsAt, priceCents, availableSeats}]` dos publicados e não cancelados (inclusive esgotados) | 401 |
| `POST /api/partner/events/{eventId}/purchases` `{"buyerEmail","cardNumber"}` | 202 `{ticketId, code, status:"pending"}` | 401 → 422 `invalid_request` → 404 `event_not_available` → 409 `sold_out` |
| `GET /api/partner/tickets/{ticketId}` | 200 `{ticketId, code, eventId, status, checkedIn}`, de qualquer canal | 401, 404 `ticket_not_found` |

```bash
API="http://localhost:8080"                 # ou a porta do seu CATRACA_HTTP_PORT
KEY="catraca-local-partner-key-2026"        # chave local da seed

curl -s -H "X-Api-Key: $KEY" "$API/api/partner/events"

EVENT_ID="<id de um evento publicado da listagem>"
curl -s -w "\nHTTP %{http_code}\n" -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
  -H "X-Api-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"buyerEmail":"ana@example.com","cardNumber":"4000000000000001"}'

TICKET_ID="<ticketId da resposta>"
curl -s -H "X-Api-Key: $KEY" "$API/api/partner/tickets/$TICKET_ID"   # pending → confirmed em até 5 s
```

Os eventos são criados pelos organizadores na interface (não há eventos de exemplo na seed). Compras pela API não se ligam a conta de participante, mas contam na lotação, no painel, no check-in e no cancelamento como as da vitrine. Teste oficial de concorrência (passo 15 do brief, duas rodadas em eventos novos): `npm run eval:concurrency` com o ambiente no ar ([procedimento](docs/features/shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07)). Para um ambiente subido em outra pasta, informe a URL e o `CATRACA_ENV` dele: `npm run eval:concurrency -- --base http://localhost:18080 --env <id>` (banco e log são lidos só para consulta; sem `--env`, essas duas verificações ficam `NOT_RUN`; CT-F04-022).

## 10. Arquitetura

| Camada | Tecnologia (versão real) | Por quê |
|---|---|---|
| Backend | Java 21 + Spring Boot 4.1.3 (Spring JDBC, Flyway 12.4.0, Security, Actuator), Maven Wrapper | transações e locks do banco explícitos; ecossistema maduro para segurança e agendamento |
| Banco | PostgreSQL 17.12 | locks de linha e transações ACID sustentam R07, R10 e R11 sem infraestrutura extra |
| Frontend | React 19.3.1 + TypeScript 7.0.2 + Vite 8.4.0, servido por Nginx 1.30.6 | SPA simples na mesma origem da API (sem CORS) |
| Testes | JUnit Jupiter, ArchUnit 1.5.1, Vitest 5.1.2, Playwright 1.65.1 | integração contra PostgreSQL real, fronteiras verificadas, E2E em container |
| Infra local | Docker Compose v2 | um comando, tudo em containers, ambientes isolados por worktree |

**Estilo:** monólito modular ([ADR-001](docs/adrs/ADR-001-architecture-style.md)), um processo Spring Boot com os módulos `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` e o núcleo `shared`. Os módulos são pacotes do mesmo processo (não microsserviços) e só se chamam pelo pacote `api` uns dos outros (ArchUnit, GATE-05).

```mermaid
flowchart LR
    U["Navegador / curl"] -- "HTTP :8080" --> W["web: Nginx + SPA React"]
    W -- "/api" --> A["api: Spring Boot<br/>REST + worker de pagamentos"]
    A -- "JDBC" --> D[("db: PostgreSQL 17")]
```

Arquitetura implementada completa (C4, implantação, domínio, persistência, estados, transações, segurança, contratos, testes): **[docs/architecture/as-built.md](docs/architecture/as-built.md)**. Arquitetura planejada (Passo 02): [docs/architecture.md](docs/architecture.md). Decisões: [docs/adrs/](docs/adrs/README.md).

## 11. Decisões técnicas

### 11.1 A stack e por quê

Java + Spring Boot com **SQL explícito** (`JdbcClient`, sem JPA) porque a garantia de lotação depende de `SELECT … FOR UPDATE` e de `UPDATE` condicionais que precisam estar visíveis e testáveis no código; **PostgreSQL** como fonte única da verdade (ocupação, receita e indicadores são calculados de `tickets`, sem contadores); **React + Vite** servidos por **Nginx** na mesma origem; **tudo em containers** porque a máquina do avaliador só tem Docker, Git e Node.js. Decisões: [ADR-002](docs/adrs/ADR-002-technology-stack.md), [ADR-003](docs/adrs/ADR-003-data-persistence.md), [ADR-012](docs/adrs/ADR-012-local-infrastructure.md).

### 11.2 Como R07 é garantida sob concorrência

Toda compra (vitrine e API usam o **mesmo** `PurchaseService`) roda **uma** transação curta em `READ COMMITTED`:

1. `SELECT … FROM events WHERE id = ? FOR UPDATE` trava a **linha do evento**. Compras concorrentes do mesmo evento esperam aqui, uma de cada vez; eventos diferentes não se bloqueiam.
2. Com o lock, confere se o evento está publicado e conta `pending + confirmed` daquele evento. Como o lock só é concedido depois do commit da transação anterior, e em `READ COMMITTED` cada comando vê o que já foi commitado, a contagem já inclui o ingresso que a compra anterior acabou de criar.
3. Se `ocupadas >= lotação`, responde `sold_out`; senão insere o ingresso `pending` (a vaga é ocupada aqui) e agenda o pagamento na **mesma** transação, e faz commit.

Verificar a vaga e ocupá-la é atômico em relação às outras compras: duas compras nunca enxergam a mesma última vaga. Edição de lotação e cancelamento travam a mesma linha; o worker de pagamento e o check-in usam lock compartilhado, então nada intercala com a decisão da compra. Não há lock em memória nem contador. Provas: `PurchaseConcurrencyIT` e `PartnerApiConcurrencyIT` no GATE-16; na validação integrada, o comando literal do passo 15 do brief deu `5 202` e `25 409` em E4 e E5 (+5 rodadas iguais) e o painel mostrou 5 confirmados e 0 vagas em ~4 s ([XFV-001 §13](docs/validation/cross-feature/evaluation-001.md#13-resultados-de-concorrência)). Decisão: [ADR-004](docs/adrs/ADR-004-concurrency-control.md); explicação completa: [as-built §10–§11](docs/architecture/as-built.md#10-garantia-de-r07-sob-concorrência).

### 11.3 Como a resposta assíncrona do gateway foi implementada

O gateway não é chamado dentro da transação. Antes dela, a regra simulada classifica o cartão e sorteia o atraso; na transação da compra, junto com o ingresso `pending`, é gravado um registro em `payment_jobs` com o resultado e `due_at = agora + atraso` (outbox no próprio banco). A API responde 202 imediatamente. Um worker (`@Scheduled` a cada 500 ms, dentro do processo da API) pega os jobs vencidos com `FOR UPDATE SKIP LOCKED` e aplica o resultado numa transação curta com `UPDATE tickets … WHERE status = 'pending'`: aprovação → `confirmed`, recusa → `declined` (libera a vaga). Se o ingresso já não está pendente (evento cancelado), o UPDATE não afeta nada e o job termina como `ignored_not_pending`: resposta tardia nunca reativa ingresso. Jobs sobrevivem a reinício. Decisões: [ADR-005](docs/adrs/ADR-005-async-payments.md), [ADR-006](docs/adrs/ADR-006-state-machine.md), [ADR-007](docs/adrs/ADR-007-event-cancellation.md); diagrama de sequência do cancelamento com resposta tardia: [as-built §13](docs/architecture/as-built.md#13-cancelamento-e-respostas-tardias-f06).

### 11.4 Como a avaliação foi isolada do implementador

1. O agente implementador recebe spec, plano e contrato, trabalha na branch `feature/<F>-…` (worktree própria), roda os gates e registra um **commit candidato** e um handoff de implementação.
2. Um **outro** agente, em sessão nova e com contexto vazio (outra thread/sessão do Claude Code), recebe só o pacote de avaliação (feature, branch, commit, contrato), faz checkout do commit exato e executa o contrato, produzindo evidências próprias.
3. O avaliador grava um relatório **novo** `EVAL-<F>-NNN-<data>.md` com data, commit avaliado, ferramenta, modelo, sessão e veredito por item com evidência; nunca corrige código nem altera o contrato.
4. Reprovação volta ao implementador; a correção gera novo candidato e **nova** avaliação de todos os itens, em outro relatório (ex.: F04 tem `-001` a `-003`, F05 tem `-001` a `-004` e a homologação tem `EVAL-HML-001` a `-004`).
5. Relatórios commitados não são alterados: o GATE-15 verifica todo o histórico Git. O arquivo de estado aponta o relatório mais recente e o commit avaliado; a integração é por PR com merge commit.

Protocolo completo: [agent-governance.md §8](docs/development/agent-governance.md#8-protocolo-de-avaliação), [docs/agents/evaluator.md](docs/agents/evaluator.md).

## 12. Mapa de artefatos

| Artefato | Caminho |
|---|---|
| Brief original | [docs/brief.md](docs/brief.md) (e [reconciliação](docs/product/brief-reconciliation.md)) |
| Requisitos | [docs/requirements.md](docs/requirements.md) |
| PRD (features, Provides/Consumes, grafo, waves, critérios individuais e cross-feature, fora de escopo) | [docs/PRD.md](docs/PRD.md) |
| Arquitetura implementada / planejada | [docs/architecture/as-built.md](docs/architecture/as-built.md) / [docs/architecture.md](docs/architecture.md) |
| ADRs | [docs/adrs/README.md](docs/adrs/README.md) |
| Specs, planos e contratos (índice) | [docs/features/README.md](docs/features/README.md) |
| Grafo de dependências e rastreabilidade | [dependency-graph.md](docs/product/dependency-graph.md), [capability-matrix.md](docs/product/capability-matrix.md), [contract-traceability.md](docs/product/contract-traceability.md) |
| Arquivo de estado | [project-state.json](project-state.json) ([guia](docs/development/project-state-guide.md)) |
| Instruções dos agentes | [AGENTS.md](AGENTS.md) (canônico; [CLAUDE.md](CLAUDE.md) aponta para ele), [docs/agents/](docs/agents/) |
| Validação integrada (Passo 18) | [docs/validation/cross-feature/evaluation-001.md](docs/validation/cross-feature/evaluation-001.md) |
| Consolidação documental (Passo 19) | [docs/validation/documentation-consolidation.md](docs/validation/documentation-consolidation.md) |
| Guia operacional por feature | [docs/operations/feature-guide.md](docs/operations/feature-guide.md) |
| Validação do harness (Passo 21), auditoria (Passo 20), hardening e regressão final (Passo 23) | [harness/evaluation-002.md](docs/validation/harness/evaluation-002.md), [audit-001.md](docs/audit/audit-001.md), [hardening-report.md](docs/homologation/hardening-report.md), [final-regression-001.md](docs/homologation/final-regression-001.md) |
| Manifesto da entrega e consolidação (Passo 24.1) | [release-manifest.md](docs/delivery/release-manifest.md), [consolidation-001.md](docs/delivery/consolidation-001.md) |
| Wave paralela W7 (F04 ∥ F05, CHG-012) | [parallel-wave-07.md](docs/development/parallel-wave-07.md), [wave-07-evaluation-001.md](docs/development/evaluations/wave-07-evaluation-001.md), [parallel-wave-07-prs.json](docs/development/evidence/parallel-wave-07-prs.json); PRs [#45](https://github.com/igorblopes/desafio-catraca/pull/45) (CHG-012), [#46](https://github.com/igorblopes/desafio-catraca/pull/46) (F04), [#47](https://github.com/igorblopes/desafio-catraca/pull/47) (F05), [#48](https://github.com/igorblopes/desafio-catraca/pull/48) (registro da wave), [#49](https://github.com/igorblopes/desafio-catraca/pull/49) (correção do foco da F05) |
| Alterações aprovadas e propostas (CHG) | [docs/changes/](docs/changes/) (CHG-008 e CHG-011 estão **propostos**, aguardando o mantenedor) |

| Feature | Spec | Plano | Contrato | Relatórios de avaliação | Handoff de integração |
|---|---|---|---|---|---|
| FND — Fundação e harness | [spec](docs/features/FND-foundation/spec.md) | [plano](docs/features/FND-foundation/plan.md) | [contrato](docs/features/FND-foundation/contract.md) | [EVAL-FND-001](docs/features/FND-foundation/evaluations/EVAL-FND-001-20261129.md), [EVAL-FND-002](docs/features/FND-foundation/evaluations/EVAL-FND-002-20261201.md) (mais recente) | [handoff](docs/features/FND-foundation/handoff.md) |
| F01 — Identidade | [spec](docs/features/F01-identity/spec.md) | [plano](docs/features/F01-identity/plan.md) | [contrato](docs/features/F01-identity/contract.md) | [EVAL-F01-001](docs/features/F01-identity/evaluations/EVAL-F01-001-20261129.md) | [handoff](docs/features/F01-identity/handoff.md) |
| F02 — Eventos e vitrine | [spec](docs/features/F02-events/spec.md) | [plano](docs/features/F02-events/plan.md) | [contrato](docs/features/F02-events/contract.md) | [EVAL-F02-001](docs/features/F02-events/evaluations/EVAL-F02-001-20261129.md) | [handoff](docs/features/F02-events/handoff.md) |
| F03 — Compras e pagamentos | [spec](docs/features/F03-purchases/spec.md) | [plano](docs/features/F03-purchases/plan.md) | [contrato](docs/features/F03-purchases/contract.md) | [EVAL-F03-001](docs/features/F03-purchases/evaluations/EVAL-F03-001-20261129.md) | [handoff](docs/features/F03-purchases/handoff.md) |
| F04 — API de parceiros | [spec](docs/features/F04-partner-api/spec.md) | [plano](docs/features/F04-partner-api/plan.md) | [contrato](docs/features/F04-partner-api/contract.md) | [EVAL-F04-001](docs/features/F04-partner-api/evaluations/EVAL-F04-001-20261129.md), [EVAL-F04-002](docs/features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md), [EVAL-F04-003](docs/features/F04-partner-api/evaluations/EVAL-F04-003-20261208.md) (mais recente, W7) | [handoff](docs/features/F04-partner-api/handoff.md) |
| F05 — Check-in | [spec](docs/features/F05-check-in/spec.md) | [plano](docs/features/F05-check-in/plan.md) | [contrato](docs/features/F05-check-in/contract.md) | [EVAL-F05-001](docs/features/F05-check-in/evaluations/EVAL-F05-001-20261130.md), [EVAL-F05-002](docs/features/F05-check-in/evaluations/EVAL-F05-002-20261130.md), [EVAL-F05-003](docs/features/F05-check-in/evaluations/EVAL-F05-003-20261208.md) (W7), [EVAL-F05-004](docs/features/F05-check-in/evaluations/EVAL-F05-004-20261208.md) (mais recente, correção do foco) | [handoff](docs/features/F05-check-in/handoff.md) |
| F06 — Cancelamento e estornos | [spec](docs/features/F06-cancellation/spec.md) | [plano](docs/features/F06-cancellation/plan.md) | [contrato](docs/features/F06-cancellation/contract.md) | [EVAL-F06-001](docs/features/F06-cancellation/evaluations/EVAL-F06-001-20261130.md) | [handoff](docs/features/F06-cancellation/handoff.md) |
| F07 — Painel | [spec](docs/features/F07-dashboard/spec.md) | [plano](docs/features/F07-dashboard/plan.md) | [contrato](docs/features/F07-dashboard/contract.md) | [EVAL-F07-001](docs/features/F07-dashboard/evaluations/EVAL-F07-001-20261130.md) | [handoff](docs/features/F07-dashboard/handoff.md) (registrado no Passo 20.2) |
| HML — Homologação (transversal) | — | — | [contrato](docs/features/HML-homologation/contract.md) | [EVAL-HML-001](docs/features/HML-homologation/evaluations/EVAL-HML-001-20261130.md) (IC-W4), [EVAL-HML-002](docs/features/HML-homologation/evaluations/EVAL-HML-002-20261201.md), [EVAL-HML-003](docs/features/HML-homologation/evaluations/EVAL-HML-003-20261201.md), [EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md) (mais recente: 18 passos do brief PASS, contrato HML reprovado em itens de governança); todas REPROVADAS no contrato HML | — |

A F07 não teve PR próprio da branch `feature/F07-dashboard`: os commits da feature (candidato `cf98056`) entraram na `main` pelo [PR #31](https://github.com/igorblopes/desafio-catraca/pull/31), cuja branch `docs/f07-eval-001` continha os commits da feature e o relatório EVAL-F07-001 (merge `a8c3c0f`); ver o [handoff da F07](docs/features/F07-dashboard/handoff.md).

Cada pasta de feature também tem `handoffs/` (implementação e avaliação) e `evaluations/requests/` e `evaluations/evidence/` (pedidos e evidências de cada avaliação).

## 13. Wave paralela

### 13.1 Wave W7 — F04 ∥ F05 em paralelo (comprovada)

> **O que foi paralelizado na última rodada.** A W7 executou em paralelo as features **F04 (API de parceiros) e F05 (check-in)**, que no PRD pertencem **ambas à wave W4** ([PRD §23–§24](docs/PRD.md#24-estratégia-de-paralelização)). A F06 (wave W5) e a F07 (wave W6) **não** fizeram parte da W7: nenhum commit dos PRs #46 e #47 toca `docs/features/F06-*` nem o módulo de cancelamento. A sobreposição é comprovada pelos horários reais dos commits (UTC; no horário de Brasília, −03:00, de 18:45 a 19:37 de 08/12): F04 de 21:45:52Z a 22:28:50Z e F05 de 21:45:54Z a 22:37:56Z, ou seja, as duas branches estiveram em trabalho ao mesmo tempo por cerca de 43 minutos. Foram executadas por uma única sessão de agente que alternou entre as duas worktrees (registrado em HO-F04-003, HO-F05-003 e [parallel-wave-07.md](docs/development/parallel-wave-07.md) §2; observação D-3 do [EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md)).

Aprovada pelo mantenedor no [CHG-012](docs/changes/CHG-012-parallel-wave-w7.md) (supersede o CHG-009). F04 (`eval:concurrency --env`, AC-F04-017) e F05 (código verificado e foco no campo após o check-in, AC-F05-014) partiram do **mesmo commit** (`wave-7-start` = `ce01cfc`), cada uma na própria branch e worktree (`feature/F04-eval-env` em `../catraca-w7-f04`, `feature/F05-checkin-feedback` em `../catraca-w7-f05`), com testes, avaliação independente (EVAL-F04-003 e EVAL-F05-003, APROVADAS) e PR próprios. Os dois PRs foram abertos logo após o primeiro commit de cada branch; nenhum foi integrado antes de os dois estarem abertos. Integração por merge commit (F04, depois F05) sem conflito; gates completos verdes na `main` integrada `9eccdff`.

| Feature | Pull Request | Primeiro commit do PR | Último commit do PR | Merge na `main` |
|---|---|---|---|---|
| F04 — API de parceiros | [#46](https://github.com/igorblopes/desafio-catraca/pull/46) | `24c13ff` 2026-12-08T21:45:52Z | `6ecda11` 2026-12-08T22:28:50Z | `b5cc61b` |
| F05 — Check-in | [#47](https://github.com/igorblopes/desafio-catraca/pull/47) | `e7fa5dc` 2026-12-08T21:45:54Z | `55c310b` 2026-12-08T22:37:56Z | `9eccdff` |

**Resultado da prova do brief** (lista de commits dos PRs no GitHub): `first(F04) < last(F05)` e `first(F05) < last(F04)` são **verdadeiros**. **Paralelismo comprovado.** Evidência: `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=46 --pr F05=47` → [parallel-wave-07-prs.json](docs/development/evidence/parallel-wave-07-prs.json). Registro: [parallel-wave-07.md](docs/development/parallel-wave-07.md); avaliação independente da wave: [wave-07-evaluation-001.md](docs/development/evaluations/wave-07-evaluation-001.md) (APROVADA). Com isso o impedimento BLK-006 foi resolvido; o registro da W4, abaixo, não muda. Registro da wave: [#48](https://github.com/igorblopes/desafio-catraca/pull/48). Depois dela, a CI expôs uma corrida no teste de foco do CT-F05-013 (foco devolvido num `useEffect`); a correção (`useLayoutEffect` + teste de regressão) entrou pelo [#49](https://github.com/igorblopes/desafio-catraca/pull/49) com nova avaliação independente [EVAL-F05-004](docs/features/F05-check-in/evaluations/EVAL-F05-004-20261208.md) (APROVADA).

### 13.2 Wave W4 — planejada em paralelo, executada em sequência

A wave **W4** reúne **F04 (API de parceiros)** e **F05 (check-in)**, planejadas para partir do mesmo commit da `main` (tag `wave-3-done`, `a55a473`), cada uma na própria branch, worktree, sessão de agente, ambiente Compose, avaliação e PR. **Na prática a execução foi sequencial:** a branch da F04 avançou por fast-forward até `b354484` (só documentos e estado) e recebeu seu primeiro commit (`7a2ff75`) às 22:01Z de 29/11; a F04 foi integrada pelo PR #18 (merge `1149585`, 22:31Z). A branch da F05 avançou por fast-forward até `452ce15`, que **já contém a F04 integrada** (e o EVAL-F04-001 e o PR #20), e só então recebeu seu primeiro commit (`0f88384`, 23:58Z). Por isso a integração da F05 (PR #21, merge `3a3efe6`) não teve conflito com a F04. Registro detalhado: [parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md) §2 e §5; verificação: `git log -1 --format=%P 0f88384` = `452ce15` e `git merge-base --is-ancestor 1149585 452ce15` verdadeiro.

| Feature | Pull Request | Primeiro commit do PR | Último commit do PR | Merge na `main` |
|---|---|---|---|---|
| F04 — API de parceiros | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) | `7a2ff75` 2026-11-29T22:01:23Z | `78d5cd3` 2026-11-29T22:19:25Z | `1149585` |
| F05 — Check-in | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) | `0f88384` 2026-11-29T23:58:23Z | `b98a07b` 2026-11-30T10:16:28Z | `3a3efe6` |

**Resultado da prova do brief** (primeiro commit de cada PR anterior ao último commit do outro, pela lista de commits dos PRs no GitHub): `first(F04) < last(F05)` é verdadeiro, mas `first(F05) < last(F04)` é **falso**. **O paralelismo não está comprovado** (impedimento BLK-006; checkpoint IC-W4 reprovado em [EVAL-HML-001](docs/features/HML-homologation/evaluations/EVAL-HML-001-20261130.md)). Nenhuma data foi alterada e nenhum commit artificial foi criado. Decisão do mantenedor: a não conformidade fica registrada na entrega ([CHG-009](docs/changes/CHG-009-parallel-wave-w7.md)). Evidência: `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21` → [parallel-wave-04-prs.json](docs/development/evidence/parallel-wave-04-prs.json). Documentos: [parallel-wave-04.md](docs/development/parallel-wave-04.md), [parallel-wave-04-evidence.md](docs/development/parallel-wave-04-evidence.md), [parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md).

## 14. Testes e avaliação

- **Testes automatizados** (rodam no `./scripts/gates.sh`): unitários e ArchUnit; integração contra PostgreSQL real (serviços, HTTP, contrato literal da API, esquema, seed); concorrência e assíncrono (30 × 5, vitrine × API, cancelamento × compras/check-ins/pagamentos, respostas tardias); frontend (Vitest); E2E Playwright das jornadas F01–F07 (F06 e F07 com os tempos oficiais do gateway); tempos oficiais do gateway; governança. Última execução completa registrada: 17/17 gates, 560 testes backend, 99 frontend, 29 E2E, 0 falhas ([XFV-001 §18](docs/validation/cross-feature/evaluation-001.md#18-testes-de-regressão-e-quality-gates-etapas-742-e-743)). Estratégia: [as-built §19](docs/architecture/as-built.md#19-estratégia-de-testes), [testing-guide.md](docs/development/testing-guide.md).
- **Contratos de avaliação:** cada feature tem itens `CT-<F>-NNN` verificáveis por comando ou efeito observável, mapeados aos critérios do PRD e aos critérios cross-feature ([features/README](docs/features/README.md)).
- **Relatórios independentes:** ver a tabela da [§12](#12-mapa-de-artefatos); o mais recente de cada feature está **APROVADA**.
- **Validação integrada:** [XFV-001](docs/validation/cross-feature/evaluation-001.md) exercitou os 65 critérios cross-feature na `main` com as sete features.
- **Homologação** (fluxo oficial do avaliador a partir de clone limpo): [EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md) na `main` `886db84` (2026-12-09, Linux, avaliador de contexto separado): **18/18 passos do brief PASS**, gates 17/17; contrato HML **reprovado** por itens de governança (CT-HML-001, 003, 008 FAIL; 002 BLOCKED). Anteriores: EVAL-HML-001 a -003, todas reprovadas. Ver §16.

## 15. Fora de escopo

Do brief: deploy e qualquer ambiente além do local; gateway de pagamento real, e-mail e notificações; app mobile e qualidade visual; cadastro de organizador pelo produto; mais de um ingresso por compra, mapa de assentos, cancelamento ou transferência de ingresso pelo participante; atualização em tempo real (recarregar a página basta); fuso horário (as datas são gravadas e devolvidas em UTC). Detalhe: [PRD §8](docs/PRD.md#8-fora-de-escopo).

## 16. Limitações conhecidas

**Critérios do brief:** todos atendidos na `main` `886db84`. O [EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md) passou nos 18 passos do fluxo oficial (clone limpo, tempos oficiais, gates 17/17), e a reauditoria de conformidade de 2026-12-09 chegou ao mesmo resultado. O paralelismo foi comprovado pela W7 (F04 ∥ F05, [§13.1](#131-wave-w7--f04--f05-em-paralelo-comprovada)); a W4 original continua registrada como sequencial ([§13.2](#132-wave-w4--planejada-em-paralelo-executada-em-sequência)).

**Itens do contrato interno de homologação (HML) ainda não aprovados** (critérios de engenharia AC-ENG do PRD, mais rigorosos que o brief; nenhum é falha de produto). Checkpoint HML em [project-state.json](project-state.json): `FAILED`, commit `886db84`, evidência EVAL-HML-004.

| Item | Situação no EVAL-HML-004 | Encaminhamento |
|---|---|---|
| CT-HML-001 matriz de rastreabilidade | FAIL: a [matriz](docs/product/contract-traceability.md) não tinha AC-F04-017 nem AC-F05-014 (criados pelo CHG-012) | matriz corrigida depois da avaliação (2026-12-09); vale para a próxima homologação |
| CT-HML-002 separação de contexto | BLOCKED: os handoffs de implementação não registram o ID da sessão do implementador; todos os relatórios têm `independentContext: yes` | não corrigível retroativamente |
| CT-HML-003 evidências citadas | FAIL: o EVAL-F04-002 (imutável) cita `gates-console.log`, que nunca foi versionado ([CHG-011](docs/changes/CHG-011-f04-missing-gates-console-evidence.md), proposto); o relatório mais recente da F04 é o EVAL-F04-003, com evidências completas | decisão do mantenedor sobre o CHG-011 |
| CT-HML-008 estado final | FAIL: `validate-state.mjs --final` = 1 porque IC-W4 e HML estão `FAILED` e o BLK-003 (proteção da `main`) está aberto; o CHG-012 manda manter o IC-W4 da W4 como `FAILED`, o que o `--final` não aceita (divergência D-2) | decisão do mantenedor (como o IC-W4 reflete a W7; BLK-003) |
| Contrato HML × W7 | o contrato ainda cita `wave-3-done`; o avaliador aplicou CT-HML-005..007 à W7 (PASS) e registrou a divergência D-1 | CHG para atualizar o contrato HML à W7 |

**Pendências de governança e documentação:** proteção da `main` no GitHub não configurada (BLK-003); os critérios cross-feature não citam R03, R05, R06 e R08 na coluna "Regras" (cobertas por critérios individuais; correção proposta em [CHG-008](docs/changes/CHG-008-xac-rule-citations.md), aguardando o mantenedor); o resumo do `gates.sh` lista como "PLANNED" suítes que já existem (texto informativo no script, `scripts/gates.sh` linha 135; não alterado no Passo 20.2 por ser código do harness).

**Plataformas não validadas:** os scripts foram executados no Windows (Git Bash) e em Linux; **não** foram executados num macOS real nem numa distribuição WSL 2 de usuário ([local-environment.md §20](docs/development/local-environment.md#20-limitações-atuais)). Os pré-requisitos da §2 descrevem as plataformas suportadas pelo projeto, não plataformas testadas.

**Limitações aceitáveis do MVP (trade-offs):** sessões ficam na memória do backend (reiniciar o `api` exige novo login; as contas permanecem); sem rate limiting, cookie sem `Secure` (ambiente HTTP local); sem atualização em tempo real; o painel limita "Vagas disponíveis" a zero com `greatest(…, 0)`, que só difere da fórmula do brief num estado de sobrevenda que o produto impede. Lista completa com categorias: [as-built §23](docs/architecture/as-built.md#23-limitações-e-dívida-técnica) e [relatório de consolidação](docs/validation/documentation-consolidation.md).
