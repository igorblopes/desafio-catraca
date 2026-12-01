# HO-P232-001 — Handoff da regressão final independente (Passo 23.2)

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → mantenedor / integrador) |
| Papel | avaliador independente (FND, harness, homologação); não implementou nem corrigiu nada |
| SHA avaliado | `main` @ `1690765a267037550c89bb1a44980b08cce449ff`; FND no candidato `8035afac42f3623b706aceb00c75a05333006598` (código idêntico) |
| Branch deste registro | `docs/p23-2-final-regression` (base `1690765`) |
| Sessão | `e4c784ba-b279-4c0c-bff9-394511f5c852`, Claude Code / `claude-opus-5-5` |
| Data (UTC) | 2026-12-01, 12:18–12:48 e 15:32–15:50 |

## Entregues

| Artefato | Veredito |
|---|---|
| [EVAL-FND-002](../features/FND-foundation/evaluations/EVAL-FND-002-20261201.md) | APROVADA (CT-FND-001..014 PASS) |
| [harness evaluation-002](../validation/harness/evaluation-002.md) | APROVADO com ressalva (HARNESS-015 BLOCKED, plataforma) |
| [EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md) | REPROVADA (passos 1–17 PASS, passo 18 FAIL) |
| [final-regression-001](final-regression-001.md) | RELEASE CANDIDATE REPROVADA |

Estado: FND `IN_EVALUATION → AWAITING_INTEGRATION` com o EVAL-FND-002 (o `IN_EVALUATION` foi registrado sobre a `main` porque o commit candidato ainda trazia a FND `COMPLETED`); checkpoint `HML` continua `FAILED`, agora com `1690765` e o EVAL-HML-003. Nenhum impedimento novo foi registrado no estado; o achado novo NC-P232-01 está no relatório para decisão do mantenedor.

## Pendências

1. Mantenedor: PR desta branch para a `main` (merge commit), **esperando a CI verde antes do merge**.
2. Integrador: FND `AWAITING_INTEGRATION → COMPLETED` (o código já está na `main` desde o PR #39).
3. Mantenedor: decisão sobre BLK-006; proteção da `main` (BLK-003); tratamento de NC-P232-01 por artefato novo; origem das sessões de implementação (CT-HML-002).
4. Nova homologação integral (EVAL-HML-004) só depois disso e de qualquer novo merge.
5. Passo 24: **não iniciar**.
