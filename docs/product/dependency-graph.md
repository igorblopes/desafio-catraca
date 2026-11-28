# Catraca — Grafo de dependências: ciclos e validações

> Complemento da [§22 do PRD](../PRD.md#22-grafo-de-dependências). Mostra por que as interações bidirecionais entre features **não** viram ciclos de implementação, e como as dependências de validação são tratadas. A lista de arestas, a tabela de adjacência e o diagrama principal ficam no PRD.

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature de wave sequencial · 🟦 Feature de wave paralela · 🟧 Validação · 🟥 Risco

**Convenção:** `A → B` = B depende de uma capacidade fornecida por A. Só arestas de implementação ordenam as waves.

## 1. Três tipos de relação

| Tipo | Definição | Ordena waves? | Exemplo |
|---|---|---|---|
| Implementação | B precisa de uma capacidade já entregue por A para ser implementada | Sim | DEP-006: F04 precisa de `PurchaseService` (F03) |
| Integração | Duas features precisam interagir corretamente, sem que uma espere a outra | Não | VAL-002: F04 × F05 |
| Validação | O comportamento só pode ser comprovado quando ambas existem | Não | VAL-005: check-in em evento cancelado (F05 × F06) |

```mermaid
flowchart LR
    F03["F03 Compras"]:::seq --> F04["F04 API"]:::par
    F03 --> F05["F05 Check-in"]:::par
    F03 --> F06["F06 Cancelamento"]:::seq
    F03 --> F07["F07 Painel"]:::seq
    F04 -.->|"VAL-002"| F05
    F04 -.->|"VAL-004"| F06
    F05 -.->|"VAL-005"| F06
    F04 -.->|"VAL-006"| F07
    F05 -.->|"VAL-007"| F07
    F06 -.->|"VAL-008"| F07
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    linkStyle 4,5,6,7,8,9 stroke:#EA580C,stroke-dasharray:5
```

O que notar: abaixo de F03 não existe nenhuma aresta sólida entre F04, F05, F06 e F07. Todas as relações entre elas são tracejadas (validação), porque elas se comunicam **pelos dados** (status do evento, status do ingresso, `checked_in`) que a FND e F03 já definem, e não chamando umas às outras.

## 2. Ciclos potenciais analisados

### 2.1 F02 × F03

| Campo | Análise |
|---|---|
| Interação | F02 precisa da ocupação para rejeitar redução de lotação; F03 precisa do evento publicado para vender |
| Causa do ciclo aparente | "Ocupação" parece ser de F03, e "evento" de F02 |
| Impacto se não resolvido | F02 e F03 teriam de ser implementadas juntas, ou F02 sem a regra de lotação |
| Solução adotada (arquitetura) | `OccupancyQuery` é **declarada** em `events` e **implementada** em `tickets` na **FND** (W0), junto com a tabela `tickets`. F02 conta ingressos de fixture; F03 cria os reais ([integration-contracts.md §3](../architecture/integration-contracts.md#3-fronteira-events--tickets-gestão-antes-da-compra)) |
| Alterações necessárias | Nenhuma na arquitetura; o PRD formaliza a FND como W0 (DEC-02). Depende de ADR-009 (Proposed) |
| Validação | AC-F02-012 (fixture, W2); XAC-F02-F03-004 e 007 (compras reais, W3, contrato F03) |

### 2.2 F03 × F06

| Campo | Análise |
|---|---|
| Interação | F06 transiciona ingressos criados por F03; F03 rejeita compra em evento cancelado; o worker de F03 não pode reativar ingressos cancelados |
| Por que não é ciclo | F03 só lê `events.status` sob lock e trata qualquer valor ≠ `published` como indisponível; nunca chama F06. A proteção contra tardias é o UPDATE condicional da FND, que F03 já usa |
| Solução | F03 → F06 (DEP-012); o lado "F06 afeta F03" é validação (VAL-003) |
| Validação | XAC-F03-F06-001..006, XAC-M-002, XAC-M-007 (W5, contrato F06) |

### 2.3 F05 × F06

| Campo | Análise |
|---|---|
| Interação | F05 nega check-in de evento cancelado; F06 cancela |
| Por que não é ciclo | F05 lê `events.status` sob lock S (regra 2 da precedência). F06 não toca `checked_in` |
| Solução | Sem aresta de implementação; VAL-005 |
| Validação | AC-F05-004 (fixture, W4); XAC-F05-F06-001..003 (W5, contrato F06) |

### 2.4 F04 × F05

| Campo | Análise |
|---|---|
| Interação | API mostra `checkedIn`; check-in aceita ingressos vendidos pela API |
| Por que não é ciclo | Ambas leem/escrevem ingressos pela FND; ingresso da API é um ingresso comum (mesma tabela, mesmo código) |
| Solução | Sem aresta; VAL-002; partida comum em W4 |
| Validação | XAC-F04-F05-001 (contrato F05) e 002 (contrato F04) no checkpoint IC-W4 |

### 2.5 F03, F06 e F07

| Campo | Análise |
|---|---|
| Interação | O painel mostra efeitos de compras (F03), estornos (F06) e check-ins (F05) |
| Por que não é ciclo | F07 só lê `tickets` e `events`; não chama F05 nem F06 e ninguém chama F07 |
| Solução | F03 → F07 (DEP-015); F05/F06 → F07 são validações (VAL-007, VAL-008) |
| Validação | XAC-F06-F07-001, XAC-M-004 (W6, contrato F07) |

## 3. Resultado

| Verificação | Resultado |
|---|---|
| Ciclos de implementação | Nenhum |
| Ciclos escondidos por remoção de aresta | Nenhum: toda interação bidirecional está listada como VAL-* com critério |
| ADR afetado se a solução mudar | ADR-009 (fundação e portas), ADR-006 (transições centralizadas) |
| Ordenação topológica | FND → F01 → F02 → F03 → {F04, F05, F06, F07} |
