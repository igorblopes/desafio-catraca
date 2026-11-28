# Catraca — Relatório de execução do Passo 02

> Relatório final da definição da arquitetura, para revisão humana. Ponto de entrada da arquitetura: [architecture.md](../architecture.md).

## 13.1 Resumo executivo

- **Arquitetura:** monólito modular (8 módulos + `shared`) em um processo Spring Boot, PostgreSQL único, SPA React servido por Nginx na mesma origem, worker de pagamentos no próprio backend.
- **Stack:** Java 21/25 LTS + Spring Boot, Spring JDBC (`JdbcClient`), PostgreSQL 17, Flyway, Spring Security, React + TypeScript + Vite, Nginx, JUnit 5 + ArchUnit, PostgreSQL de teste no Compose, Playwright, Docker Compose, scripts `npm`, GitHub Actions. Versões não verificadas (PEND-STACK-01).
- **Justificativas principais:** invariantes exigem atomicidade local (descarta microserviços); SQL explícito para locks e UPDATEs condicionais (descarta JPA); avaliador só tem Docker/Git/Node (tudo em containers, comandos via `npm`).
- **Complexidade estimada:** baixa a média. Três containers de runtime; nenhum broker.

## 13.2 Principais decisões

| Problema | Decisão | Justificativa | ADR |
|---|---|---|---|
| Estilo | Monólito modular, hexagonal leve | Atomicidade + fronteiras para agentes | 001 |
| Stack | Proposta do desafio com JDBC, `db-test` e Nginx | SQL de concorrência visível; nada no host além de Docker/Node | 002 |
| Ocupação | Derivada por `count` | Uma fonte de verdade | 003 |
| R07 | Lock na linha do evento, `READ COMMITTED`, ordem `events → tickets` | Determinístico, sem retries, cobre todas as operações | 004 |
| Gateway | Fila `payment_jobs` na mesma transação + worker `SKIP LOCKED` | Sem dual write, durável, sem transação presa | 005 |
| Estados | `TicketLifecycle` único com UPDATE condicional | Tardias e duplicadas viram no-op | 006 |
| Cancelamento | Transação única | Sem janela inconsistente; ≪ 10 s | 007 |
| Segurança | Sessão + CSRF; API Key; dono no `WHERE`; 404 | Simples, logout real, anti-IDOR | 008 |
| Integração | APIs por módulo, portas anti-ciclo, fundação compartilhada | Paralelismo sem ciclos | 009 |
| Painel | Consulta única calculada | Coerência e receita correta por construção | 010 |
| Testes | Banco real em container, ArchUnit, Playwright, gates G1–G7 | Evidência reproduzível | 011 |
| Ambiente | Projeto Compose por worktree, gates efêmeros sem portas | Isolamento nativo | 012 |

## 13.3 Garantias arquiteturais propostas

| Garantia | Como |
|---|---|
| Sem venda acima da lotação | Toda compra trava o evento (`FOR UPDATE`) e conta `pending`+`confirmed` depois do lock, em `READ COMMITTED` |
| Consistência transacional | Transações curtas e completas; nenhuma espera o gateway; rollback total |
| Processamento assíncrono | `payment_jobs` gravado com o ingresso; worker aplica resultado vencido |
| Cancelamento irreversível | `cancelled` terminal; evento e ingressos mudam no mesmo commit |
| Respostas tardias | `UPDATE ... WHERE status='pending'` sob lock compartilhado → 0 linhas |
| Uso único do ingresso | `UPDATE ... WHERE status='confirmed' AND NOT checked_in` |
| Preço histórico | Copiado sob lock para o ingresso; nunca atualizado |
| Indicadores | Uma consulta sobre `tickets`; receita só `confirmed` |
| Isolamento entre organizadores | Dono no `WHERE` de toda operação; 404 |
| Desenvolvimento paralelo | Módulos com API pública, portas, fundação, migrations por faixa, projetos Compose isolados |

## 13.4 Artefatos produzidos

**Criados:** `docs/architecture.md`; `docs/architecture/{diagrams, data-model, concurrency, transaction-boundaries, async-processing, security, integration-contracts, testing-strategy, architecture-review, execution-report}.md`; `docs/adrs/README.md`; `docs/adrs/ADR-001` a `ADR-012`.

**Alterados:** nenhum (`docs/requirements.md` preservado).

**Diagramas (23, todos renderizados com sucesso pelo mermaid-cli):** C4 contexto, containers e componentes; grafo de módulos; ER; overbooking ingênuo; compras concorrentes; check-in concorrente; fronteiras transacionais; desenho do assíncrono; sequências de pagamento aprovado, recusado, lento, cancelamento antes da resposta e resposta tardia; fronteiras de confiança; fronteira Events × Tickets; precedência da API; pirâmide de testes; visão geral; estados de evento e de ingresso; dependências entre ADRs.

**ADRs:** 12, todos **Proposed**.

**Referências técnicas:** documentação do PostgreSQL (MVCC, isolamento, locks explícitos, locking clause/`SKIP LOCKED`, `lock_timeout`, constraints, `FILTER`), Spring Framework (transações, scheduling, JDBC), Spring Security, Spring Modulith, ArchUnit, Flyway, Playwright (Docker), Docker Compose, OWASP API Top 10 e Cheat Sheets, padrão Transactional Outbox. **Não foram acessadas em tempo real nesta sessão.**

## 13.5 Rastreabilidade

| Item | Cobertura |
|---|---|
| R01–R13 | R07, R10, R11, R12, R13 rastreadas (texto indicado no Passo 02). **R01–R06, R08, R09 sem rastreio** (texto ausente) |
| RNF-001..014 | Todos com mecanismo (concorrência, segurança, assíncrono, reprodutibilidade) |
| RE-001..022 | Todos na matriz; RE-008 e RE-019 dependem de definição do brief/PRD |
| Invariantes | INV-001..015 e INV-T01 com mecanismo e ADR |
| Lacunas | Ver [architecture.md §28.4](../architecture.md#284-verificação-de-lacunas) |

## 13.6 Riscos e impedimentos

- **Impedimento:** brief original ausente.
- **Riscos remanescentes:** divergência com o brief; operação fora do protocolo de locks; fundação atrasar a wave paralela; esforço acima de 12 h; testes de concorrência intermitentes.
- **Limitações:** sessão em memória (1 instância); compras do mesmo evento serializadas; sem rate limiting.
- **Trade-offs aceitos:** `count` por compra em vez de contador; polling em vez de push; SQL manual em vez de ORM; `db-test` em vez de Testcontainers.
- **Suposições:** organizadores via seed; 1 ingresso por compra; recurso alheio → 404; rascunho não cancelável; `eventId` malformado → 404; colunas `id` e `code` separadas.
- **Pendentes:** OPEN-A01..A14, PEND-STACK-01 ([architecture.md §27.3](../architecture.md#273-decisões-em-aberto)).

## 13.7 Resultado final

| Critério | Resultado |
|---|---|
| Brief original e requisitos analisados | ⚠️ Requisitos sim; **brief indisponível** |
| Direcionadores identificados | ✅ ASR-001..014 |
| Stack selecionada e justificada | ✅ (versões pendentes de verificação) |
| Estilo selecionado e justificado | ✅ |
| Diagramas de contexto, containers e componentes | ✅ |
| Módulos e fronteiras definidos | ✅ |
| Dependências circulares tratadas | ✅ |
| Modelo lógico de dados | ✅ (campos do contrato pendentes) |
| Fronteiras transacionais | ✅ |
| Alternativas de concorrência comparadas | ✅ |
| Estratégia para R07 | ✅ |
| Estratégia assíncrona | ✅ |
| Perda e duplicidade analisadas | ✅ |
| Máquinas de estados | ✅ |
| Cancelamento e estorno | ✅ |
| Proteção contra respostas tardias | ✅ |
| Check-in concorrente | ✅ (mensagens literais pendentes) |
| Consistência dos indicadores | ✅ |
| Autenticação e autorização | ✅ (cabeçalho da chave pendente) |
| Contrato fixo da API preservado | ⚠️ Rotas, status e códigos preservados; campos/cabeçalhos/formatos **não disponíveis** |
| Contratos internos documentados | ✅ |
| Estratégia de testes | ✅ |
| Observabilidade mínima | ✅ |
| Infraestrutura local planejada | ✅ |
| Isolamento de ambientes paralelos | ✅ |
| Viabilidade da wave paralela | ✅ |
| Decisões em ADRs | ✅ (12, Proposed) |
| R01–R13 rastreadas | ❌ Só 5 de 13 (texto das demais ausente) |
| Requisitos de engenharia contemplados | ✅ |
| Revisão crítica | ✅ |
| Riscos e limitações | ✅ |
| Decisões em aberto explicitadas | ✅ |
| Nenhuma funcionalidade implementada | ✅ |
| Artefatos produzidos | ✅ |

**Classificação: PARCIALMENTE CONCLUÍDO.** A arquitetura está completa no que depende do texto disponível; três critérios ficam pendentes do brief (análise do brief, contrato literal da API, rastreio de R01–R06/R08/R09). Não houve avanço para implementação nem para o PRD.
