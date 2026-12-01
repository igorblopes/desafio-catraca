# HO-FND-002 — Handoff de implementação (correção F-H21-01, Passo 21.2)

| Campo | Valor |
|---|---|
| Tipo | implementação (fluxo de correção) |
| Origem | responsável pelas correções do Passo 21.2, 2026-12-01 |
| Destino | avaliador independente da FND (sessão nova) → integrador → nova execução do Passo 21 |
| Relatório que motivou | [docs/validation/harness/evaluation-001.md](../../../validation/harness/evaluation-001.md) — F-H21-01 (FND tinha EVAL-FND-001 `APROVADA`; a regressão apareceu na `main`) |
| Branch / base | `fix/FND-partner-session` / `18daa8d` (`main`) |
| **Commit candidato** | `8035afac42f3623b706aceb00c75a05333006598` |
| Estado | FND `AWAITING_EVALUATION` (antes `COMPLETED → IN_PROGRESS` com motivo) |
| Relatório completo da correção | [docs/validation/harness/correction-001.md](../../../validation/harness/correction-001.md) |
| Alteração registrada | [CHG-010](../../../changes/CHG-010-partner-chain-session.md) (aprovação do mantenedor pendente, no PR) |

## O que mudou

- `identity/web/SecurityConfiguration.java`, cadeia 1 (`/api/partner/**`): `sessionFixation(fixation -> fixation.none())` ao lado de `sessionCreationPolicy(STATELESS)`. Motivo: a política declarada liga o `SessionManagementFilter`, que trocava o id de uma sessão de pessoa recebida no mesmo pedido assim que a chave autenticava. Cadeia 2 (pessoas) inalterada.
- Teste novo `identity/PartnerChainSessionIT.java` (`[F-H21-01][SEC-FND]`, 3 casos). Nenhum teste existente mudou.
- `docs/architecture/as-built.md`: linha "API Key" descreve o comportamento.

## Evidências do implementador (não são prova de aprovação)

- Teste novo vermelho na `main` e verde no candidato; curl do avaliador: 401 antes, 200 depois.
- `./scripts/gates.sh` = 0 três vezes (uma na pasta de trabalho, duas em clone limpo no candidato), GATE-13 29/29 em todas.
- Ciclo up → seed → smoke → down → up → seed → down sem erro e sem duplicação.

## Para o avaliador

- Reexecutar **todos** os itens do contrato da FND no candidato, mais a verificação direta do defeito: login de organizador, `GET /api/partner/events` com `X-Api-Key` válida e o mesmo `JSESSIONID` → sem `Set-Cookie: JSESSIONID` e `GET /api/auth/me` = 200 com o id original (uma vez e com 30 chamadas simultâneas); sem chave → 401 literal.
- Recomendado: CT-F01-002 (troca do id **no login** continua), CT-F01-007, autenticação da F04 e o CT-F07-017 em execuções repetidas de gates.

## Pendências

- HARNESS-015 (plataforma Linux/macOS/WSL 2) segue BLOCKED; nova execução do Passo 21 (`evaluation-002`) depois da integração, em outro clone limpo.
- BLK-003 e BLK-006 abertos; nada aqui os altera.
