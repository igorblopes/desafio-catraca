# Validação do harness em clone limpo — HARNESS-EVAL-002 (reavaliação do Passo 21, Passo 23.2)

> Relatório **novo e imutável** da revalidação do harness do Catraca a partir de um clone real da `main`, depois das correções do Passo 21.2 (F-H21-01, PR #39) e do Passo 23.1 (PR #41). Não substitui os relatórios `EVAL-*` nem a homologação ([EVAL-HML-003](../../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md)). Evidências em [evaluation-002/](evaluation-002/). O [evaluation-001](evaluation-001.md) foi só referência: nenhuma evidência dele foi reaproveitada. **Este relatório não declara o produto homologado.**

## 1. Identificação

| Campo | Informação |
|---|---|
| Identificador | HARNESS-EVAL-002 |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch | `main` |
| **SHA avaliado** | `1690765a267037550c89bb1a44980b08cce449ff` (merge do PR #41, 2026-12-01T12:17:34Z) |
| SHA avaliado anteriormente | `43709e3a68844cf9c8715d3ddaaa414c2712e317` (evaluation-001, REPROVADO por F-H21-01) |
| SHA que registra este relatório | commit posterior na branch `docs/p23-2-final-regression` (base `1690765`); distinto do SHA avaliado |
| Data | 2026-12-01, 12:23Z – 12:44Z |
| Ferramenta / modelo | Claude Code (app desktop, Remote Control na máquina do mantenedor) / `claude-opus-5-5` |
| Sessão | `e4c784ba-b279-4c0c-bff9-394511f5c852`; sessão nova, sem participação em nenhuma implementação nem nas correções dos Passos 21.2 e 23.1 |
| Ambiente | clone novo `D:\Projetos\Fullcycle\catraca-p232-harness\` (pasta inexistente antes), fora da pasta de desenvolvimento |
| Sistema | Windows 11 Pro 10.0.26300, Git Bash (MINGW64); Docker Engine 29.9.2 (Docker Desktop, backend WSL 2), Compose v5.6.1; Git 2.55.0.windows.2; Node v26.13.0 |

## 2. Resumo

Mudanças operacionais desde o evaluation-001 (`git diff --stat 43709e3 1690765 -- backend frontend tests scripts docker-compose.yml`): só `SecurityConfiguration.java` (cadeia de parceiros) e o teste novo `PartnerChainSessionIT.java`; o PR #41 mudou só documentação, estado e o modo do `repro.sh` (`regression/6.1-diff-audit.txt`). Clone, subida, seed, web, API, gateway nos tempos oficiais, smoke pelos dois canais, **gates 17/17 com o produto no ar**, encerramento, portas, nova subida e idempotência da seed funcionaram sem intervenção manual. A falha F-H21-01 não se repetiu (GATE-13 29/29). Continua BLOCKED só a execução em Linux/macOS/WSL 2 de usuário (HARNESS-015).

**Veredito: HARNESS APROVADO COM RESSALVA DE PLATAFORMA** — todos os itens executáveis em PASS; HARNESS-015 BLOCKED (§6). Como o brief exige máquina Linux/macOS, a ressalva não pode ser convertida em aprovação plena por esta sessão.

## 3. Isolamento

| Aspecto | Alcançado |
|---|---|
| Máquina | a mesma do desenvolvimento (não é máquina limpa) |
| Código | `git clone --branch main` real do GitHub (`clone/clone.txt`) |
| Projeto Compose / volume | novos: `catraca-catraca-p232-harness`, volume inexistente antes (`inventory/before-up.txt`) |
| Variáveis | nenhuma `CATRACA_*`, `POSTGRES_*`, `SPRING_*`, `COMPOSE_*`, `DOCKER_*` no shell; nenhum `.env` |
| Cache de build | aquecido (imagens base e camadas do BuildKit já existiam) |

## 4. Execução

| Etapa | Comando | Resultado | Evidência |
|---|---|---|---|
| Clone | `git clone --branch main …` | `1690765…`, árvore limpa | `clone/clone.txt` |
| 1ª subida | `./scripts/up.sh` | código 0, `READY` em 31 s; migration 1.001; seed `status=OK` | `up-1/up-output.txt` |
| Banco | `db-sql.sh` | 6 tabelas, 31 constraints, 3 contas com perfis corretos, 1 parceiro ativo com hash de 64 hex | `db/db-up1.txt` |
| Seed / API / web | script próprio `p232-check.mjs seed` | 3 logins 200 com papéis corretos; senha errada 401; parceiro com chave 200, sem chave e chave inválida `401 {"error":"unauthorized"}`; `/api/health` UP; `/` 200 `text/html` com `id="root"` | `seed/seed-up1.*` |
| Smoke (8.19/8.20) | `p232-check.mjs smoke` | evento novo (lotação 2, R$ 100,00) publicado e visível na vitrine e na API; B recebe 404 no evento e no painel de A; vitrine 0001 → `confirmed` em 2,9 s e em "Meus ingressos"; API 0001 202 → `confirmed` em 3,0 s; painel 2/0/0/0, receita 20000, estornados 0; 3ª compra 409 `sold_out` | `smoke/smoke-up1.*` |
| Gateway simulado | `p232-check.mjs gateway` + `payment_jobs` | modo `simulated`, perfis `default,seed`, nenhuma variável de atraso nem chave de pagamento; 0001 confirmado 2,3 s; 0002 recusado 3,8 s; 0009 recusado 3,4 s; 0003 confirmado 31,4 s; 0004 recusado 39,3 s; atrasos agendados 2,11/3,59/2,96/31,11/39,16 s; 9 dígitos → 422 `invalid_request` | `smoke/gateway*`, `smoke/payment-jobs.txt` |
| **Gates** | `./scripts/gates.sh`, produto no ar | **código 0**, execução `20261201t123443z-3208f3`, 445 s, 17/17 PASS: 277 unit, 35 ArchUnit, 251 integração, 35 concorrência/assíncrono, 99 frontend, **29/29 E2E**, GATE-17 10/10 | `gates-1/` |
| Isolamento dos gates | contagens antes/depois | produto intacto (3/2/7/1 antes e depois), 0 redes e 0 volumes `gates` restantes, `git status` vazio | `gates-1/main-db-*-gates.txt` |
| Encerramento | `./scripts/down.sh` | código 0 em 7 s; 3 containers e 2 redes removidos; volume preservado (por design) | `down/` |
| Portas / containers | `netstat`, `curl`, `docker ps -a` | nada em LISTENING na 8080; `/`, `/api/health`, `/api/partner/events` sem resposta (curl 28, igual ao controle numa porta nunca usada); nenhum container do projeto | `down/after-down.txt` |
| 2ª subida | `./scripts/up.sh` | código 0 em 23 s; `No migration necessary`; `users_created=0 partner_created=false`; 0 ERROR/WARN no log | `up-2/` |
| Seed após reinício | logins + `seed.sh` | 3 logins 200; parceiro 200; contagens iguais antes e depois do `seed.sh` (3 users, 1 parceiro, 2 eventos, 7 ingressos, 4 confirmados); nenhum e-mail duplicado; dados do 1º ciclo preservados | `seed-idempotency/` |
| Smoke após reinício | `p232-check.mjs smoke` | vitrine 2,6 s, API 4,0 s, painel 2/0/0/0/20000/0, 409 na 3ª | `smoke/smoke-up2.*` |
| Encerramento repetido | `down.sh` 2× | ambos 0; o 2º informa "já está encerrado"; 8080 sem resposta; `git status` vazio | `final/down-twice.txt` |
| CI | API do GitHub | `ci` na `main` @ `1690765`: success (12:17:37Z–12:25:10Z); PR #41 @ `255e1bc`: success, **mas concluída às 12:24:23Z, depois do merge (12:17:34Z)**; `main` sem proteção | `ci/` |

## 5. Matriz

| ID | Critério | Veredito |
|---|---|---|
| HARNESS-001 | clone limpo | PASS |
| HARNESS-002 | subida em um comando | PASS |
| HARNESS-003 | persistência e migrations | PASS |
| HARNESS-004 | seed (A, B, participante, parceiro) | PASS |
| HARNESS-005 | aplicação web | PASS (HTTP; navegação pela interface coberta na homologação EVAL-HML-003) |
| HARNESS-006 | API e autenticação | PASS |
| HARNESS-007 | gateway simulado padrão | PASS |
| HARNESS-008 | gates em um comando, passando na `main` | PASS |
| HARNESS-009 | nenhum container após o down | PASS |
| HARNESS-010 | nenhuma porta respondendo | PASS |
| HARNESS-011 | nova subida sem erros | PASS |
| HARNESS-012 | idempotência da seed | PASS |
| HARNESS-013 | AGENTS.md | PASS (§1 e §9 coerentes com o estado e com os scripts do SHA) |
| HARNESS-014 | nenhum runtime adicional no host | PASS (só Docker, Git, Node, Bash) |
| HARNESS-015 | execução em Linux/macOS/WSL 2 de usuário | **BLOCKED** (só Windows + Git Bash; `wsl -l -v` lista só `docker-desktop`) |
| HARNESS-016 | smoke de compra | PASS |
| HARNESS-017 | smoke de integração | PASS |
| HARNESS-018 | README coerente com os comandos | PASS |
| HARNESS-019 | isolamento dos gates | PASS |

## 6. Limitações

- HARNESS-015 BLOCKED (plataforma), como no evaluation-001.
- Mesma máquina do desenvolvimento, cache de build aquecido; não houve rodada com segundo clone sem cache (complementar, NOT_RUN).
- Gates rodados uma vez nesta etapa no SHA avaliado; houve outras duas execuções verdes simultâneas no candidato `8035afa` (código idêntico) no EVAL-FND-002 e uma na homologação (EVAL-HML-003, passo 17).

## 7. Veredito

**HARNESS APROVADO COM RESSALVA DE PLATAFORMA (HARNESS-015 BLOCKED).** F-H21-01 (motivo da reprovação anterior) não se reproduziu: GATE-13 29/29 e a chamada de parceiro com cookie de pessoa não troca mais a sessão (EVAL-FND-002 §10).
