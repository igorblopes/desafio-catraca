# Catraca — Estratégia de testes e validação arquitetural

> O que será testado, em que nível, contra qual infraestrutura e como isso vira quality gate e evidência para a avaliação independente. **Nenhum teste é implementado nesta etapa.** Decisão: [ADR-011](../adrs/ADR-011-testing-strategy.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§19–§20); os testes descritos como futuros estão implementados e rodam nos gates.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Visão geral

A pirâmide abaixo indica volume relativo (base larga = muitos testes rápidos). O que torna o Catraca diferente é a **faixa de concorrência**: ela é pequena em número, mas é a que prova R07.

```mermaid
flowchart TB
    E2E["E2E Playwright<br/>fluxos de usuário no navegador"]:::entrada
    CONC["Concorrência e assíncrono<br/>PostgreSQL real, HTTP real"]:::risco
    INT["Integração<br/>Spring + PostgreSQL real: transações, constraints, contratos"]:::dados
    ARCH["Arquitetura<br/>ArchUnit: fronteiras e ciclos"]:::infra
    UNIT["Unitários<br/>domínio, máquina de estados, precedência, dinheiro"]:::proc

    E2E --- CONC --- INT --- UNIT
    ARCH --- UNIT

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
```

## 2. Princípios

1. **Garantias transacionais só são provadas contra PostgreSQL real**, o mesmo banco do produto. H2 e mocks de repositório não contam como evidência de R07, INV-007 ou INV-010.
2. **Infraestrutura de teste dentro de containers**: o avaliador só tem Docker, Git e Node LTS ([ADR-012](../adrs/ADR-012-local-infrastructure.md)).
3. **Determinismo:** gateway com atrasos reduzidos e semente fixa no perfil `test`; relógio injetável (`Clock`) para regras de data.
4. **Isolamento por teste:** cada teste cria seu próprio evento (UUID novo); nada depende de ordem.
5. **IDs de rastreabilidade no nome do teste** (`CONC-01`, `INV-007`, `R10`) para ligar evidência a requisito.

## 3. Testes unitários (JUnit 5)

| Alvo | Exemplos |
|---|---|
| Invariantes de domínio | `EventRules.canReduceCapacity(capacity, occupied)`; data no passado rejeitada (com `Clock` fixo) |
| Máquina de estados | Toda célula da matriz de transições ([architecture.md §15](../architecture.md#15-máquinas-de-estados)): permitidas passam, proibidas falham |
| Validações | Corpo da compra; regra de cartão (quando o brief for lido) |
| Dinheiro | `Money` em centavos: soma 10000 + 10000 + 15000 = 35000; sem `double` |
| Autorização | `CurrentActor` com papel errado; `findOwned` com outro dono |
| Precedência | Check-in: tabela com as 5 situações e combinações (ex.: ingresso de outro evento **e** evento cancelado → regra 1). Compra API: 401 > 422 > 404 > 409 |
| Gateway simulado | Final → resultado e intervalo; sorteio dentro dos limites |

## 4. Testes de integração

Spring Boot Test + PostgreSQL do serviço `db-test` (Compose, `tmpfs`), Flyway aplicado no início.

| Área | Cenário |
|---|---|
| Persistência e constraints | `CHECK` de status, canal, `checked_in`; `UNIQUE(code)`; FK |
| Transações | Rollback total da compra quando o INSERT do job falha (falha injetada) |
| Contratos entre módulos | `EventLocks` exige transação ativa; `TicketLifecycle` rejeita transição inválida |
| API de parceiros (contrato literal) | Rotas, status e códigos da [tabela do contrato](integration-contracts.md#5-contrato-externo-obrigatório-api-de-parceiros); precedência com combinações de erro; **campos literais quando o brief estiver disponível** |
| Cancelamento | Evento com ingressos `pending` e `confirmed` → `cancelled`/`refunded` no mesmo commit |
| Painel | Cenário R$ 100 + R$ 100 + R$ 150 = **R$ 350,00**; após cancelamento → receita 0, estornados = 3 |
| Seed | Executar duas vezes → mesmas contagens (RE-011) |

## 5. Testes de concorrência

Detalhados em [concurrency.md §9](concurrency.md#9-estratégia-de-validação-automatizada). Resumo:

| ID | Cenário | Esperado |
|---|---|---|
| CONC-01 | 30 compras simultâneas pela API, lotação 5 | 5 × 202, 25 × 409 |
| CONC-02 | Segunda rodada em evento novo | Idem |
| CONC-03 | Vitrine + API simultâneas | Aceitos = lotação |
| CONC-04 | Redução de lotação durante compras | `ocupadas ≤ lotação` sempre |
| CONC-05 | Check-ins simultâneos do mesmo código | 1 liberado |
| CONC-06 | Cancelamento × worker × check-in | Nenhum ingresso ativo após o commit; nenhuma reativação |

Dois níveis: **(a)** integração Java (threads + `CountDownLatch`) para depuração rápida; **(b)** script Node via HTTP contra o ambiente em containers, reproduzindo **exatamente** o fluxo oficial (duas rodadas), cuja saída vira evidência.

## 6. Testes assíncronos e E2E

### 6.1 Assíncronos (perfil `test`, atrasos reduzidos)

| ID | Cenário | Esperado |
|---|---|---|
| ASYNC-01 | Final 0001 | `pending` → `confirmed` |
| ASYNC-02 | Final 0002 e final qualquer | `pending` → `declined`; vaga liberada |
| ASYNC-03 | Final 0003 | continua `pending` durante o intervalo lento; depois `confirmed` |
| ASYNC-04 | Cancelar com job pendente; deixar vencer | `cancelled`; job `ignored_not_pending` |
| ASYNC-05 | Processar o mesmo job duas vezes / reiniciar o worker no meio | Estado final idêntico (idempotência) |
| ASYNC-06 | Cartão inválido | 422; **nenhum** ingresso criado |
| ASYNC-07 | **Modo oficial** (atrasos reais), 1 caso por faixa | Confirma que o padrão não está no modo rápido (roda só no gate completo) |

Esperas usam *polling* com prazo (ex.: Awaitility), nunca `sleep` fixo.

### 6.2 E2E (Playwright, navegador headless em container)

| Fluxo | Verificações |
|---|---|
| Cadastro, login, logout | Sessão criada e destruída; página privada redireciona após logout |
| Gestão de eventos | Criar, editar, publicar; URL própria de gestão |
| Compra pela vitrine | Ingresso aparece como pendente; após recarregar, confirmado |
| Meus ingressos | Só os do participante |
| Check-in | As 5 mensagens da R10 (texto literal **PENDENTE**, exceto "Evento cancelado") |
| Cancelamento | Some da vitrine; check-in negado; painel atualizado |
| Painel | Valores do cenário R$ 350,00 |
| Isolamento | Organizador B abre a URL de gestão do evento de A → não vê |

## 7. Testes de arquitetura

**ArchUnit** (JUnit), executado no gate de backend:

| Regra | Verificação |
|---|---|
| Sem ciclos entre módulos | `slices().matching("..catraca.(*)..").should().beFreeOfCycles()` |
| Dependências permitidas | Só as setas do [grafo de módulos](diagrams.md#4-grafo-de-dependências-entre-módulos) |
| Acesso só pela API | Classes de outro módulo só podem depender de `..<modulo>.api..` |
| Escrita de ingressos centralizada | Só `tickets.application.TicketLifecycle*` acessa o repositório de escrita de `tickets` |
| Lock só via `EventLocks` | Nenhuma classe fora de `events` contém SQL com `FOR UPDATE`/`FOR SHARE` sobre `events` (verificação textual complementar no gate) |
| Controllers finos | Pacote `web` não acessa `persistence` |

Alternativa avaliada: **Spring Modulith** (`ApplicationModules.verify()`), que usa ArchUnit por baixo e infere módulos pelos pacotes. Rejeitada por ora para manter uma dependência a menos e regras explícitas; reavaliar se as regras ArchUnit ficarem extensas.

## 8. Matriz risco × teste

| Risco arquitetural | Requisito | Tipo de teste | Cenário | Resultado esperado |
|---|---|---|---|---|
| Overbooking | R07, INV-001 | Concorrência HTTP | CONC-01/02 | 5 × 202, 25 × 409 em cada rodada |
| Regras divergentes por canal | INV-013 | Concorrência + integração | CONC-03; mesma suíte de compra com `channel` parametrizado | Mesmo resultado |
| Redução de lotação em corrida | INV-001 | Concorrência | CONC-04 | Nunca ocupadas > lotação |
| Preço histórico alterado | INV-008 | Integração | Comprar, alterar preço, conferir ingresso e painel | Preço original |
| Resposta tardia reativa ingresso | R11, INV-007 | Assíncrono | ASYNC-04, CONC-06 | `cancelled` permanece |
| Check-in em evento cancelado | R10, R11, INV-009 | Integração + E2E | Cancelar e fazer check-in imediatamente | "Evento cancelado" |
| Entrada dupla | INV-010 | Concorrência | CONC-05 | 1 liberado |
| Estorno contado como receita | R12, INV-012 | Integração | Cenário R$ 350 → cancelamento → 0 | Receita 0 |
| IDOR entre organizadores | R13, INV-011 | Integração (todas as rotas) + E2E | AUTHZ-01 | 404 em todas |
| Participante na área do organizador | R13 | Integração | AUTHZ-02 | 403 |
| Ingressos de outro participante | INV-014 | Integração | AUTHZ-03 | Não listados / 404 |
| Contrato da API alterado | Contrato fixo | Contrato literal | API-01..03 | Status/códigos/campos idênticos ao brief |
| Pagamento perdido no reinício | Proposta (durabilidade) | Assíncrono | ASYNC-05 | Job processado após reinício |
| Violação de fronteira entre módulos | ADR-009 | Arquitetura | ArchUnit | Build falha |
| Seed duplicando dados | RE-011 | Integração / gate | Rodar seed 2× | Contagens iguais |
| Dados sensíveis em log | Segurança | Gate | LOG-01: regex de cartão/chave nos logs | Nenhuma ocorrência |
| Ambiente não sobe de clone limpo | RE-009, RE-010 | Gate de ambiente | `up` em diretório recém-clonado | Health `UP` |

## 9. Quality gates

Comandos planejados (nomes finais **PENDENTES** do brief; ver [architecture.md §24](../architecture.md#24-infraestrutura-local)):

| Gate | Conteúdo | Bloqueia merge? |
|---|---|---|
| G1 Build | Compila backend e frontend; typecheck TS | Sim |
| G2 Unit + arquitetura | JUnit unitários + ArchUnit | Sim |
| G3 Integração | Spring + `db-test` | Sim |
| G4 Concorrência e assíncrono | CONC-01..06, ASYNC-01..06 (repetição N=20 para CONC-01) | Sim |
| G5 E2E | Playwright contra o ambiente completo | Sim (na integração da wave) |
| G6 Ambiente | Clone limpo → up → health → seed 2× → down sem containers remanescentes | Sim (homologação) |
| G7 Higiene | LOG-01, segredos não versionados | Sim |

Os gates rodam igual localmente e no GitHub Actions (mesmo comando), o que permite ao avaliador reproduzir a evidência.

## 10. Contribuição para a avaliação independente

- O avaliador executa os gates em **sessão e worktree separados** do implementador, a partir do commit integrado ([architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes)).
- Cada execução gera artefatos imutáveis (relatório JUnit XML, relatório Playwright, saída do script de concorrência com contagem de 202/409, logs JSON) referenciados pelo relatório de avaliação. A forma exata dos relatórios é definida no PRD/harness.
- Testes **não** substituem a verificação dos critérios do brief: um critério cross-feature só é aprovado quando as features envolvidas estão integradas e o cenário foi exercitado de fato.
