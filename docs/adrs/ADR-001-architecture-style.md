# ADR-001 — Estilo arquitetural: monólito modular

| Campo | Valor |
|---|---|
| Identificador | ADR-001 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | — |
| Relacionados | [ADR-002](ADR-002-technology-stack.md), [ADR-009](ADR-009-module-integration.md) |

## Contexto

O Catraca é um MVP com esforço de referência de 8 a 12 horas, construído por vários agentes em paralelo e avaliado de forma independente. A versão anterior falhou por **inconsistência entre funcionalidades** (overbooking, check-in em evento cancelado, estornos como receita), não por escala.

## Problema

Escolher um estilo que preserve invariantes que atravessam funcionalidades (lotação × compra × cancelamento × pagamento) e, ao mesmo tempo, permita que agentes trabalhem em paralelo sem pisar no código uns dos outros.

## Direcionadores

ASR-001 (lotação), ASR-002 (compras multicanal), ASR-005 (cancelamento), ASR-010 (indicadores), ASR-012 (ambiente reproduzível), ASR-013 (desenvolvimento paralelo) — ver [architecture.md §5](../architecture.md#5-direcionadores-arquiteturais).

## Requisitos relacionados

R07, R11, R12 (indicados no Passo 02); INV-001, INV-007, INV-012, INV-013; RE-009, RE-013.

## Alternativas e critérios

| Critério | Monólito em camadas | 🟩 Monólito modular | Microserviços |
|---|---|---|---|
| Complexidade de implementação | Baixa | Baixa/média | Alta |
| Consistência transacional | ✅ ACID local | ✅ ACID local | ❌ sagas/compensação entre serviços |
| Acoplamento | Alto (camadas horizontais, tudo enxerga tudo) | Baixo, com fronteiras verificáveis | Baixo |
| Isolamento de responsabilidades | Fraco | Forte por módulo | Forte |
| Testabilidade | Boa | Boa, com testes por módulo | Difícil (testes de contrato + ambiente distribuído) |
| Desenvolvimento paralelo | Conflitos em `services/`, `controllers/` | Cada feature em seu pacote | Ótimo, mas com custo de infraestrutura |
| Complexidade operacional | Baixa | Baixa (1 processo + banco) | Alta (N serviços, rede, observabilidade distribuída) |
| Execução local | Simples | Simples | Pesada |
| Adequação ao MVP | ✅ | ✅ | ❌ |

**Arquitetura hexagonal/limpa dentro dos módulos:** aplicada **de forma leve**. Cada módulo separa `web` (adaptador de entrada), `application`/`domain` (regras) e `persistence` (adaptador de saída), e usa portas só onde há motivo concreto: quebrar ciclos (`OccupancyQuery`, `CardPolicy`, `PaymentScheduler`) e isolar o gateway simulado. Não se criam interfaces para cada repositório nem mapeadores entre camadas sem necessidade.

## Decisão

**Monólito modular** em um único processo Spring Boot, com oito módulos de negócio (`identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard`) e um núcleo `shared`, um banco PostgreSQL e fronteiras verificadas por testes de arquitetura.

## Justificativa

Os invariantes críticos exigem atomicidade entre dados de "módulos" diferentes (evento + ingressos + job de pagamento). Num processo só, com um banco só, isso é uma transação local. Os módulos explícitos dão aos agentes fronteiras claras sem pagar o custo de rede.

## Consequências positivas

- Transações ACID para compra e cancelamento.
- Um container de aplicação: subida simples para o avaliador.
- Features mapeadas para pacotes → menos conflitos de merge.

## Consequências negativas

- Fronteiras dependem de disciplina + ArchUnit (o compilador não as impõe como faria um serviço separado).
- Escala só vertical / réplicas com cuidado (sessão em memória, worker).

## Riscos

- Erosão de fronteiras por agentes "atalhando" acesso a tabelas alheias → mitigado por ArchUnit no gate ([ADR-011](ADR-011-testing-strategy.md)).

## Estratégia de validação

ArchUnit sem ciclos e com dependências permitidas; revisão do grafo de módulos no PR de cada feature.

## Referências

- Simon Brown — *Modular Monoliths* (C4 Model / codingthearchitecture.com).
- Spring Modulith Reference (conceito de módulos de aplicação). https://docs.spring.io/spring-modulith/reference/

## Condições para revisar

Necessidade de escalar partes do sistema de forma independente; times separados por domínio; requisito de disponibilidade que exija isolar falhas do worker.

## Diagrama do estado resultante

Ver [diagrams.md §3 e §4](../architecture/diagrams.md#3-nível-3--componentes-do-backend).
