# Catraca — Guia de testes

> Como os testes do Catraca são escritos, organizados, executados e transformados em evidência. É a **operacionalização** da estratégia do Passo 02 ([architecture/testing-strategy.md](../architecture/testing-strategy.md), [ADR-011](../adrs/ADR-011-testing-strategy.md)): o *porquê* e os cenários de risco ficam lá; aqui ficam ferramentas, pastas, convenções, comandos e regras de uso. Catálogo dos gates: [quality-gates.md](quality-gates.md). Planejamento por feature: [test-strategy-matrix.md](test-strategy-matrix.md).

| Campo | Valor |
|---|---|
| Versão | 0.1.0 (Passo 07, 2026-11-29) |
| Situação | Infraestrutura de testes implementada e validada sobre a baseline (sem regras de negócio). ADR-011 aceito ([CHG-001](../changes/CHG-001-accept-adrs.md)); os testes da fundação estão na branch `feature/FND-foundation`, aguardando avaliação. |
| Comando oficial | `./scripts/gates.sh` (ou `npm run gates`) |

---

## 1. Objetivo

Dar a cada agente (implementador e avaliador) a mesma forma de provar comportamento, com resultado objetivo e reproduzível, sem depender da autoavaliação de quem implementou. Os testes de negócio entram com as features (W0–W6); esta versão entrega a infraestrutura, os gates e testes reais **da baseline**.

## 2. Estratégia global de testes

Níveis, ferramenta, local e participação nos gates. "Hoje" descreve o que existe de fato nesta versão.

| Nível | Objetivo | Ferramenta | Onde | Infra | Dados | Isolamento | Quando roda | Evidência | Gate | Hoje |
|---|---|---|---|---|---|---|---|---|---|---|
| Unitário | Regras puras, invariantes, máquina de estados, dinheiro, validações | JUnit 6 (Jupiter), AssertJ, Mockito | `backend/src/test/java/**/*Test.java` | nenhuma | criados no teste | sem estado compartilhado | a cada mudança (`gates:fast`) e no full | JUnit XML (Surefire) | GATE-04 | 11 testes (seed, smoke do contexto, utilitário de concorrência) |
| Componente (frontend) | Componentes e telas pelo que o usuário percebe | Vitest + React Testing Library + jsdom | `frontend/src/**/*.test.tsx` | nenhuma (container sem rede) | props/fixtures locais | `cleanup` após cada teste | idem | JUnit XML + cobertura v8 | GATE-09 | 2 testes (página da fundação) |
| Integração | Componentes reais colaborando (Spring + PostgreSQL + HTTP) | Spring Boot Test, Failsafe | `backend/src/test/java/**/*IT.java` | `db-test` (PostgreSQL 17 efêmero) | criados pelo teste | schema/banco próprios (§17) | full | JUnit XML (Failsafe) | GATE-06 | 9 testes |
| Persistência | Constraints, transações, locks | idem, contra PostgreSQL real | idem | `db-test` | idem | idem | full | idem | GATE-06 | infraestrutura + isolamento; esquema de negócio é da FND |
| Contrato HTTP | Status, cabeçalhos, JSON, códigos de erro, precedência | `java.net.http.HttpClient` contra servidor real (`RANDOM_PORT`) | `*IT.java` | `db-test` | idem | idem | full | JUnit XML + corpos | GATE-06 | endpoints técnicos (health, 404 JSON) |
| Arquitetura | Fronteiras e grafo de módulos | ArchUnit 1.5.1 | `backend/src/test/java/br/com/catraca/architecture/` | nenhuma | fixtures de prova negativa | — | a cada mudança e no full | JUnit XML | GATE-05 | ARCH-00..04 + 6 autotestes |
| Concorrência | Operações simultâneas (R07, INV-010...) | `ConcurrentExecution` (Java) e `http-burst.mjs` (HTTP) | `support/concurrency/`, `tests/concurrency/` | PostgreSQL real / ambiente completo | por rodada | schema ou evento novo por rodada | full (gate CONC planejado) | JUnit XML, JSON da rajada | GATE-06 / GATE-12 (autotestes) | utilitários prontos e validados; CONC-01..06 planejados |
| Assíncrono | Pagamento, respostas tardias, prazos | polling com prazo (Awaitility a partir da F03) | `*IT.java` | `db-test` + perfil `test` | idem | idem | full | JUnit XML com tempos | futuro | planejado (F03) |
| Segurança | Autenticação, autorização, isolamento de dados | Spring Boot Test + HTTP real | `*IT.java` | `db-test` | identidades criadas por fixture | idem | full | JUnit XML + corpos | GATE-06 | planejado (F01/F02) |
| E2E | Jornadas no navegador | Playwright 1.65.1 (container oficial) | `tests/e2e/specs/` | ambiente efêmero completo | criados pela jornada | ambiente próprio da execução | full | JUnit XML, HTML, trace/screenshot/vídeo de falha | GATE-13 | 3 testes de smoke |
| Cross-feature | Regras com features integradas | IT + E2E + scripts HTTP | junto do contrato responsável | ambiente integrado | fixtures + seed | idem | a partir da W2 | idem | GATE-06/13 | planejado (§15) |
| Smoke | Disponibilidade e integridade básica | Bash (`tests/infrastructure/smoke.sh`) | `tests/infrastructure/` | ambiente efêmero | — | projeto Compose próprio | full | saída PASS/FAIL | GATE-11 | 19 verificações |

**Três ritmos:**

| Ritmo | Comando | Para quê |
|---|---|---|
| Desenvolvimento rápido | `npm run gates:fast` ou um teste específico (§23) | feedback em ~1 min, sem banco nem ambiente |
| Verificação completa | `./scripts/gates.sh` | obrigatória antes de pedir avaliação, abrir PR e fazer merge |
| Homologação final | fluxo oficial do avaliador na `main` ([HML](../features/HML-homologation/contract.md)) | independente dos gates; tempos oficiais |

## 3. Ferramentas utilizadas

| Ferramenta | Versão | Onde roda | Por que esta |
|---|---|---|---|
| JUnit Jupiter / Platform | 6.0.3 (BOM do Spring Boot 4.1.3) | container `backend-tests` | padrão da stack |
| AssertJ, Mockito | BOM do Spring Boot | idem | já vêm no `spring-boot-starter-test` |
| Spring Boot Test | 4.1.3 | idem | contexto real, servidor em porta aleatória |
| Maven Surefire / Failsafe | 3.5.6 (BOM) | idem | unitários (`*Test`) e integração (`*IT`) separados |
| ArchUnit | 1.5.1 | idem | regras explícitas (ADR-011; Spring Modulith rejeitado) |
| JaCoCo | 0.8.16 | idem | cobertura do backend (informativa) |
| PostgreSQL | 17.12-alpine | container `db-test` | mesmo banco e versão do produto |
| Vitest + @vitest/coverage-v8 | 5.1.2 | container `frontend-tests` | integrado ao Vite 8 |
| React Testing Library / jest-dom / dom | 16.3.3 / 8.0.0 / 10.4.2 | idem | testes pelo comportamento observável |
| jsdom | 31.0.1 | idem | ambiente DOM |
| TypeScript (tsc) | 7.0.2 | idem | type checking |
| oxlint | 1.94.0 | idem | lint aprovado no Passo 05 (não ESLint, §24) |
| Playwright | 1.65.1 (imagem `mcr.microsoft.com/playwright:v1.65.1-noble`) | container | E2E sem instalar navegador |
| ShellCheck | 0.11.0 (`koalaman/shellcheck-alpine`) | container | análise estática dos scripts |
| Node.js | LTS do host (≥ 24) | host | requisito do ambiente oficial; relatórios e `http-burst.mjs` |

**Não adotadas (e por quê):** Testcontainers (ADR-011 escolheu `db-test`: sem socket do Docker dentro de containers); REST Assured (o `HttpClient` do JDK cobre os testes HTTP sem dependência a mais); Awaitility (entra com o primeiro teste assíncrono real, na F03); ESLint/Prettier (o scaffold usa oxlint; formatação obrigatória não foi aprovada); Checkstyle/SpotBugs/hadolint (não aprovados nos ADRs; a análise estática do backend é o `javac -Xlint:all -Werror`).

## 4. Organização dos testes

```text
backend/src/test/java/br/com/catraca/
├── architecture/              # ArchUnit: regras, testes e fixtures de prova negativa
├── support/
│   ├── concurrency/           # ConcurrentExecution (+ testes)
│   └── integration/           # @IntegrationTest, TestDatabaseGuard, IsolatedSchema (+ TestIsolationIT)
├── shared/seed/               # testes do módulo shared (espelham o pacote de produção)
├── <módulo>/...               # testes de cada módulo, no mesmo pacote do código (F01–F07)
├── CatracaApplicationSmokeTest.java
└── ApplicationInfrastructureIT.java
backend/src/test/resources/archunit.properties
frontend/src/**/*.test.tsx     # ao lado do componente
frontend/src/test/setup.ts     # setup comum (jest-dom + cleanup)
tests/
├── infrastructure/            # smoke.sh, lifecycle.sh, isolation.sh (Passo 06)
├── concurrency/http-burst.mjs # rajada HTTP (base de CONC-01/02)
└── e2e/                       # projeto Playwright (package.json próprio, Dockerfile)
```

Uma estrutura por tipo de teste. Pastas futuras (`tests/cross-feature/`, fixtures de negócio) só serão criadas junto com o primeiro teste real que as use.

## 5. Convenções

| Item | Convenção |
|---|---|
| Classe de teste unitário | `<ClasseTestada>Test` no mesmo pacote |
| Classe de integração | `<Assunto>IT` + `@IntegrationTest` |
| Arquivo frontend | `<Componente>.test.tsx` ao lado do componente |
| Spec E2E | `tests/e2e/specs/<feature>.<jornada>.spec.ts` |
| Identificador do cenário | começa o nome exibido: `@DisplayName("[CT-F04-003] ...")`, `it('[FE-UT-01] ...')`, `test('[E2E-SMK-01] ...')` |
| Referências | use o ID do contrato (`CT-*`) quando o teste cobre um item; o ID do critério (`AC-*`, `XAC-*`, `INV-*`, `R07`) no `@DisplayName` ou Javadoc quando não houver item |
| IDs técnicos desta versão | `ARCH-*`, `ARCH-SELF-*`, `CONC-UTIL-*`, `CONC-HARNESS-*`, `INFRA-IT-*`, `ISO-IT-*`, `FE-UT-*`, `E2E-SMK-*` |
| Tags JUnit | `architecture` (GATE-05), `integration` (aplicada por `@IntegrationTest`). Unitários não têm tag |
| Assertions | AssertJ (`assertThat`), com `.as("...")` quando a falha precisar de contexto |
| Parametrização | `@ParameterizedTest` para tabelas (matriz de transições, precedência, finais de cartão) |
| Mocks | Mockito só para isolar dependência num unitário; **nunca** como evidência de transação, concorrência ou integração entre features |
| Seletores E2E | por papel e nome acessível (`getByRole`), depois texto visível; `data-testid` só quando não houver papel/texto estável. Nunca CSS de layout |
| Datas | sempre relativas ao momento da execução (`Instant.now().plus(...)` ou `Clock` injetado); nunca datas fixas |

## 6. Testes unitários

- **Backend:** priorizar regras de negócio, invariantes, máquina de estados, validação de entradas, cálculos monetários (centavos, sem `double`), autorização e tratamento de exceções. Use `Clock` fixo para regras de data.
- **Frontend:** formulários, validação, carregamento, mensagens de erro, status dos ingressos, disponibilidade de ações e indicadores, sempre pelo que o usuário vê. Exemplo real: `frontend/src/App.test.tsx`.
- Rodam no GATE-04 (backend) e GATE-09 (frontend), também no perfil `fast`.

## 7. Testes de integração

- Anote a classe com `@IntegrationTest` (sobe o contexto completo em porta aleatória, perfil `test`, e o `TestDatabaseGuard`).
- O `TestDatabaseGuard` recusa qualquer banco cujo host não seja `db-test`: o contexto não sobe e o teste falha, em vez de gravar no banco de desenvolvimento.
- O Flyway aplica todas as migrations no início (o `INFRA-IT-03` confere: migrations aplicadas = arquivos `.sql`).
- Exemplos reais: `ApplicationInfrastructureIT` (banco PostgreSQL 17, Flyway, `READ COMMITTED`, readiness HTTP, 404 JSON) e `TestIsolationIT`.
- Encerramento: o Failsafe fecha o contexto; o `db-test` é removido com o projeto efêmero no fim do gate.

## 8. Testes de persistência

Constraints (`CHECK`, `UNIQUE`, FK), transações e locks **só contra PostgreSQL** (`db-test`). H2, SQLite e mocks não valem como evidência de semântica transacional. O esquema de negócio nasce na FND (TASK-FND-003); até lá só existem os testes de infraestrutura e isolamento.

## 9. Testes HTTP

| Tipo | Como | Vale como evidência de contrato? |
|---|---|---|
| HTTP isolado (controller) | MockMvc (`@AutoConfigureMockMvc`), ex.: `CatracaApplicationSmokeTest` | Não: serve para lógica de controller |
| Contra a aplicação real | `@IntegrationTest` + `HttpClient` em `127.0.0.1:${local.server.port}` | Sim, com banco real |
| Contrato externo (API de parceiros) | IT com chave real da seed, corpo literal, comparando **exatamente** as chaves do JSON | Sim (F04) |
| Contra o ambiente completo | `http-burst.mjs`/scripts contra `web` (proxy Nginx) | Sim, inclusive o fluxo oficial |

Para as três rotas fixas (`GET /api/partner/events`, `POST /api/partner/events/{eventId}/purchases`, `GET /api/partner/tickets/{ticketId}`) a F04 deve verificar status, cabeçalhos, estrutura e **conjunto exato** de chaves, tipos, valores de status, códigos de erro e precedência (401 > 422 > 404 > 409) conforme [F04 contract](../features/F04-partner-api/contract.md). Nenhum endpoint de parceiro foi criado nesta etapa e nenhuma resposta simulada conta como evidência.

## 10. Testes E2E

- Projeto em `tests/e2e/` (dependência própria `@playwright/test` 1.65.1), executado na imagem oficial do Playwright da **mesma versão**; nada é instalado no host.
- O container entra na rede `frontend` do ambiente efêmero e acessa `http://web:8080` (sem porta publicada). Sem `E2E_BASE_URL` a configuração falha de propósito.
- `retries: 0`, `forbidOnly: true`, 1 worker, timeout de 30 s por teste; trace, screenshot e vídeo **só de testes que falharam**, em `reports/test-results/`; relatórios JUnit e HTML em `reports/`.
- Smoke real: `specs/foundation.smoke.spec.ts` (página renderizada, fallback da SPA, backend pela mesma origem).
- Jornadas futuras (cadastro, login/logout, eventos, publicação, vitrine, compra, meus ingressos, check-in, cancelamento, painel, isolamento entre organizadores): um arquivo por jornada, criado pela feature dona; dados criados pela própria jornada com sufixo único (§16).

## 11. Testes de arquitetura

Regras em `ArchitectureRules`, aplicadas por `ModuleBoundariesTest` (código de produção) e provadas por `ArchitectureRulesSelfTest` (fixtures que violam cada regra de propósito).

| Regra | Verificação | Situação hoje |
|---|---|---|
| ARCH-00 | O import contém classes reais de produção e nenhuma de teste | Ativa |
| ARCH-01 | Toda classe pertence a um dos 9 módulos de architecture.md §10 | Ativa (verifica `shared`) |
| ARCH-02 | Cada módulo só depende dos permitidos ("Pode depender de") | Ativa para `shared`; **PLANNED** (teste abortado, aparece como *skipped*) para os 8 módulos sem classes |
| ARCH-03 | Sem ciclos entre módulos | **PLANNED** até existirem 2 módulos com código |
| ARCH-04 | Outros módulos só pelo pacote `api` | **PLANNED** até existirem 2 módulos de negócio com código |

Proteções contra "regra vazia": `archRule.failOnEmptyShould=true`; classes `package-info` (que o javac gera para os pacotes vazios do Passo 05) não contam como código; o autoteste `ARCH-SELF-06` prova que uma regra sem classes reais falha. Regras ainda não automatizadas: escrita de `tickets` só via `TicketLifecycle*`, `FOR UPDATE` só em `events`, controllers sem acesso a `persistence` (entram com FND/F03).

## 12. Testes de concorrência

**Utilitários prontos e validados:**

| Utilitário | Uso | Garantias |
|---|---|---|
| `support/concurrency/ConcurrentExecution` (Java) | `ConcurrentExecution.run(30, Duration.ofSeconds(30), i -> () -> ...)` | 1 thread por tarefa; barreira de largada (`CountDownLatch`); prazo total; exceções viram resultados; `countBy(...)`; executor sempre encerrado. Testado em `CONC-UTIL-01..05` e, contra PostgreSQL real, em `CONC-HARNESS-01` (2 rodadas: 30 transações disputando 5 vagas técnicas com `FOR UPDATE` → 5 aceitas, 25 rejeitadas, estado persistido confere) |
| `tests/concurrency/http-burst.mjs` (Node) | rajada HTTP equivalente ao comando oficial | barreira de largada, contagem por status igual a `sort \| uniq -c`, corpo de cada resposta, timeout, `--expect 202=5,409=25`, JSON com evidências e segredos mascarados. Validado no GATE-12 (30 requisições simultâneas reais) |

> `CONC-HARNESS-01` e o GATE-12 provam a **infraestrutura**, não a R07.

**Cenário oficial preservado (CONC-01/02, F03/F04):** evento **novo** com lotação 5; 30 compras simultâneas pela API; exatamente **5 × 202** e **25 × 409**; repetir num **segundo evento novo**; o painel mostra 5 confirmados e 0 vagas em até 10 s. Comando de referência:

```bash
seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w "%{http_code}\n" \
  -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
  -H "X-Api-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"buyerEmail":"carga{}@example.com","cardNumber":"4000000000000001"}' \
  | sort | uniq -c
```

Equivalente com evidência completa:

```bash
node tests/concurrency/http-burst.mjs --url "$API/api/partner/events/$EVENT_ID/purchases" --method POST \
  --header "X-Api-Key: $KEY" --header "Content-Type: application/json" \
  --body '{"buyerEmail":"carga{i}@example.com","cardNumber":"4000000000000001"}' \
  --count 30 --expect 202=5,409=25 --label rodada-1 --output artifacts/conc-01-rodada-1.json
```

A verificação **não para na contagem HTTP**: os 25 corpos devem ter o código `sold_out`; no banco, exatamente 5 ingressos do evento, ocupação = 5, nenhum ingresso excedente, cada 202 corresponde a um ingresso persistido, nenhum status HTTP inesperado, estado final dos ingressos conferido após o gateway. Cenários complementares planejados: vitrine × API simultâneas (CONC-03), redução de lotação durante compras (CONC-04), alteração de preço durante compras, cancelamento durante compras e pagamento durante cancelamento (CONC-06), check-ins simultâneos do mesmo código (CONC-05). ADR-011 prevê repetição N=20 do CONC-01 no gate de concorrência.

## 13. Testes assíncronos

Comportamento oficial do gateway (preservado em `application.yml` e conferido pelo GATE-01):

| Final do cartão | Resultado | Intervalo |
|---|---|---|
| 0001 | Aprovado | 2–5 s |
| 0002 | Recusado | 2–5 s |
| 0003 | Aprovado | 30–40 s |
| 0004 | Recusado | 30–40 s |
| Outros | Recusado | 2–5 s |

| Regra | Definição |
|---|---|
| Espera | polling de condição observável (Awaitility a partir da F03), nunca `sleep` fixo |
| Intervalo de polling | 100 ms (perfil `test`); 250 ms no modo oficial |
| Timeout | limite superior da faixa + 2 s (rápido: 5 s → 7 s; lento: 40 s → 42 s); cancelamento: 10 s |
| Momento inicial | instante em que a resposta da compra chega (registrado no teste) |
| Registro | tempo decorrido de cada transição gravado na mensagem/relatório do teste |
| Falha | timeout = falha com o último estado observado |
| Encerramento | o worker é um bean do contexto; o contexto fecha no fim da classe; nada fica rodando |
| Modo rápido | perfil `test` (`application-test.yml`: 100–300 ms / 1–2 s), só em testes |
| Modo oficial | subida padrão (`default,seed`); o GATE-01 e o SMK-17 garantem que a subida padrão não usa o perfil `test` |

Cenários previstos: resposta imediata da compra, estado inicial `pending`, vaga reservada na hora, confirmação, recusa com liberação da vaga, cancelamento com pagamento pendente, resposta tardia sem reativar estados terminais (verificação **45 s após a compra lenta**), processamento duplicado (ASYNC-01..07). **Nenhum teste com tempo reduzido é evidência dos intervalos oficiais**; ASYNC-07 e a homologação medem os tempos reais.

## 14. Testes de segurança

| Cenário | Identidade | Recurso / operação | Resultado esperado | Também verificar |
|---|---|---|---|---|
| Cadastro de participante | visitante | `POST` de cadastro | conta participante | nunca papel organizador |
| Login válido / inválido | conta da seed | login | sessão / nenhuma sessão, mensagem genérica | resposta não diz qual campo errou |
| Logout | participante | logout + rota privada | 401 e UI leva ao login | sessão antiga inutilizada |
| Visitante em área privada | nenhuma | `/api/me/**`, `/api/organizer/**` | 401 | corpo sem dados |
| Participante na área de organizador | participante | `/api/organizer/**` | 403 | nenhum efeito |
| Organizador em evento de outro | organizador B | todas as rotas do evento de A | 404 | evento de A inalterado; corpo sem dados de A |
| Acesso direto por id | qualquer | ids de recursos alheios | 404 | sem vazamento por mensagem |
| Ingressos de outro participante | P1 | lista e detalhe de P2 | só os de P1; detalhe 404 | — |
| Sem chave de parceiro / chave inválida | parceiro | 3 rotas de parceiro | 401 `{"error":"unauthorized"}` | precedência antes de validar corpo |
| Validação de entrada | qualquer | corpos inválidos | 4xx documentado | nada persistido |
| Alteração não autorizada | qualquer | editar/publicar/cancelar alheio | 403/404 | estado inalterado (consulta SQL) |

Isolamento exige verificar **o conteúdo** das respostas: redirecionamento ou código de erro com dados protegidos no corpo é falha. Identidades de teste serão criadas por fixtures da F01 (usuários com sufixo único por teste); a seed só fornece as contas documentadas e não é usada como massa mutável.

## 15. Testes cross-feature

A matriz completa (58 critérios XAC do PRD, feature provedora/consumidora, item de contrato, wave) está em [test-strategy-matrix.md §5](test-strategy-matrix.md#5-matriz-cross-feature). Resumo dos pares pedidos:

| Par | Garantia | Critérios (PRD) | Quando |
|---|---|---|---|
| F01 + F02 | isolamento de eventos entre organizadores | XAC-F01-F02-001..003 | W2 |
| F02 + F03 | disponibilidade, ocupação, lotação, preço histórico | XAC-F02-F03-* | W3 |
| F03 + F04 | mesma operação de compra e controle de vagas | XAC-F03-F04-001..005 | W4 |
| F04 + F05 | ingresso da API usado no check-in | XAC-F04-F05-* | W4 (integração da wave) |
| F03 + F06 | respostas tardias e transições indevidas | XAC-F03-F06-* | W5 |
| F05 + F06 | entrada bloqueada após cancelamento | XAC-F05-F06-* | W5 |
| F03 + F05 + F06 + F07 | consistência de compras, pagamentos, check-ins, estornos e indicadores | XAC-M-* | W6 e HML |

Regra do PRD: só executa com as features **reais integradas**; antes disso o critério fica planejado/bloqueado, nunca aprovado.

## 16. Estratégia de fixtures

| Conceito | Definição | Uso |
|---|---|---|
| **Seed** | dados iniciais do produto e do avaliador (organizadores, participante, parceiro), idempotentes (`SeedRunner` + `SeedContributor`, F01) | logins e chaves documentados no README; **não** é massa mutável de teste |
| **Fixture** | dados criados por um teste para o próprio cenário | todo teste que altera estado |

Convenções para as fixtures das features (criadas junto com as entidades, não antes):

- Identificadores únicos por teste: sufixo aleatório (ex.: `evento-<uuid8>`, `p-<uuid8>@example.com`).
- Datas futuras relativas: `now + 30 dias`; datas passadas também relativas.
- Preços em centavos inteiros (ex.: 10000, 15000), nunca ponto flutuante.
- Lotação explícita no cenário (ex.: 5 para concorrência).
- Estados de ingresso obtidos pelo fluxo real quando o critério for de integração; por SQL só em critério individual (o PRD não aceita fixture SQL como evidência de integração).
- Dados inválidos: um builder por entidade com variações nomeadas (`semNome()`, `inicioNoPassado()`).
- Limpeza: o banco/schema da execução é descartado (§17); testes não dependem de limpeza manual.

Utilitários já disponíveis: `IsolatedSchema`, `ConcurrentExecution`, `@IntegrationTest`, `TestDatabaseGuard`, `http-burst.mjs`. Builders de negócio não existem ainda (as entidades não existem).

## 17. Isolamento

| Garantia | Mecanismo |
|---|---|
| Nunca usar o banco de desenvolvimento | `db-test` próprio de cada execução + `TestDatabaseGuard` (host precisa ser `db-test`) |
| Execuções não se enxergam | projeto Compose por execução (`catraca-gates-<id>-t`, `catraca-gates-<id>`), sem `container_name`, sem portas publicadas (exceto a porta aleatória do ambiente efêmero, só em 127.0.0.1), rede interna para o banco, `tmpfs`, imagens com tag da execução, rótulo `br.com.catraca.gates.run=<id>` |
| Sem dependência de ordem / repetível | cada teste cria seus dados; nomes aleatórios; nada depende de estado deixado por outro teste |
| HTTP real, várias threads, várias conexões, assíncrono | **não** usar rollback transacional como isolamento: usar `IsolatedSchema` (técnico) ou dados com sufixo único (negócio), e o banco descartável da execução |
| Rollback | permitido só em teste de uma conexão, sem HTTP e sem threads |
| Falhas não deixam resíduos | `trap` do `gates.sh` remove containers, redes, volumes e imagens **da execução**, inclusive em falha, timeout e Ctrl+C, e confere que nada sobrou |
| Worktrees em paralelo | validado com duas execuções simultâneas (ver [quality-gates-report.md](quality-gates-report.md)) |

## 18. Cobertura

| Medida | Ferramenta | Onde | Uso |
|---|---|---|---|
| Linhas, branches, métodos (backend) | JaCoCo (agente no Surefire e no Failsafe) | `artifacts/.../backend/site/jacoco/` | informativa |
| Linhas, branches, funções (frontend) | Vitest v8 | `artifacts/.../frontend/reports/coverage/` | informativa |
| Regras de negócio, critérios e contratos | [test-strategy-matrix.md](test-strategy-matrix.md) (estado por item) | docs | rastreabilidade |

**Sem limite mínimo**: o desafio não define percentual, e um limite sobre um scaffold sem funcionalidades não mede nada (DEC-P07-04). Cobertura não é garantia de qualidade; a prioridade é cobrir invariantes e critérios. O resumo dos gates mostra as porcentagens a cada execução.

## 19. Perfis de execução

| Perfil | Comando | Gates | Uso |
|---|---|---|---|
| `fast` | `npm run gates:fast` | 01–05, 07–10, 14 | durante o desenvolvimento; nunca substitui o `full` |
| `full` (oficial) | `./scripts/gates.sh` | 01–14 | antes de avaliação, PR e merge; CI |
| Homologação | contrato HML, na `main` | fluxo oficial | independente dos gates |

Perfis de integração/E2E isolados não foram criados: não teriam finalidade além do `full`. Nenhuma variável desliga um gate; só `--profile fast` reduz o conjunto, e o resultado diz isso.

## 20. Quality gates

Catálogo, comandos, códigos de saída, cleanup e regras de aprovação: [quality-gates.md](quality-gates.md).

## 21. Evidências

| Categoria | Onde | Versionado? |
|---|---|---|
| 1. Relatórios automáticos das ferramentas (JUnit XML, JaCoCo, Vitest, Playwright, traces) | `artifacts/quality-gates/<execução>/{backend,frontend,e2e}/` | Não (artefato da CI) |
| 2. Relatório de execução dos gates | `artifacts/quality-gates/<execução>/summary.{txt,json}` + `logs/` | Não (artefato da CI); resultados de referência em [quality-gates-report.md](quality-gates-report.md) |
| 3. Relatório formal de avaliação independente | `docs/features/<pasta>/evaluations/EVAL-*.md` | **Sim, imutável após o commit** (nenhum criado nesta etapa) |

Nenhuma evidência contém credencial real; números de cartão e chaves são mascarados pelo `http-burst.mjs`; o GATE-14 procura sequências de 16 dígitos e senhas de banco nos logs da execução.

## 22. Integração contínua

`.github/workflows/ci.yml` roda `./scripts/gates.sh` (perfil full) em PRs para `main`, em pushes (todas as branches) e manualmente; publica `artifacts/quality-gates/` como artefato. Detalhes e diferenças em relação ao local: [quality-gates.md §9](quality-gates.md#9-configuração-da-ci).

## 23. Diagnóstico

| Situação | O que fazer |
|---|---|
| Um gate falhou | abra `artifacts/quality-gates/<execução>/summary.txt`; o gate aponta a evidência (log ou relatório) |
| Teste Java falhou | `backend/surefire-reports/` ou `backend/failsafe-reports/` (`*.txt` com a pilha); `logs/backend-tests.log` |
| Build do backend falhou | `logs/gate-03-backend-build.log` (erros do `javac`, inclusive avisos tratados como erro) |
| E2E falhou | `e2e/reports/html/index.html`, `e2e/reports/test-results/**/trace.zip` (abra com `npx playwright show-trace`), screenshot e vídeo |
| Ambiente efêmero não subiu | `logs/gate-11-stack-up.log` (saída do `up.sh` com logs dos serviços) e `logs/stack-services.log` |
| Recurso sobrou | `docker ps -a --filter label=br.com.catraca.gates.run=<execução>`; o summary mostra `Cleanup: FAILED` |

**Rodar um teste específico** (sem Java no host, pela imagem de testes):

```bash
export CATRACA_GATES_RUN_ID=dev-$(whoami)
docker compose -p catraca-gates-dev -f docker-compose.gates.yml build backend-tests
docker compose -p catraca-gates-dev -f docker-compose.gates.yml run --rm --no-deps backend-tests ./mvnw -B -q test -Dtest=ConcurrentExecutionTest
# integração: suba o banco e rode um IT
docker compose -p catraca-gates-dev -f docker-compose.gates.yml up -d --wait db-test
docker compose -p catraca-gates-dev -f docker-compose.gates.yml run --rm --no-deps backend-tests ./mvnw -B -q test-compile failsafe:integration-test failsafe:verify -Dit.test=TestIsolationIT
docker compose -p catraca-gates-dev -f docker-compose.gates.yml down --volumes
docker image rm catraca-gates/backend-tests:$CATRACA_GATES_RUN_ID
# frontend (no host, com Node LTS): cd frontend && npm ci && npx vitest run src/App.test.tsx
```

**Em worktrees:** cada worktree roda `./scripts/gates.sh` sozinha; os identificadores são aleatórios por execução, então não é preciso configurar nada. Para o ambiente interativo, use `CATRACA_ENV=<id>` como no Passo 06.

## 24. Evolução futura

Cada agente implementador: (1) lê spec, plano e contrato; (2) identifica os itens `CT-*` da sua feature na [matriz](test-strategy-matrix.md); (3) escreve os testes com o ID do item no nome; (4) roda `gates:fast` durante o trabalho; (5) os testes entram sozinhos nos gates existentes (Surefire/Failsafe/Vitest/Playwright descobrem por convenção de nome); (6) roda o `full`; (7) registra as evidências; (8) prepara o commit candidato para a avaliação independente. Novos gates (concorrência CONC, assíncrono ASYNC, seed G6) são adicionados ao `gates.sh` pela feature que trouxer o primeiro teste deles. Regras completas: [quality-gates.md §11](quality-gates.md#11-evolução-por-feature).

## 25. Limitações atuais

> [!NOTE]
> **Passo 19 (2026-11-30):** a lista abaixo descreve o fim do Passo 07 e está **superada**: as regras de negócio F01–F07 têm testes unitários, de integração, E2E e de concorrência; os ADRs estão `Accepted` e o brief existe; GATE-16 (concorrência/assíncrono) e GATE-17 (tempos oficiais) rodam no perfil full; a seed com dados é verificada no GATE-11. Situação atual: [as-built §19–§20](../architecture/as-built.md#19-estratégia-de-testes).

- Não há regra de negócio implementada: os testes existentes cobrem só a baseline e a própria infraestrutura de testes.
- ADR-011 e demais ADRs seguem `Proposed`; o brief original nunca esteve disponível (literais da API e mensagens podem mudar).
- 18 casos de arquitetura aparecem como *skipped* (PLANNED) até os módulos terem código.
- Gates de concorrência (CONC/G4), assíncrono e seed com dados (G6) ainda não existem: dependem de F01/F03/F04.
- A CI executa em Ubuntu; macOS e WSL não foram validados nesta etapa (Windows + Git Bash e Linux via CI, sim).
- O backend-tests precisa de acesso ao Maven Central durante a execução (provider do JUnit); o banco de testes não tem rota externa.
