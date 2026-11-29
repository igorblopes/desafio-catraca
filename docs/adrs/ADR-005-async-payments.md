# ADR-005 — Processamento assíncrono de pagamentos

| Campo | Valor |
|---|---|
| Identificador | ADR-005 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-003](ADR-003-data-persistence.md), [ADR-004](ADR-004-concurrency-control.md) |
| Relacionados | [ADR-006](ADR-006-state-machine.md), [ADR-007](ADR-007-event-cancellation.md) |
| Detalhe (fonte de verdade) | [async-processing.md](../architecture/async-processing.md) |

## Contexto

O gateway simulado responde em 2–5 s ou 30–40 s conforme o final do cartão (tabela indicada no Passo 02). A compra deve responder sem esperar. Cartão inválido é rejeitado antes de criar o ingresso.

## Problema

Agendar e aplicar o resultado do pagamento sem transação aberta durante a espera, sem dual write entre ingresso e agendamento, sem perder pagamentos em reinício e sem que respostas tardias reativem ingressos.

## Direcionadores

ASR-003, ASR-004, ASR-006.

## Requisitos relacionados

R11 (resposta tardia), RF-017..019, INV-002, INV-003, INV-007.

## Alternativas

Executor em memória; tarefas agendadas em memória; **fila persistida no banco**; transactional outbox + relay; broker externo. Comparação: [async-processing.md §2](../architecture/async-processing.md#2-alternativas-comparadas).

## Critérios

Durabilidade, dual write, recuperação, duplicidade, idempotência, complexidade, adequação ao MVP.

## Decisão

- O **adaptador `SimulatedGateway`** (módulo `payments`, implementa `CardPolicy`) valida o cartão e decide `outcome` + atraso **antes** da transação.
- A compra grava o ingresso `pending` e o `payment_job` (`due_at = agora + atraso`) **na mesma transação**.
- Um `PaymentWorker` (`@Scheduled`, 500 ms) processa jobs vencidos com `FOR UPDATE SKIP LOCKED`, um por transação, aplicando o resultado via `TicketLifecycle` com UPDATE condicional `WHERE status='pending'`.
- Atrasos configuráveis; modo oficial por padrão; modo reduzido só no perfil `test`.
- Apenas `last4` do cartão é persistido.

**Garantias do brief** (indicadas): resposta sem esperar o gateway; confirmação/recusa posterior; respostas tardias não reativam. **Melhorias da arquitetura**: durabilidade e retomada após reinício, idempotência, `result_note` para auditoria.

## Justificativa

É um outbox com consumidor local: resolve dual write e durabilidade com uma tabela e um agendador, sem broker.

## Consequências

- ➕ Nenhuma thread dormindo; reinício não perde pagamentos; teste determinístico.
- ➖ Latência extra de até um intervalo de polling; o gateway "decide" no momento da compra (aceitável por ser simulado e determinístico pelo final).

## Riscos

- Se o brief exigir um gateway **separado** (serviço HTTP com callback/webhook) (OPEN-004), o adaptador passa a chamar o serviço e o callback alimenta o mesmo `PaymentResultProcessor`; a máquina de estados não muda.
- Limite de observação da confirmação exigido pelo avaliador é PENDENTE.

## Estratégia de validação

ASYNC-01..07, CONC-06.

## Referências

PostgreSQL *SKIP LOCKED*; Spring *Scheduling*; padrão *Transactional Outbox* (microservices.io). Links em [async-processing.md §6](../architecture/async-processing.md#6-referências-técnicas).

## Condições para revisar

Gateway real ou separado; várias instâncias do backend com volume alto (trocar polling por `LISTEN/NOTIFY` ou broker); necessidade de webhooks.
