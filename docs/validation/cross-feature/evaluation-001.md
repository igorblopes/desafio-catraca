# Validação integrada cross-feature — XFV-001 (Passo 18)

> Relatório **novo e imutável** da validação sistêmica do Catraca na `main` integrada (F01–F07). Não substitui os relatórios individuais `EVAL-*` nem a homologação (Passo 22). Evidências em [evaluation-001/](evaluation-001/).

## 1. Identificação da avaliação

| Campo | Valor |
|---|---|
| Identificador | XFV-001 |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch avaliada | `main` |
| **SHA avaliado (código)** | `a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb` (merge do PR #31; contém `cf98056` da F07 e o merge da F06, PR #30) |
| Checkout | worktree destacada e limpa (`git worktree add --detach ../catraca-eval-xf a8c3c0f`; `git status` vazio durante toda a execução) |
| Data e hora | 2026-11-30, 20:03Z – 20:40Z |
| Ferramenta / modelo | Claude Code (sessão em nuvem) / `claude-opus-5-5` |
| Papel | avaliador sistêmico; sessão nova, sem participação na implementação de nenhuma feature (contexto independente) |
| Ambiente | `CATRACA_ENV=xf18`, `CATRACA_HTTP_PORT=18080`, `./scripts/up.sh` (perfis `default,seed`) |
| Gateway | `simulated`, **tempos oficiais** (nenhuma variável de atraso alterada; GATE-17 e cenário S-7.12 confirmam) |
| SHA que registra este relatório | commit seguinte na branch `docs/cross-feature-eval-001` (ver §26); distinto do SHA avaliado |

O código não mudou durante a execução: todas as evidências vêm do mesmo SHA.

## 2. Objetivo

Verificar se F01–F07, integradas na `main`, preservam contratos, regras R01–R13 e invariantes INV-001..015 quando usadas em conjunto, e produzir uma baseline integrada demonstrada por evidências reproduzíveis.

## 3. Escopo

Executado: prontidão (7.1), extração dos 65 critérios cross-feature do PRD §26 (7.2), grafo (7.3), R01–R13 (7.4), matriz central (7.5), ambiente (7.6), oráculo (7.7), cenários 7.8–7.41, regressão (7.42), gates completos (7.43), cobertura (7.44), falhas e lacunas (7.45–7.46).

Fora do escopo (reservado): clone limpo e ciclo de vida completo do harness (Passo 21), homologação pelo fluxo oficial do avaliador e entrega (Passo 22), paralelismo da W4 (BLK-006, HML).

## 4. Prontidão (Etapa 7.1)

| Feature | Implementação na `a8c3c0f` | Relatório mais recente | Estado no `project-state.json` | Impedimentos |
|---|---|---|---|---|
| FND | sim | EVAL-FND-001 (APROVADA) | COMPLETED | — |
| F01 | sim | EVAL-F01-001 (APROVADA) | COMPLETED | — |
| F02 | sim | EVAL-F02-001 (APROVADA) | COMPLETED | — |
| F03 | sim | EVAL-F03-001 (APROVADA) | COMPLETED | — |
| F04 | sim | EVAL-F04-002 (APROVADA) | COMPLETED | — |
| F05 | sim | EVAL-F05-002 (APROVADA) | COMPLETED | — |
| F06 | sim | EVAL-F06-001 (APROVADA) | COMPLETED | — |
| F07 | sim (`cf98056` é ancestral de `a8c3c0f`: `git merge-base --is-ancestor`) | EVAL-F07-001 (APROVADA, `cf98056`) | **AWAITING_INTEGRATION** | nenhum técnico; registro de integração pendente (G-1) |

Demais condições: contratos acessíveis (8 `contract.md`), contas da seed funcionam (login 200 das três), API de parceiros acessível com a chave do README, gateway simulado ativo, gates executáveis (§18). Impedimentos do projeto abertos: BLK-003 (proteção da `main`) e BLK-006 (paralelismo da W4), ambos sem efeito nesta validação.

**Conclusão:** as sete features estão na versão avaliada. A F07 está integrada por código (o PR #31 levou à `main` a branch do relatório, que contém a feature), mas o estado ainda não registra a integração; isso é lacuna de governança (G-1), não de produto.

## 5. Ambiente (Etapa 7.6)

| Item | Valor |
|---|---|
| Web | http://127.0.0.1:18080/ — READY (SPA 200) |
| API | http://127.0.0.1:18080/api — READY (readiness 200 via proxy); parceiros em `/api/partner/*` |
| Banco | PostgreSQL 17.12, porta não publicada; acesso por `docker exec … psql` |
| Seed | OK (`contributors=1`), 2 organizadores, 1 participante, Parceiro Demo |
| Gateway | `simulated`, tempos oficiais |
| Subida | `./scripts/up.sh` rc=0 em 253 s (primeira, com build) — [logs/up-1.log](evaluation-001/logs/up-1.log) |

**Adaptação do ambiente da nuvem (não altera a árvore):** o container de avaliação só sai pela internet por um proxy com CA própria. Para o build funcionar, as imagens base oficiais (`eclipse-temurin:21.0.13_9-jdk-noble`, `node:24.22.3-bookworm-slim`, `mcr.microsoft.com/playwright:v1.65.1-noble`) foram re-etiquetadas localmente com a CA do proxy e um espelho Maven local; o `dockerd` rodou com `containerd-snapshotter=false`. Mesmo procedimento das avaliações F03/F04/F07. Nenhum arquivo versionado foi alterado e nenhum defeito do produto foi contornado. Sem dependência externa obrigatória para o produto em execução.

## 6. Fontes utilizadas

`AGENTS.md`, `project-state.json` (+ `validate-state.mjs --summary` = 0), `docs/brief.md` (autoritativo), `docs/requirements.md`, `docs/architecture.md`, ADR-004/006/007/008/010, `docs/PRD.md` §21, §22, §25, §26, `docs/features/*/contract.md` (mapeamento XAC → CT), specs da F06 (respostas do cancelamento) e F07 (contrato do painel), `shared-test-procedures.md`, relatórios EVAL mais recentes (tabela §4), `parallel-wave-04-integration.md`, `README.md` (comandos, endereços, credenciais), código de `tickets`, `payments`, `checkin`, `cancellation`, `events`, `dashboard` (protocolo transacional, §14).

## 7. Matriz de Provides e Consumes (Etapa 7.3)

Todas as 27 capacidades do PRD §21.1 têm provedor existente e consumidor existente; nenhuma capacidade sem provedor; nenhum consumidor sem interface (o código de cada consumidor usa só `api`/`api.spi`, comprovado pelo GATE-05, 35 testes ArchUnit). Observação no produto de cada consumo:

| Consumo (PRD §21.2) | Observado na integração | Cenário |
|---|---|---|
| F02 ← CAP-F01-001/002 | gestão só para organizador; posse por evento | S-7.08, S-7.09 |
| F02 ← CAP-FND-003 | redução de lotação recusada contra ocupação real | S-7.15, S-XAC-F02-F03-004 |
| F03 ← CAP-F01, CAP-F02 | compra vinculada à sessão; só publicado; preço vigente sob lock | S-XAC-F01-F03, S-7.10, S-7.33c |
| F04 ← CAP-F01-003, CAP-F02-001, CAP-F03-* | 401 primeiro; mesma lista da vitrine; mesma compra e mesmas vagas | S-7.17, S-XAC-F02-F04-001, S-7.29 |
| F05 ← CAP-F01, CAP-F02-003/005, CAP-F03-002 | check-in só do dono, no evento da página, com códigos reais dos dois canais | S-7.09, S-7.19 |
| F06 ← CAP-F01, CAP-F02, CAP-F03-002/004 | só o dono cancela; transição em lote; tardias ignoradas | S-7.09, S-7.24, S-7.25a/b |
| F07 ← CAP-F01, CAP-F02, CAP-F03-003/005 | painel só do dono; ocupação e preço histórico reais | S-7.09, S-7.14, S-7.38 |

## 8. Grafo de dependências validado

| Dependência | Provides | Consumes | Critério(s) | Item(ns) de contrato | Cobertura |
|---|---|---|---|---|---|
| DEP-001 F01→F02 | CAP-F01-001/002 | F02 | XAC-F01-F02-001..003 | CT-F02-011..013 | ✅ PASS |
| DEP-002 F01→F03 | CAP-F01-001/002/004 | F03 | XAC-F01-F03-001/002 | CT-F03-016, 019 | ✅ PASS |
| DEP-003 F02→F03 | CAP-F02-001/002 | F03 | XAC-F02-F03-001..007 | CT-F03-001, 007, 012..014, 021, 022 | ✅ PASS |
| DEP-004 F01→F04 | CAP-F01-003 | F04 | XAC-F01-F04-001, XAC-M-001 | CT-F04-006, 018 | ✅ PASS |
| DEP-005 F02→F04 | CAP-F02-001 | F04 | XAC-F02-F04-001 | CT-F04-002 | ✅ PASS |
| DEP-006 F03→F04 | CAP-F03-001..003 | F04 | XAC-F03-F04-001..005, XAC-M-005/006 | CT-F04-014..017, 019, 020 | ✅ PASS |
| DEP-007 F01→F05 | CAP-F01-001/002 | F05 | XAC-F01-F05-001 | CT-F05-009 | ✅ PASS |
| DEP-008 F02→F05 | CAP-F02-003/005 | F05 | XAC-F02-F05-001 | CT-F05-003 | ✅ PASS |
| DEP-009 F03→F05 | CAP-F03-002 | F05 | XAC-F03-F05-001..005 | CT-F05-001, 003, 005, 008 | ✅ PASS |
| DEP-010 F01→F06 | CAP-F01-001/002 | F06 | XAC-F01-F06-001 | CT-F06-006 | ✅ PASS |
| DEP-011 F02→F06 | CAP-F02-003/005 | F06 | XAC-F02-F06-001..004 | CT-F06-002, 005, 010 | ✅ PASS |
| DEP-012 F03→F06 | CAP-F03-002/004 | F06 | XAC-F03-F06-001..006, XAC-M-002, 007 | CT-F06-011..016 | ✅ PASS |
| DEP-013 F01→F07 | CAP-F01-001/002 | F07 | XAC-F01-F07-001 | CT-F07-006 | ✅ PASS |
| DEP-014 F02→F07 | CAP-F02-003/005 | F07 | XAC-F02-F07-001 | CT-F07-013 | ✅ PASS |
| DEP-015 F03→F07 | CAP-F03-003/005 | F07 | XAC-F03-F07-001..003, XAC-M-003 | CT-F07-010, 014..016 | ✅ PASS |
| DEP-016..022 FND→F01..F07 | CAP-FND-* | F01..F07 | XAC-FND-F01..F07-001 | CT-F01-006, CT-F02-010, CT-F03-018, CT-F04-015, CT-F05-008, CT-F06-013, CT-F07-016 | ✅ PASS |
| VAL-001..009 (validação) | — | — | XAC-F02-F03-004/007, XAC-F04-F05-*, XAC-F03-F06-003..005, XAC-F04-F06-001, XAC-F05-F06-*, XAC-M-002..008 | ver §10 | ✅ PASS |

Verificações: 22 dependências de implementação, todas com ≥ 1 critério e ≥ 1 item de contrato; nenhum critério sem contrato; nenhuma dependência incompatível; nenhum ciclo de implementação (toda aresta vai de wave menor para maior). Dependência não documentada encontrada: nenhuma no código (fronteiras verificadas pelo GATE-05). Ordem de implementação (W5/W6 para F06/F07, DEC-06) não foi confundida com dependência funcional: F04/F05/F06/F07 não se chamam entre si.

## 9. Matriz de cobertura R01–R13 (Etapa 7.4)

| Regra | Critérios individuais (PRD §25) | XAC que citam a regra | Contratos | Exercitada nesta validação |
|---|---|---|---|---|
| R01 | AC-F02-002..006 | — (regra de F02 isolada) | F02 | S-7.10 (8 inválidos + edição para o passado) |
| R02 | AC-F02-001, 007; AC-F03-013; AC-F04-002 | XAC-F02-F03-001 | F02, F03, F04 | S-7.10, S-XAC-F02-F04-001, S-UI |
| R03 | AC-F02-010..012; AC-F03-014 | **nenhum na coluna Regras** (L-1) | F02, F03, F07 | S-7.14, S-7.15, S-7.33c, S-XAC-F02-F03-004 |
| R04 | AC-F02-009; AC-F05-013; AC-F07-001 | — | F02, F05, F07 | S-UI (check-in e painel na mesma página de gestão) |
| R05 | AC-F03-001; AC-F06-011; AC-F07-006 | **nenhum na coluna Regras** (L-1) | F03, F06, F07 | S-7.12, S-7.13, S-7.24, oráculo em S-7.38 |
| R06 | AC-F03-001, 002, 004; AC-F04-003 | **nenhum na coluna Regras** (L-1) | F03, F04 | S-7.12 (202 em ≤ 53 ms, pending, vaga ocupada) |
| R07 | AC-F02-011, 012; AC-F03-001, 012, 018; AC-F04-010 | 11 XAC (F02-F03, F03-F04, M-005/006/008) | F02, F03, F04, F07 | S-7.13, S-7.28, S-7.29, S-7.33c |
| R08 | AC-F03-006..010 | **nenhum na coluna Regras** (L-1) | F03 | S-7.12, S-7.13, S-XAC-F03-F07-002 |
| R09 | AC-F03-003, 015 | — | F03 | S-7.19, S-UI (Meus ingressos: evento, status, código) |
| R10 | AC-F05-001..008, … | 11 XAC | F04, F05, F06 | S-7.19, S-7.24, S-7.32/32b, S-UI |
| R11 | AC-F05-004; AC-F06-001..009 | 15 XAC | F02, F03, F04, F05, F06, F07 | S-7.24, S-7.25a/b, S-7.27, S-7.30/30b, S-7.34 |
| R12 | AC-F07-001..012 | 9 XAC | F07 | S-7.13, S-7.14, S-7.28, S-7.38, S-XAC-M-003/004 |
| R13 | AC-F01-006, 007, 009; AC-F02-013..015; AC-F03-016; AC-F05-010; … | 9 XAC | F01..F07 | S-7.08, S-7.09, S-UI |

Todas as regras aparecem em pelo menos um critério do PRD (exigência do brief atendida). Regras que atravessam features (R03, R05, R06, R08) são **semanticamente** cobertas por XAC (ex.: XAC-F02-F03-004/005, XAC-F03-F07-001, XAC-F02-F03-006, XAC-F03-F04-003), mas a coluna "Regras" desses XAC cita INV-* em vez de R03/R05/R06/R08: lacuna de rastreabilidade L-1 (LOW, sem efeito no comportamento).

## 10. Critérios cross-feature e matriz central (Etapas 7.2 e 7.5)

65 critérios extraídos do PRD §26 (7 `XAC-FND-*` de §26.0 + 58 de §26.1–§26.9). Todos aparecem no mapeamento de pelo menos um contrato ([logs/xac-coverage.json](evaluation-001/logs/xac-coverage.json)). "Cenário" aponta o arquivo em [results/](evaluation-001/results/) com cada verificação (esperado, observado, instante). Classe: Brief/INV/Comp conforme o PRD.

| Critério | Features | Regra | Item do contrato | Cenário | Esperado | Observado | Veredito |
|---|---|---|---|---|---|---|---|
| XAC-FND-F01-001 | FND, F01 | R13 | CT-F01-006 | S-7.08 | papéis aplicados às contas da seed | login 200 das três contas; organizador/participante só nas próprias áreas | PASS |
| XAC-FND-F02-001 | FND, F02 | R03 | CT-F02-010 | S-7.15 | redução abaixo das ocupadas rejeitada | 409; aumento 200; redução até a ocupação aceita | PASS |
| XAC-FND-F03-001 | FND, F03 | R07 | CT-F03-018 | S-7.28 | 5 aceitas de 30 | 5×202/25×409 em 7 rodadas | PASS |
| XAC-FND-F04-001 | FND, F04 | — | CT-F04-015 | S-7.19 | mesmo ingresso, código e status | idênticos na API | PASS |
| XAC-FND-F05-001 | FND, F05 | R10 | CT-F05-008 | S-7.19 | 1 liberada de 10 | 1 "Entrada liberada" + 9 "já utilizado" | PASS |
| XAC-FND-F06-001 | FND, F06 | R11 | CT-F06-013 | S-7.24 | cancelados/estornados | 3 refunded, 2 cancelled, declined intacto | PASS |
| XAC-FND-F07-001 | FND, F07 | R12 | CT-F07-016 | S-7.13, S-XAC-M-003 | contagens e receita corretas | painel = oráculo | PASS |
| XAC-F01-F02-001 | F01, F02 | R13 | CT-F02-011 | S-7.09, S-UI | A não vê eventos de B (e vice-versa) | listas disjuntas (API e UI) | PASS |
| XAC-F01-F02-002 | F01, F02 | R13 | CT-F02-012 | S-7.09, S-UI | B: não encontrado em todas as rotas; evento inalterado | 404 sem dados em GET, painel, PUT, publish, check-in, cancel; persistência idêntica; UI "Evento não encontrado" | PASS |
| XAC-F01-F02-003 | F01, F02 | R13 | CT-F02-013 | S-7.08, S-7.09, S-UI | 401/403; UI redireciona | visitante 401, participante 403; UI sem dados | PASS |
| XAC-F01-F03-001 | F01, F03 | R13 | CT-F03-016 | S-XAC-F01-F03 | só os próprios ingressos | P1 e P2 isolados; detalhe alheio 404 | PASS |
| XAC-F01-F03-002 | F01, F03 | R13 | CT-F03-019 | S-XAC-F01-F03 | ingresso do ator; visitante barrado | `participantId` do corpo ignorado; visitante 401 | PASS |
| XAC-F01-F04-001 | F01, F04 | [P03] 7.16 | CT-F04-006 | S-XAC-F01-F04-001 | 2xx com a chave; 401 com desativada | 200/202/200; 401 `{"error":"unauthorized"}` nas 3 rotas (fixture inativa) | PASS |
| XAC-M-001 | F01, F03, F04 | R13 | CT-F04-018 | S-7.18 | não vai para a conta | ausente de Meus ingressos; detalhe 404; API 200; `participant_id` nulo | PASS |
| XAC-F02-F03-001 | F02, F03 | R02 | CT-F03-013 | S-7.10 | indisponível; nenhum ingresso | API 404 `event_not_available`; vitrine rejeitada; 0 ingressos | PASS |
| XAC-F02-F03-002 | F02, F03 | R07 | CT-F03-001 | S-XAC-F02-F03-002 | pending; vitrine −1 | pending; 4→3 | PASS |
| XAC-F02-F03-003 | F02, F03 | R07 | CT-F03-012 | S-7.10, S-UI | 3ª rejeitada; "Ingressos esgotados" | 409 `sold_out`; texto na vitrine (visitante e participante) | PASS |
| XAC-F02-F03-004 | F02, F03 | R07, R03 | CT-F03-021 | S-XAC-F02-F03-004 | 2 rejeitado; 3 aceito | 409; 200 | PASS |
| XAC-F02-F03-005 | F02, F03 | R03 | CT-F03-014 | S-7.14 | 10000 e 15000 | preços persistidos 10000, 10000, 15000 | PASS |
| XAC-F02-F03-006 | F02, F03 | R08 | CT-F03-007 | S-XAC-F03-F07-002 | vaga volta; 2ª compra aceita | 409 enquanto pending; 1 vaga após recusa; 202 | PASS |
| XAC-F02-F03-007 | F02, F03 | R07 | CT-F03-022 | S-7.33, S-7.33c | ocupadas nunca > lotação | 7 rodadas, as duas ordens; ocupadas ≤ lotação em todas as leituras | PASS |
| XAC-F02-F04-001 | F02, F04 | R02 | CT-F04-002 | S-XAC-F02-F04-001 | mesmo conjunto e vagas | conjuntos e vagas idênticos; rascunho ausente; esgotado presente | PASS |
| XAC-F03-F04-001 | F03, F04 | R07 | CT-F04-014 | S-XAC-F03-F04-001 | 1 vaga; 202; 409 | 1; 202; 409 `sold_out` | PASS |
| XAC-F03-F04-002 | F03, F04 | R09 | CT-F04-015 | S-7.19 | mesmos code/eventId/status | idênticos | PASS |
| XAC-F03-F04-003 | F03, F04 | R08 | CT-F04-016 | S-7.12 | confirmed/declined; vaga liberada | 0001 3,69 s; 0002 3,19 s; vagas 8 de 10 | PASS |
| XAC-F03-F04-004 | F03, F04 | R07 | CT-F04-014 | S-XAC-F03-F04-004, S-UI | esgotado na vitrine; compra web rejeitada | 0 vagas; 409 `sold_out`; texto exibido | PASS |
| XAC-F03-F04-005 | F03, F04 | [P03] 7.15 | CT-F04-017 | S-7.17, S-XAC-F01-F03 | 422 nos dois canais; nenhum ingresso | 422 `invalid_request` (vitrine e API); contagem inalterada | PASS |
| XAC-M-005 | F02, F03, F04 | R07 | CT-F04-019 | S-7.28 | 5×202, 25×409; 5 confirmed ≤ 10 s; 0 vagas | E4 e E5: `5 202 / 25 409`; convergência 4,11 s e 4,37 s | PASS |
| XAC-M-006 | F02, F03, F04 | R07 | CT-F04-020 | S-7.29 | 5 aceitas no total | 3 rodadas 15 web + 15 API: 5 aceitas (3+2, …), 25 `sold_out` | PASS |
| XAC-F01-F05-001 | F01, F05 | R13 | CT-F05-009 | S-7.09 | negado; ingresso inalterado | B 404, participante 403, visitante 401, API Key 401; ingresso intacto | PASS |
| XAC-F02-F05-001 | F02, F05 | R10 | CT-F05-003 | S-7.19 | "Ingresso inválido para este evento" | idem | PASS |
| XAC-F03-F05-001 | F03, F05 | R10 | CT-F05-005 | S-7.19 | "Ingresso não confirmado" | idem (pending 0003) | PASS |
| XAC-F03-F05-002 | F03, F05 | R10 | CT-F05-005 | S-7.19 | "Ingresso não confirmado" | idem (declined 0002) | PASS |
| XAC-F03-F05-003 | F03, F05 | R10 | CT-F05-001 | S-7.19, S-UI | liberada, depois já utilizado; confirmed | idem (API e UI) | PASS |
| XAC-F03-F05-004 | F03, F05 | R10 | CT-F05-003 | S-7.19, S-7.38 | inválido para este evento | idem (mesmo organizador e entre organizadores) | PASS |
| XAC-F03-F05-005 | F03, F05 | R10 | CT-F05-008 | S-7.19 | 1 liberada | 2 e 10 simultâneos: exatamente 1 liberada; check-ins +1 | PASS |
| XAC-F04-F05-001 | F04, F05 | R10 | CT-F05-012 | S-7.19, S-7.18 | "Entrada liberada" | idem | PASS |
| XAC-F04-F05-002 | F04, F05 | R10 | CT-F04-021 | S-7.19 | `checkedIn` false → true; confirmed | idem | PASS |
| XAC-F01-F06-001 | F01, F06 | R13 | CT-F06-006 | S-7.09 | negado; continua published | B 404, participante 403; estado idêntico | PASS |
| XAC-F02-F06-001 | F02, F06 | R11 | CT-F06-002 | S-7.24 | edições rejeitadas | dados, preço e lotação: 409 | PASS |
| XAC-F02-F06-002 | F02, F06 | R11 | CT-F06-002 | S-7.24 | republicação rejeitada | 409; continua cancelled | PASS |
| XAC-F02-F06-003 | F02, F06 | R11 | CT-F06-005 | S-7.24, S-UI | fora da vitrine; detalhe indisponível | ausente; detalhe 404 | PASS |
| XAC-F02-F06-004 | F02, F06 | R11 | CT-F06-010 | S-UI | estado cancelado; sem ações | "Cancelado"; 0 botões de editar/publicar/cancelar | PASS |
| XAC-M-002 | F02, F03, F04, F06 | R11 | CT-F06-011 | S-7.24 | vitrine indisponível; API 404; nenhum ingresso | idem | PASS |
| XAC-F03-F06-001 | F03, F06 | R11 | CT-F06-011 | S-7.24 | 3 refunded | 3 (web, API, API usado) | PASS |
| XAC-F03-F06-002 | F03, F06 | R11 | CT-F06-011 | S-7.24 | 2 cancelled | 2 (web 0003, API 0004) | PASS |
| XAC-F03-F06-003 | F03, F06 | R11 | CT-F06-011 | S-7.25a | continua cancelled; vaga não volta | cancelled após 45 s; job `ignored_not_pending`; vagas 0 | PASS |
| XAC-F03-F06-004 | F03, F06 | R11 | CT-F06-012 | S-7.25b | continua cancelled | idem com 0004 | PASS |
| XAC-F03-F06-005 | F03, F06 | R11 | CT-F06-015 | S-7.30, S-7.30b | aceitas viram cancelled/refunded; posteriores rejeitadas | 7 rodadas; as duas ordens; 0 ingressos após `cancelled_at`; 0 ativos | PASS |
| XAC-F03-F06-006 | F03, F06 | R11 | CT-F06-014 | S-7.24 | ≤ 10 s; declined intacto | transições observadas em 0,03 s; declined intacto | PASS |
| XAC-F04-F06-001 | F04, F06 | R11 | CT-F06-011 | S-7.24 | ausente da lista; refunded/cancelled na API | idem | PASS |
| XAC-M-007 | F03, F05, F06 | R10, R11 | CT-F06-016 | S-7.32, S-7.32b | nenhum ativo; nenhuma reativação; check-in após commit → Evento cancelado | 6 rodadas; 0 usos após `cancelled_at`; pendentes vencendo → cancelled | PASS |
| XAC-F05-F06-001 | F05, F06 | R10, R11 | CT-F06-011 | S-7.24 | "Evento cancelado" | idem | PASS |
| XAC-F05-F06-002 | F05, F06 | R10 | CT-F06-018 | S-7.24 | código de Y → inválido; de X → Evento cancelado | idem (inclui pending→cancelled, declined e usado) | PASS |
| XAC-F05-F06-003 | F05, F06 | R10 | CT-F06-019 | S-UI | "Evento cancelado" no lugar do campo | idem ([screens/ui-gestao-cancelado.png](evaluation-001/screens/ui-gestao-cancelado.png)) | PASS |
| XAC-F01-F07-001 | F01, F07 | R13 | CT-F07-006 | S-7.09, S-UI | negado; nenhum número | B 404, participante 403, visitante 401; UI sem painel | PASS |
| XAC-F02-F07-001 | F02, F07 | R12 | CT-F07-013 | S-7.15 | vagas 6 | 6 | PASS |
| XAC-F03-F07-001 | F02, F03, F07 | R12, R03 | CT-F07-010 | S-7.14 | R$ 350,00; Confirmados 3 | 35000; 3; depois de novo preço, continua 35000 | PASS |
| XAC-F03-F07-002 | F03, F07 | R12 | CT-F07-014 | S-XAC-F03-F07-002 | números seguem o gateway | 3 pend → (1 pend, 1 conf) → (0, 2); recusado fora | PASS |
| XAC-F03-F07-003 | F03, F04, F07 | R12 | CT-F07-015 | S-7.13, S-7.29 | três números iguais | vitrine = API = painel | PASS |
| XAC-M-003 | F03, F04, F07 | R12 | CT-F07-016 | S-XAC-M-003 | Confirmados 2; soma | 2; 2468 | PASS |
| XAC-F05-F07-001 | F05, F07 | R12 | CT-F07-010 | S-XAC-F05-F07-001 | Check-ins 1 | 1 (confirmados 2) | PASS |
| XAC-F06-F07-001 | F06, F07 | R11, R12 | CT-F07-011 | S-7.14, S-7.24 | 0/0/0/0/R$ 0/3 | idem | PASS |
| XAC-M-004 | F05, F06, F07 | R12 | CT-F07-012 | S-XAC-M-004, S-7.14 | Check-ins 0; Receita 0; Estornados 1 | idem (`checkedIn` histórico preservado sem contagem) | PASS |
| XAC-M-008 | F02, F03, F04, F07 | R12 | CT-F07-017 | S-7.28, S-UI | Confirmados 5; Vagas 0; Receita 5 × preço | 5; 0; R$ 50,00 (E4 e E5) | PASS |

## 11. Oráculos independentes (Etapa 7.7)

O oráculo (`cx.oracle`, em [scripts/cx.py](evaluation-001/scripts/cx.py)) lê as linhas cruas de `events` e `tickets` e aplica as fórmulas do brief, sem usar a consulta de produção (`JdbcDashboardMetrics`): confirmados = `confirmed`; pendentes = `pending`; check-ins = `confirmed ∧ checked_in`; ocupação = confirmados + pendentes; disponibilidade = 0 se cancelado, senão lotação − ocupação; receita = Σ `price_cents` dos `confirmed`; estornados = `refunded`. Além disso, cada cenário tem valores esperados fixados a partir das operações (ex.: 35000 em S-7.14, `5 202 / 25 409` em S-7.28). Comparação final: **85 eventos** criados na avaliação, painel (lido pelo dono) = oráculo em todos (S-7.38).

## 12. Resultados funcionais

| Cenário | Features | Esperado | Observado | Resultado |
|---|---|---|---|---|
| 7.8 Identidade | F01 × todas | cadastro/login/logout; sem organizador público; API Key ≠ sessão | 17/17 verificações | PASS |
| 7.9 Propriedade | F01, F02, F05, F06, F07 | B/participante/visitante/API Key sem acesso nem efeito | 29/29; persistência idêntica | PASS |
| 7.10–7.11 Criação, publicação, elegibilidade | F02, F03, F04 | rascunho invisível; publicado vende; esgotado listado com 0; R01 | 28/28 | PASS |
| 7.13 Reserva compartilhada (lotação 2) | F03, F04, F07 | sequência dos 12 passos | 20/20; T2 0004 → declined em 33,0 s | PASS |
| 7.14 Preço histórico | F02, F03, F07 | R$ 350,00 e invariância | 13/13 | PASS |
| 7.15 Edição de capacidade | F02, F03, F05, F07 | redução abaixo da ocupação rejeitada, mesmo após check-in | 10/10 | PASS |
| 7.16 Contrato HTTP | F04 | campos, tipos, semântica | 5/5 | PASS |
| 7.17 Precedência de erros | F01, F04 | 401 → 422 → 404 → 409; sem efeitos | 24/24 (16 combinações) | PASS |
| 7.18 Compradores externos | F01, F03, F04, F05, F07 | não vinculados; contam em tudo | 8/8 | PASS |
| 7.19–7.23 Ciclos web/externo, R10, check-in concorrente | F03, F04, F05, F07 | mensagens exatas; sem efeitos colaterais; uso único | 27/27 | PASS |
| 7.24 Cancelamento integrado | F02..F07 | transições, bloqueios, consultas preservadas | 31/31 | PASS |
| 7.26 Usado e estornado | F05, F06, F07 | sai de confirmados, check-ins, receita e ocupação | S-XAC-M-004 3/3, S-7.14 | PASS |
| 7.27 Cancelamentos repetidos | F06 | sem duplicidade/reativação; resposta da spec | sequencial 409 `not_cancellable`; 6 concorrentes no 1º cancelamento: 1×200 + 5×409 (3 rodadas) | PASS |
| 7.38 Isolamento | todas | sem mistura entre eventos/organizadores | 7/7; 85 eventos = oráculo | PASS |
| 7.39 Efeitos colaterais | todas | rejeições não alteram nada | comparado antes/depois em 7.9, 7.10, 7.17, 7.22, 7.24 | PASS |
| 7.40 Persistência | todas | dados e credenciais após `down`/`up` | 8/8; `down` sem containers e porta 18080 sem resposta | PASS |

## 13. Resultados de concorrência

| Cenário | Operações | Invariante | Resultado | Evidência |
|---|---|---|---|---|
| 7.28 oficial E4, E5 | 30 POST simultâneos (comando do brief, `xargs -P 30`) | 5×202, 25×409; sem excedente | `5 202 / 25 409` nas duas; 5 persistidos, códigos únicos | [logs/conc-E4.txt](evaluation-001/logs/conc-E4.txt), [conc-E5.txt](evaluation-001/logs/conc-E5.txt) |
| 7.28 complementar | 5 rodadas com respostas individuais | todas as rejeições `sold_out` | 5×202/25×409 em todas | S-7.28 |
| 7.29 / XAC-M-006 | 15 web + 15 API com barreira | soma ≤ lotação; sem órfãs; códigos únicos | 3 rodadas: 5 aceitas, 5 ingressos, 5 jobs | S-7.29 |
| 7.30 / XAC-F03-F06-005 | 30 compras × cancelamento (7 rodadas) | nada efetivado após a barreira | compra-primeiro e cancelamento-primeiro observados; 0 criados após `cancelled_at`; rejeições 404 | S-7.30, S-7.30b |
| 7.31 | pagamentos 0001/0002 × cancelamento (6 eventos, 60 ingressos) | ordem efetiva → estado | aprovação antes → refunded (18); recusa antes → declined (15); cancelamento antes → cancelled (12 + 15), ordem lida de `payment_jobs.processed_at` × `events.cancelled_at` | S-7.31 |
| 7.32 / XAC-M-007 | 12–14 check-ins × cancelamento (6 rodadas) | nenhum uso após o cancelamento | 54 liberadas antes (→ refunded), 24 "Evento cancelado" depois; 0 `checked_in_at > cancelled_at` | S-7.32, S-7.32b |
| 7.33 / XAC-F02-F03-007 | 20 compras × redução para 5 × preço (7 rodadas) | ocupadas ≤ lotação; preço vigente na efetivação | redução aceita (3 rodadas, 5 vendas) e rejeitada (4); preços 1000/2000 conforme a ordem de commit | S-7.33, S-7.33c |
| 7.34 | 5 PUT × cancelamento (5 rodadas) | nada aplicado após o cancelamento | PUTs 200 (antes) ou 409 `event_cancelled`; `updated_at = cancelled_at` | S-7.34 |
| 7.23 | 2 e 10 check-ins simultâneos | uso único | 1 liberada; demais "já utilizado"; +1 check-in | S-7.19 |
| 7.37 | leituras do painel durante 7.29, 7.30, 7.33 | snapshot coerente | ~8.700 leituras sem violação (ocupação ≤ lotação, check-ins ≤ confirmados, receita = confirmados × preço); em S-7.33 o leitor falhou (H-2) e foi substituído por S-7.33c | S-7.29, S-7.30, S-7.33c |

### 14. Protocolo de consistência (Etapa 7.35)

| Operação | Recursos protegidos | Fronteira transacional | Estratégia | Invariante |
|---|---|---|---|---|
| Compra web / API | linha `events` | T-01 (`TicketPurchaseService`, READ COMMITTED): lock → status → contagem → INSERT ingresso → INSERT job | `SELECT … FOR UPDATE` (`EventLocks.lockForUpdate`); mesma operação para os dois canais | INV-001, 002, 005, 008, 013 |
| Aprovação / recusa | job; `events` (compartilhado); ingresso | transação do worker | job `FOR UPDATE SKIP LOCKED` → evento `FOR SHARE` → `UPDATE … where status='pending'` | INV-007 |
| Edição | `events` | `@Transactional` | `lockOwnedForUpdate`; ocupação contada sob o lock; `UPDATE` condicional | INV-001, INV-006 |
| Check-in | `events` (compartilhado), ingresso | transação própria | `lockOwnedForShare` → `UPDATE … where status='confirmed' and not checked_in` | INV-009, 010, 015 |
| Cancelamento | `events` (exclusivo), ingressos | uma transação | `lockOwnedForUpdate` → `UPDATE events where status='published'` → `cancelAllForEvent` (UPDATE em lote) | INV-004..007 |
| Painel | — (leitura) | um único `SELECT` agregado | snapshot de um comando; `filter` por status | INV-012 |

Ordem de aquisição única (evento antes de ingresso); `FOR SHARE` do worker e do check-in é incompatível com o `FOR UPDATE` de compra, edição e cancelamento, o que serializa as disputas observadas em §13. Toda escrita de ingresso é condicional ao estado esperado; nenhuma usa entidade lida antes do lock. Rollback: rejeição de negócio desfaz T-01 sem efeito (contagens inalteradas em 7.17/7.39). As anotações não foram tomadas como prova: os testes de §13 confirmam o comportamento.

## 15. Resultados temporais

| Cenário | Prazo | Tempo observado | Resultado |
|---|---|---|---|
| Final 0001 (API) | 2–5 s | 3,69 s (servidor); web 2,49 s (S-7.13); UI 4,7 s do clique ao "confirmado" recarregando | PASS |
| Final 0002 | 2–5 s | 3,19 s | PASS |
| Final 0003 | 30–40 s | 39,36 s | PASS |
| Final 0004 | 30–40 s | 37,85 s; 33,0 s em S-7.13 | PASS |
| Outro final (0009) | 2–5 s, recusa | 2,65 s | PASS |
| Resposta da compra | sem esperar o gateway | 19–53 ms, `pending` | PASS |
| Cancelamento → estados | ≤ 10 s | 0,003–0,03 s (transição síncrona na mesma transação) | PASS |
| Proteção tardia | após 45 s | 0003 e 0004 continuam `cancelled` | PASS |
| Painel após carga oficial | ≤ 10 s | 4,11 s (E4), 4,37 s (E5) | PASS |

Tempos do servidor = `status_changed_at − created_at`; tempos de cliente por polling a cada 0,2 s.

## 16. Segurança (Etapa 7.8, 7.9, 7.12.7)

Tentativas de acesso indevido: B sobre evento de A (6 operações privadas), participante e visitante (as mesmas 6), `X-Api-Key` em rotas de sessão (6 + `/api/me`), sessão sem chave em `/api/partner/*`, cadastro com `role=organizer`, participante lendo ingresso alheio, compra com `participantId` de outro, chave inválida/ausente/desativada nas três rotas. Resultado: todas negadas (404 sem dados para organizador alheio; 401/403 para os demais), **sem nenhum efeito** na persistência. Na UI, B, participante e visitante abrem a URL de gestão sem ver nome, código ou números ([screens/](evaluation-001/screens/)). Evidências sanitizadas: senhas em `[REDACTED]` e cartões mascarados no [http.log](evaluation-001/logs/http.log). Limitação: não houve teste de força bruta, CSRF ou XSS (fora do brief e dos contratos).

## 17. Resultados do painel (Etapa 7.36)

A matriz de contribuição foi verificada com todos os estados: pending (pendentes, ocupa), confirmed não usado e usado (confirmados; usado também check-ins), declined e cancelled (nada), refunded (só estornados, mesmo com `checkedIn=true`). Os dois canais contam (S-XAC-M-003, S-7.18); receita usa o preço histórico (S-7.14, S-7.33c); disponibilidade de cancelado é 0 (S-7.24, S-7.25); nenhum ingresso contado duas vezes (85 eventos = oráculo). Screenshots: [ui-painel-E4-oficial.png](evaluation-001/screens/ui-painel-E4-oficial.png), [ui-painel-E5-oficial.png](evaluation-001/screens/ui-painel-E5-oficial.png), [ui-painel-cancelado.png](evaluation-001/screens/ui-painel-cancelado.png).

## 18. Testes de regressão e quality gates (Etapas 7.42 e 7.43)

Comando: `./scripts/gates.sh` (perfil full) no SHA avaliado, árvore limpa. Execução `20261130t201116z-327db6`, 20:11:16Z–20:18:04Z, **código de saída 0**, `Resultado: PASS — BASELINE ATUAL`, 17/17 gates. [gates/summary.txt](evaluation-001/gates/summary.txt), [gates/gates-console.log](evaluation-001/gates/gates-console.log).

| Grupo | Executados | Aprovados | Reprovados | Ignorados |
|---|---:|---:|---:|---:|
| Backend unitários (GATE-04) | 277 | 277 | 0 | 0 |
| Backend integração (GATE-06) | 248 | 248 | 0 | 0 |
| ArchUnit (GATE-05) | 35 | 35 | 0 | 0 |
| Concorrência/assíncrono (GATE-16) | 35 | 35 | 0 | 0 |
| Frontend Vitest (GATE-09) | 99 | 99 | 0 | 0 |
| E2E Playwright (GATE-13) | 29 | 29 | 0 | 0 |
| Smoke de infraestrutura (GATE-11) | 19 | 19 | 0 | 0 |
| Tempos oficiais do gateway (GATE-17) | 10 | 10 | 0 | 0 |

Backend por módulo (surefire + failsafe, 560 casos): identity 49, events 69, tickets 72, payments 45, partnerapi 22, checkin 151, cancellation 28, dashboard 34, shared 23, arquitetura 35, infraestrutura/esquema 32. E2E por feature: F01 5, F02 5, F03 5, F05 6, F06 1, F07 4, fundação 3 (F04 coberta por CT HTTP nos testes de integração). Frontend: auth 8, organizer-events 10, storefront 4, tickets 11, checkin 15, cancellation 9, dashboard 10, comuns 32. Nenhum teste ignorado; nenhum gate pulado. As features alteradas nas últimas integrações (F06, F07) passaram em todos os grupos. Os gates não substituem os XAC: estes foram executados em §10 contra o produto em execução.

## 19. Falhas encontradas

**Nenhuma falha de produto.** Nenhum critério obrigatório em FAIL.

Achados do próprio harness de avaliação (não do produto), registrados por transparência:

| ID | O que houve | Tratamento |
|---|---|---|
| H-1 | 1ª rodada de S-1 usou a mesma sessão para "visitante" e para um cadastro (o cadastro autentica a sessão), gerando um falso "visitante comprou" | rodada descartada (`out-discarded/run1`, fora do relatório); S-1 reexecutado com sessões separadas: visitante recebe 401 |
| H-2 | em S-7.33 o leitor concorrente do painel caiu por erro de script (preço nulo) | refeito como S-7.33c com o leitor corrigido |
| H-3 | S-7.33b não conseguiu fazer a redução de lotação chegar antes das compras (login feito depois da barreira) | refeito como S-7.33c com sessões criadas antes; as duas ordens ocorreram. S-7.33b fica no pacote com essa verificação de desenho do teste em FAIL; todas as verificações de produto dele passaram |

## 20. Lacunas de especificação e observações

| ID | Tipo | Descrição | Encaminhamento |
|---|---|---|---|
| L-1 | Rastreabilidade (LOW) | R03, R05, R06 e R08 atravessam features e são cobertas por XAC, mas nenhum XAC as cita na coluna "Regras" (citam INV-*). O brief é atendido pelos AC individuais | CHG pela governança para acrescentar as regras aos XAC já existentes (ex.: XAC-F02-F03-004/005 → R03; XAC-F02-F03-006 e XAC-F03-F04-003 → R08; XAC-F03-F07-003 → R05; XAC-F02-F03-002 → R06). Não alterado aqui |
| O-1 | Divergência arquitetural registrada (não é falha) | painel calcula vagas com `greatest(lotação − ocupação, 0)` (ADR-010); a fórmula do brief só divergiria num estado de sobrevenda que o produto impede (já registrada na EVAL-F07-001) | decisão do mantenedor, se desejar, via CHG |
| O-2 | Comportamento conforme spec | cancelar evento já cancelado responde 409 `not_cancellable` (F06 spec §B-F06-01) | nenhum |
| O-3 | Comportamento extra não contratual | check-in normaliza o código (minúsculas e espaços) | nenhum |

## 21. Impedimentos

Nenhum impedimento técnico. Lacuna de governança fora do produto:

- **G-1** — `project-state.json` mantém F07 em `AWAITING_INTEGRATION` sem `pullRequest`/`integratedCommit`, embora o código avaliado (`cf98056`) e o relatório já estejam na `main` pelo PR #31 (merge `a8c3c0f`), e não existe `docs/features/F07-dashboard/handoff.md`. Responsável: integrador (`state.mjs transition F07 COMPLETED --pr https://github.com/igorblopes/desafio-catraca/pull/31 --integrated a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb`, gates na `main` — os desta validação servem de evidência — e handoff de integração). Esta avaliação não alterou a entrada da F07.
- Checkpoint `IC-W4` continua `IN_PROGRESS` no estado; XAC-F04-F05-001/002 e XAC-M-005/006 passaram aqui na `main`. Fechá-lo é decisão do integrador.

## 22. Limitações

- Ambiente em nuvem com imagens base re-etiquetadas para o proxy (§5); um único host, sem latência de rede real.
- Concorrência comprovada por repetição (7 rodadas oficiais/complementares de R07, 3–7 rodadas por disputa) e pela análise do protocolo; nenhuma quantidade de rodadas prova ausência universal de corrida.
- A ordem efetiva em 7.31/7.32/7.34 foi lida dos registros do servidor (`processed_at`, `cancelled_at`, `checked_in_at`, `updated_at`), não da ordem das respostas HTTP.
- Navegador: Playwright headless no mesmo host; sem verificação visual de design (fora do escopo do brief).
- A validação do ciclo a partir de clone limpo, a homologação do fluxo oficial e o paralelismo da W4 (BLK-006) não fazem parte deste passo.

## 23. Veredito final

| Indicador | Total | Cobertos ou executados | Percentual |
|---|---:|---:|---:|
| Dependências do grafo (DEP-001..022) | 22 | 22 | 100% |
| Critérios cross-feature | 65 | 65 | 100% |
| Critérios mapeados em contratos | 65 | 65 | 100% (cobertura documental) |
| Critérios integralmente executados | 65 | 65 | 100% (cobertura de execução) |
| Critérios aprovados | 65 | 65 | 100% (taxa de aprovação) |

| Veredito | Quantidade |
|---|---:|
| PASS | 65 |
| FAIL | 0 |
| BLOCKED | 0 |
| NOT_RUN | 0 |

Verificações individuais registradas: 606 (39 arquivos de resultado). Gates: 17/17, rc=0.

**VALIDAÇÃO INTEGRADA APROVADA** para o SHA `a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb`. Isto **não** é homologação do produto: o fluxo oficial completo a partir de clone limpo segue reservado aos Passos 21–22, e a entrega final ainda depende de G-1 e de BLK-006.

## 24. Próximas ações

1. Integrador: resolver G-1 (registrar a integração da F07 e o handoff de integração) e decidir o fechamento do `IC-W4`.
2. Mantenedor: decidir L-1 (e O-1, se quiser) pela gestão de alterações.
3. Passo 19 — consolidação da documentação e decisões arquiteturais, a partir do [handoff](HO-XFV-001-handoff.md).
4. Reexecutar todos os XAC na homologação (HML), em novo relatório, se o código mudar depois de `a8c3c0f`.

## 25. Artefatos produzidos

| Caminho | Conteúdo |
|---|---|
| `docs/validation/cross-feature/evaluation-001.md` | este relatório |
| `docs/validation/cross-feature/HO-XFV-001-handoff.md` | handoff para o Passo 19 |
| `docs/validation/cross-feature/evaluation-001/results/*.json` | 39 cenários, cada verificação com esperado, observado e instante |
| `docs/validation/cross-feature/evaluation-001/logs/` | `http.log` (todas as requisições, sanitizado), saídas dos scripts, rodadas oficiais E4/E5, cobertura XAC→contrato, logs de subida/derrubada |
| `docs/validation/cross-feature/evaluation-001/screens/` | 12 screenshots (vitrine, Meus ingressos, gestão, painéis, B/participante/visitante na URL de A) |
| `docs/validation/cross-feature/evaluation-001/gates/` | resumo e console dos gates |
| `docs/validation/cross-feature/evaluation-001/scripts/` | scripts de reprodução (exigem `KEY` e `SEED_PASSWORD` do README) |
| `project-state.json` | checkpoint `XFV-001` (PASSED, commit avaliado, evidência = este relatório) |

## 26. Reprodução

```bash
git worktree add --detach ../catraca-eval-xf a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb
cd ../catraca-eval-xf && CATRACA_ENV=xf18 CATRACA_HTTP_PORT=18080 ./scripts/up.sh
cd docs/validation/cross-feature/evaluation-001/scripts
export KEY=<chave do README> SEED_PASSWORD=<senha da seed do README> XLOG=/tmp/xf-http.log
python3 s1.py; python3 s2.py; python3 s3.py; python3 s3b.py; python3 s3c.py; python3 s5.py
python3 s4.py pre && (cd - && ./scripts/down.sh && ./scripts/up.sh) && python3 s4.py post
python3 ui_prep.py      # Playwright
./scripts/gates.sh
```

Os scripts gravam resultados em `out/results/` relativo ao diretório corrente de execução original (`/home/user/xf-eval`); ajuste `XLOG` e os caminhos se rodar em outro lugar.
