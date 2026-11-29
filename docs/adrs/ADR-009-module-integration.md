# ADR-009 — Contratos e integração entre módulos

| Campo | Valor |
|---|---|
| Identificador | ADR-009 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-001](ADR-001-architecture-style.md) |
| Relacionados | [ADR-004](ADR-004-concurrency-control.md), [ADR-006](ADR-006-state-machine.md), [ADR-011](ADR-011-testing-strategy.md) |
| Detalhe (fonte de verdade) | [integration-contracts.md](../architecture/integration-contracts.md), [diagrams.md §4](../architecture/diagrams.md#4-grafo-de-dependências-entre-módulos) |

## Contexto

Módulos desenvolvidos por agentes diferentes, em paralelo, precisam colaborar (compra lê evento; cancelamento muda ingressos; gestão de eventos precisa da ocupação) sem ciclos e sem acessar dados internos uns dos outros. A gestão de eventos (F02) precisa verificar ocupação **antes** da compra (F03) existir.

## Problema

Definir como módulos se chamam, onde mora cada regra compartilhada e como evitar dependências circulares.

## Direcionadores

ASR-002, ASR-013, ASR-014.

## Requisitos relacionados

INV-013 (mesmas regras nos dois canais); RE-003 (Provides/Consumes); RE-013.

## Alternativas

| Critério | Acesso direto a repositórios alheios | Eventos de domínio assíncronos | 🟩 APIs Java por módulo (`api`) + portas para inverter dependências |
|---|---|---|---|
| Ciclos | Frequentes | Evitados | Evitados por portas |
| Transação única | Sim | ❌ quebra atomicidade | ✅ |
| Duplicação de regras | Alta | Média | Baixa (serviço único compartilhado) |
| Facilidade para agentes | Alta no começo, péssima depois | Baixa | Alta |

## Decisão

- Cada módulo expõe só `<modulo>.api`; o resto é interno.
- Chamadas síncronas em processo, dentro da transação do chamador.
- Portas declaradas pelo consumidor e implementadas pelo provedor para quebrar ciclos: `OccupancyQuery` (events ← tickets), `CardPolicy` e `PaymentScheduler` (tickets ← payments).
- `PurchaseService` é a única implementação da compra, usada por vitrine e API.
- Uma **fundação compartilhada** (schema base de `events` e `tickets`, enums de status, `EventLocks`, `TicketOccupancyQuery`, `TicketLifecycle` com as transições, `Money`, modelo de erro) precede as features — recomendação ao PRD.
- `dashboard` pode ler tabelas alheias apenas com SQL somente leitura.

## Justificativa

Mantém atomicidade, elimina ciclos e dá a cada agente uma superfície estável para programar contra, sem depender da feature do outro estar pronta.

## Consequências

- ➕ F02 entrega checagem de lotação antes de F03; F04 e F05 podem andar em paralelo sobre contratos estáveis.
- ➖ A fundação vira caminho crítico; mudanças nela exigem cuidado.

## Riscos

Mudança não aditiva em contrato compartilhado durante uma wave → regra de mudança em [architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes).

## Estratégia de validação

ArchUnit (ciclos, dependências, acesso só via `api`); testes de contrato dos serviços compartilhados.

## Referências

Spring Modulith Reference (*Application Modules*); ArchUnit User Guide. https://www.archunit.org/userguide/html/000_Index.html

## Condições para revisar

Necessidade real de reação assíncrona entre módulos (ex.: notificações) → eventos de aplicação do Spring com publicação transacional.
