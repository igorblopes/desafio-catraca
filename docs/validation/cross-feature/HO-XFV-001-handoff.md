# HO-XFV-001 — Handoff da validação integrada cross-feature (Passo 18 → Passo 19)

| Campo | Valor |
|---|---|
| Tipo | avaliação (validação sistêmica cross-feature) |
| Origem | Passo 18, sessão de avaliador independente (Claude Code em nuvem, `claude-opus-5-5`), 2026-11-30 |
| Destino | Passo 19 — consolidação da documentação e decisões arquiteturais; integrador (pendências de governança) |
| **SHA validado** | `a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb` (`main`, merge do PR #31) |
| Relatório | [evaluation-001.md](evaluation-001.md) — **VALIDAÇÃO INTEGRADA APROVADA** |
| Branch deste registro | `docs/cross-feature-eval-001` (base `a8c3c0f`); só documentação e o checkpoint `XFV-001` no estado |

## 1. Situação

- Features disponíveis no SHA: FND, F01–F07 (F07 = `cf98056`, ancestral de `a8c3c0f`).
- Critérios cross-feature: 65/65 PASS (7 `XAC-FND-*` + 58 do PRD §26). Cobertura documental, de execução e taxa de aprovação: 100%.
- Grafo: 22 dependências de implementação, todas com critério e item de contrato; nenhuma incompatibilidade nem ciclo.
- R01–R13: todas citadas em critérios do PRD; R03/R05/R06/R08 sem citação explícita na coluna "Regras" dos XAC (L-1).
- Gates no SHA: `./scripts/gates.sh` full, execução `20261130t201116z-327db6`, rc=0, 17/17 (560 testes backend, 99 frontend, 29 E2E, 0 falhas, 0 ignorados).
- Concorrência oficial: E4 e E5 com `5 202 / 25 409`; painel com Confirmados 5 e Vagas 0 em 4,1–4,4 s; +5 rodadas complementares iguais.
- Nenhuma falha de produto. Nenhum relatório anterior foi alterado.

## 2. Evidências

[evaluation-001/](evaluation-001/): `results/` (606 verificações em 39 cenários), `logs/http.log` (sanitizado), `logs/conc-E4.txt` e `conc-E5.txt`, `screens/` (12), `gates/`, `scripts/` (reprodução; exigem `KEY` e `SEED_PASSWORD` do README).

## 3. Decisões tomadas nesta sessão

- Avaliado o merge `a8c3c0f` (PR #31), não `cf98056` isolado: é o único commit da `main` com as sete features.
- F07 considerada disponível pelo código, apesar do estado `AWAITING_INTEGRATION` (ver G-1). A entrada da F07 **não** foi alterada.
- Registrado no estado o checkpoint novo `XFV-001` (PASSED, commit avaliado, evidência = relatório). `IC-W4` e `HML` não foram tocados.
- Execuções do harness com defeito do próprio script (H-1..H-3) foram descartadas ou refeitas e estão declaradas no relatório §19.

## 4. Pendências não impeditivas

| ID | Responsável | Ação |
|---|---|---|
| G-1 | Integrador | `node scripts/governance/state.mjs transition F07 COMPLETED --pr https://github.com/igorblopes/desafio-catraca/pull/31 --integrated a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb` (ajustar se o validador exigir passo intermediário) e criar `docs/features/F07-dashboard/handoff.md` pelo feature-handoff-template |
| IC-W4 | Integrador | decidir o fechamento do checkpoint (XAC-F04-F05-001/002, XAC-M-005/006 passaram aqui na `main`) |
| L-1 | Mantenedor (CHG) | acrescentar R03/R05/R06/R08 à coluna "Regras" dos XAC que já as cobrem |
| O-1 | Mantenedor (opcional) | `greatest(…, 0)` nas vagas do painel (ADR-010) × fórmula do brief |
| BLK-003 | Mantenedor | proteção da `main` |
| BLK-006 | Mantenedor | paralelismo da W4 não comprovado (bloqueia só a entrega/HML) |

## 5. Riscos remanescentes

- Corridas raras não observadas em 3–7 rodadas por disputa (mitigado pelo protocolo de lock único, §14 do relatório).
- Qualquer commit na `main` depois de `a8c3c0f` invalida esta baseline como evidência da versão nova: refazer os XAC em novo relatório.
- Avaliação feita em nuvem com imagens base adaptadas ao proxy; a máquina do avaliador oficial (clone limpo) é verificada no Passo 21.

## 6. Reservado à homologação (Passos 21–22)

Subida a partir de clone limpo; derrubar e subir de novo; fluxo oficial do avaliador (passos 1–18 do brief) em sequência única; conferência de especificação, relatórios, estado e PRs da wave paralela; `validate-state.mjs --final`.

## 7. Para o Passo 19

Entradas: este handoff, o relatório, PRD §21/§22/§26, ADR-004/006/007/010, `project-state.json`. Não reexecute a validação; consolide documentação e decisões, incluindo L-1/O-1 se o mantenedor aprovar. Não antecipe os Passos 20–24.
