# F03 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-29 — Conciliação do estado após a integração

O código da F03 chegou à `main` **antes** da avaliação independente: o PR #12 (merge `49f8e0d`) levou o candidato `a366b93`, e o PR #13 (merge `a55a473`) levou o HEAD final da branch, `f8990e3`, que difere do candidato só em `evaluations/requests/**`, `handoffs/**` e `project-state.json` ([EVAL-F03-001 §1](evaluations/EVAL-F03-001-20261129.md#1-identificação)). O mantenedor aceitou a F03 às 20:46 UTC e o relatório [EVAL-F03-001](evaluations/EVAL-F03-001-20261129.md) (APROVADA, 22/22 PASS) foi integrado pelo PR #16 (merge `6079e7a`), que deixou a F03 em `AWAITING_INTEGRATION`. Esta conciliação registra `AWAITING_INTEGRATION → COMPLETED` com o PR #13 e o merge `a55a473`, o primeiro commit da `main` com a branch inteira da F03, que também é a baseline `wave-3-done` da W4.

| Campo | Valor |
|---|---|
| Feature | F03 — Compra de ingressos e pagamentos (W3) |
| Versão da spec, do plano e do contrato | spec 0.2.0, plano 0.1.0, contrato 0.2.0 |
| Branch e commit candidato | `feature/F03-purchases` @ `a366b935178df336b810aef64d4449bde4fa4e1d` (HEAD do PR `f8990e3`, só documentação e estado depois do candidato) |
| Commit de merge na `main` e link do PR | `a55a47352e5203561e63b082a4fd3c132a591b6d` — https://github.com/igorblopes/desafio-catraca/pull/13 (o candidato entrou antes pelo PR #12, merge `49f8e0dc346a9ae017c095ab3346c87abd7414c2`) |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F03-001..005, comprovadas por CT-F03-001..022 (EVAL-F03-001, 22/22 PASS): compra transacional sem overselling, gateway simulado assíncrono, preço histórico, resposta tardia ignorada, "Meus ingressos" |
| Interfaces disponibilizadas (assinaturas) | `PurchaseService`, `PurchaseCommand.partner`, `PurchaseResult`, `TicketQueries.findById/findByCode/listByEvent`, `TicketView.checkedIn`; ver [HO-F03-001](handoffs/HO-F03-001-implementation.md) e [parallel-wave-04 §5](../../development/parallel-wave-04.md#5-provides-e-consumes-interfaces-reais-na-main-a55a473) |
| Dependências satisfeitas (DEP-*) | FND, F01 e F02 `COMPLETED` |
| Comandos de execução usados | `node scripts/governance/state.mjs transition F03 COMPLETED --pr …/pull/13 --integrated a55a473…`; `node scripts/governance/validate-state.mjs --summary`; `./scripts/gates.sh` |
| Resultado dos gates (com caminhos dos relatórios) | candidato (`f8990e3`, mesmo código de `a366b93`): `20261129t210043z-d76215`, 17/17 PASS, código 0 (cópia em `evaluations/evidence/EVAL-F03-001/gates/`); `main` `a55a473`: `20261129t203409z-b905a3`, PASS, código 0 ([prontidão da W4 §3](../../development/parallel-wave-04-readiness.md#3-baseline)) |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F03-001](evaluations/EVAL-F03-001-20261129.md) — APROVADA, commit avaliado `a366b93` |
| Limitações conhecidas | [EVAL-F03-001 §7](evaluations/EVAL-F03-001-20261129.md#7-limitações): ausência de overselling provada empiricamente (não formal); cancelamento só por fixture SQL; worker de pagamento em uma thread, 20 jobs por ciclo |
| Decisões tomadas (locais e ADRs novos) | nenhum ADR novo |
| Itens pendentes por dependência e momento que os fecha | nenhum no contrato da F03. Cross-feature nos contratos de outras features: XAC-F03-F04-001..005 e XAC-M-005/006 (F04, W4), XAC-F03-F05-001..005 (F05, W4), XAC-F03-F06-001..006 (F06, W5), XAC-F03-F07-001..003 (F07, W6) |
| Riscos de integração | merge antes da avaliação (desvio de processo, [DIV-W4-01](../../development/parallel-wave-04-readiness.md#5-divergências-e-ambiguidades-encontradas)); código avaliado e integrado idênticos, conforme EVAL-F03-001 §1 |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | nenhuma pela conciliação; as interfaces da F03 ficam congeladas a partir de `wave-3-done` |
| Migrations criadas (faixa `V<n>_*`) | nenhuma pela conciliação |

### Checkpoint `wave-3-done` e W4

Na mesma conciliação o integrador registrou, à mão (campos do integrador, [project-state-guide §6](../../development/project-state-guide.md#6-atualização-concorrente)): checkpoint `wave-3-done` `PASSED` em `a55a473` (evidências: prontidão da W4, EVAL-F03-001 e este handoff), `parallelWave.baseCommit = a55a473…` e `currentPhase = implementation`; e, pelo `state.mjs`, F04 e F05 `PLANNED → READY` (DoR da W4: [parallel-wave-04 §23](../../development/parallel-wave-04.md#23-definition-of-ready-da-wave); o único item BLOCKED da prontidão, PAR-004/PAR-033, dependia do `EVAL-F03` aprovado). A tag anotada `wave-3-done` já existe localmente em `a55a473` desde o Passo 12; o push dela fica para depois da integração deste PR.
