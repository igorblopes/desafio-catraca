# HO-AUDIT-001 — Handoff da auditoria do Passo 20 para tratamento das não conformidades

| Campo | Valor |
|---|---|
| Origem | [AUDIT-001](audit-001.md) — AUDITORIA REPROVADA — CORREÇÕES NECESSÁRIAS |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| SHA auditado | `5d74a4753ed6514d8d4c5272e594edae3c6de02e` (`main`, merge do PR #35) |
| Commit que registra a auditoria | branch `docs/audit-001`, commit que adiciona `docs/audit/**` (diferente do SHA auditado) |
| Data | 2026-11-30 |
| Ferramenta / modelo | Claude Code (sessão na nuvem) / `claude-opus-5-5` |
| Próximo passo | Tratamento das NCs abaixo e nova auditoria independente (`audit-002`). **O Passo 21 não deve começar antes disso.** |

## 1. O que está comprovado (não refazer)

Especificação (PRD, R01–R13, 101 AC, 65 XAC, 22 DEP, 21 spec/plano/contrato), avaliações independentes (último relatório de F01–F07 e FND 100% PASS no contrato vigente), imutabilidade (14/14 relatórios em um único commit) e estado (todas as features `COMPLETED`, caminhos existentes). Código da `main` igual ao validado no XFV-001 (`a8c3c0f`). Matriz completa: [audit-001/traceability-matrix.md](audit-001/traceability-matrix.md).

## 2. Não conformidades a tratar

| ID | Severidade | Artefatos afetados | Requisito | Correção permitida | Avaliação necessária |
|---|---|---|---|---|---|
| NC-A01 | HIGH | PRs #18/#21, W4, BLK-006 | Brief, "Paralelismo e entrega" | **Somente decisão do mantenedor por CHG**: (a) nova wave genuinamente paralela, planejada antes de começar, com trabalho real em branches e PRs próprios; ou (b) entrega com a não conformidade declarada. **Proibido**: alterar datas, criar commits vazios ou artificiais, reescrever histórico, criar wave retroativa | EVAL-HML-002 + audit-002 |
| NC-A02 | MEDIUM (obrigatória) | `README.md` §13; `docs/architecture/as-built.md` §21 | README correto e coerente | Reescrever o trecho: F04 partiu de `b354484`, F05 de `452ce15` (já com F04 integrada); integração sequencial | DOC-REVIEW-002 |
| NC-A03 | MEDIUM | `project-state.json` (checkpoint IC-W4; `notes` de FND, F01, F04, F05) | Estado bate com a realidade | `state.mjs`: evidência de IC-W4 com EVAL-HML-001, EVAL-F04-002, EVAL-F05-002, wave-04-evaluation-001; status coerente com CT-HML-005/006 FAIL; notas atualizadas. Não marcar IC-W4 `PASSED` | `validate-state.mjs` |
| NC-A04 | MEDIUM | evidências `.log` de EVAL-F02-001, EVAL-F04-002, EVAL-F07-001, XFV-001 | Evidência por item | Não editar relatórios. Em avaliações futuras, versionar logs como `.txt` sanitizado | — |
| NC-A05 | LOW | handoffs de implementação | Independência verificável | Registrar ID da sessão do implementador daqui em diante | — |
| NC-A06 | LOW | `docs/features/F07-dashboard/handoff.md` (ausente) | Complementar | Criar o handoff de integração da F07 e explicar a integração pelo PR #31 | — |
| NC-A07 | LOW | CI da `main`, BLK-003 | Gates na `main` | Confirmar CI verde em `5d74a47`; proteger a `main` | Passo 21 |
| NC-A08 | LOW | `docs/features/README.md`, CHG-008 | Complementar | Decidir CHG-008; atualizar rótulo "Rascunho" | — |
| NC-A09 | LOW | `REQ-F03` renomeado; HO-F01-001/HO-F02-001 só em branches locais | Complementar | Publicar os handoffs de bloqueio na `main` como arquivos novos, ou registrar a ausência | — |

As NC-02..08 da [DOC-REVIEW-001](../validation/documentation-review-001.md) continuam abertas.

## 3. Impedimentos históricos que não podem ser corrigidos

- A W4 foi executada em sequência (F05 começou sobre a `main` com a F04 integrada). Esse fato permanece no histórico e nos PRs, qualquer que seja a decisão sobre NC-A01.
- Logs citados e não versionados nos relatórios imutáveis não podem ser reinseridos nesses relatórios.

## 4. Informações para o Passo 21 (quando liberado)

| Item | Valor |
|---|---|
| Comandos | `./scripts/up.sh`, `./scripts/down.sh`, `./scripts/gates.sh` (README §3, §6, §7; AGENTS.md §9) |
| Pré-requisitos | Linux/macOS (ou WSL 2), Docker com Compose v2, Git, Bash, Node.js LTS |
| Endereços | `$WEB` = http://localhost:8080/, `$API` = http://localhost:8080 |
| Credenciais locais | README §5 (organizadores A e B, participante, chave do Parceiro Demo) |
| Gateway padrão | simulado, tempos oficiais (2–4 s e 30–40 s); atrasos reduzidos só no perfil `test` |
| Gates | não executados nesta auditoria; CI da `main` verde em `303ed11`, em execução em `5d74a47` no registro |
| Pendências | NC-A01..A09; checkpoints IC-W4 e HML; BLK-003 e BLK-006 |
